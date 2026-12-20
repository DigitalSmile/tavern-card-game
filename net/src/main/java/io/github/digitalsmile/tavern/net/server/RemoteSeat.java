package io.github.digitalsmile.tavern.net.server;

import io.github.digitalsmile.tavern.host.seat.PlayerOccupant;
import io.github.digitalsmile.tavern.host.seat.Prompt;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Asked;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Shown;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.server.clock.Delay;
import io.github.digitalsmile.tavern.rules.action.Action;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/// A Seat played from another process (game-flow section 8's Remote Seat adapter, ADR 0197): the
/// host's Views and prompts go to the player's peer, and their Intents come back through its
/// [MatchTable]. To the Match Host it is one more [PlayerOccupant] that answers later.
///
/// The Seat belongs to the identity that took it. While that person is away (ADR 0198) it keeps
/// the latest View and the open prompt, and hands them over when they come back. Used on the match's
/// thread only.
final class RemoteSeat implements PlayerOccupant {

    private final Seat seat;
    private final Optional<UUID> expected;
    private final Clock clock;
    private Optional<UUID> holder = Optional.empty();
    private Peer connection;
    private Optional<View> latest = Optional.empty();
    private Optional<Prompt> prompt = Optional.empty();
    private Optional<Instant> deadline = Optional.empty();
    /// The grace of the person away, cancelled when they come back.
    private Delay away = Delay.NONE;

    /// @param expected the identity the Seat is kept for; empty for whoever comes first
    /// @param clock    the deadline of each prompt
    RemoteSeat(Seat seat, Optional<UUID> expected, Clock clock) {
        this.seat = Objects.requireNonNull(seat, "seat");
        this.expected = Objects.requireNonNull(expected, "expected");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    Seat seat() {
        return seat;
    }

    /// Whether the person of `id` may take this Seat: the one it belongs to, else one it is kept for
    /// or anyone while nobody took it.
    boolean admits(UUID id) {
        return holder.map(id::equals).orElseGet(() -> expected.map(id::equals).orElse(true));
    }

    /// Whether someone took the Seat, here or away.
    boolean taken() {
        return holder.isPresent();
    }

    /// Whether the Seat's person is connected.
    boolean present() {
        return connection != null;
    }

    /// `id` takes the Seat over `taker`, or comes back to it; an older connection of theirs is closed.
    void take(UUID id, Peer taker) {
        if (connection != null && connection != taker) {
            connection.close();
        }
        holder = Optional.of(id);
        connection = Objects.requireNonNull(taker, "taker");
        away.cancel();
        away = Delay.NONE;
    }

    /// The person left before the match began: the Seat is free again.
    void free() {
        holder = Optional.empty();
        connection = null;
    }

    /// The person left during the match; the Seat waits for them through `grace`, which their return cancels.
    void leave(Delay grace) {
        connection = null;
        away.cancel();
        away = grace;
    }

    boolean heldBy(Peer peer) {
        return connection == peer;
    }

    /// The prompt the Seat has not answered yet.
    Optional<Prompt> prompt() {
        return prompt;
    }

    void answered() {
        prompt = Optional.empty();
        deadline = Optional.empty();
    }

    /// Hands a returning person their table: the latest View, and the open prompt with its time left.
    void resume(Instant now) {
        latest.ifPresent(view -> send(new Shown(view)));
        prompt.ifPresent(open -> send(new Asked(open, deadline.map(end -> left(now, end)))));
    }

    void send(ServerMessage message) {
        if (connection != null) {
            connection.send(message);
        }
    }

    /// Sends `message` as the last of the table's, and lets the peer go.
    void sendLast(ServerMessage message) {
        if (connection != null) {
            connection.send(message);
            connection.end();
        }
    }

    @Override
    public void see(View view) {
        latest = Optional.of(view);
        send(new Shown(view));
    }

    @Override
    public Optional<Action> act(Prompt asked) {
        prompt = Optional.of(asked);
        deadline = clock.asked(this, asked);
        send(new Asked(asked, deadline.map(end -> left(clock.now(), end))));
        return Optional.empty();
    }

    private static Duration left(Instant now, Instant end) {
        var left = Duration.between(now, end);
        return left.isNegative() ? Duration.ZERO : left;
    }

    /// Sets the time of the Seat's prompts.
    interface Clock {

        Instant now();

        /// `seat` was asked `prompt`: when its time runs out, if it does.
        Optional<Instant> asked(RemoteSeat seat, Prompt prompt);
    }
}
