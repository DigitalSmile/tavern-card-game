package io.github.digitalsmile.gwent.net.server;

import io.github.digitalsmile.gwent.host.seat.PlayerOccupant;
import io.github.digitalsmile.gwent.host.seat.Prompt;
import io.github.digitalsmile.gwent.host.seat.Seat;
import io.github.digitalsmile.gwent.host.view.View;
import io.github.digitalsmile.gwent.net.protocol.ClientMessage;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Asked;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.Shown;
import io.github.digitalsmile.gwent.net.transport.Connection;
import io.github.digitalsmile.gwent.rules.action.Action;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/// A Seat played from another process (game-flow section 8's Remote Seat adapter, ADR 0197): the
/// host's Views and prompts go to the player's connection, and their Intents come back through
/// [MatchServer]. To the Match Host it is one more [PlayerOccupant] that answers later.
///
/// The Seat belongs to the identity that took it. While that person is away (ADR 0198) it keeps
/// the latest View and the open prompt, and hands them over when they come back. Used on the match's
/// thread only.
final class RemoteSeat implements PlayerOccupant {

    private final Seat seat;
    private final Optional<UUID> expected;
    private final Clock clock;
    private Optional<UUID> holder = Optional.empty();
    private Connection<ClientMessage, ServerMessage> connection;
    private Optional<View> latest = Optional.empty();
    private Optional<Prompt> prompt = Optional.empty();
    private Optional<Instant> deadline = Optional.empty();
    private int absences;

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
    void take(UUID id, Connection<ClientMessage, ServerMessage> taker) {
        if (connection != null && connection != taker) {
            connection.close();
        }
        holder = Optional.of(id);
        connection = Objects.requireNonNull(taker, "taker");
    }

    /// The person left before the match began: the Seat is free again.
    void free() {
        holder = Optional.empty();
        connection = null;
    }

    /// The person left during the match; the Seat waits for them. Returns the count of absences, which
    /// tells a grace that ran out from a later one.
    int leave() {
        connection = null;
        return ++absences;
    }

    /// Whether the Seat is still away in its `absence`th absence.
    boolean awayIn(int absence) {
        return connection == null && absences == absence;
    }

    boolean heldBy(Connection<ClientMessage, ServerMessage> peer) {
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

    void sendAndClose(ServerMessage message) {
        if (connection != null) {
            connection.sendAndClose(message);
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
