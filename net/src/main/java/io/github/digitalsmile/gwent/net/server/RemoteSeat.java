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

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/// A Seat played from another process (game-flow section 8's Remote Seat adapter, ADR 0197): the
/// host's Views and prompts go to the player's connection, and their Intents come back through
/// [MatchServer]. To the Match Host it is one more [PlayerOccupant] that answers later. Used on
/// the match's thread only.
final class RemoteSeat implements PlayerOccupant {

    private final Seat seat;
    private final Optional<UUID> expected;
    private Connection<ClientMessage, ServerMessage> connection;
    private Optional<Prompt> prompt = Optional.empty();

    /// @param expected the identity the Seat is kept for; empty for whoever comes first
    RemoteSeat(Seat seat, Optional<UUID> expected) {
        this.seat = Objects.requireNonNull(seat, "seat");
        this.expected = Objects.requireNonNull(expected, "expected");
    }

    Seat seat() {
        return seat;
    }

    /// Whether the person of `id` may take this Seat now.
    boolean admits(UUID id) {
        return connection == null && expected.map(id::equals).orElse(true);
    }

    boolean taken() {
        return connection != null;
    }

    void take(Connection<ClientMessage, ServerMessage> taker) {
        connection = Objects.requireNonNull(taker, "taker");
    }

    /// The person left before the match began: the Seat is free again.
    void free() {
        connection = null;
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
        send(new Shown(view));
    }

    @Override
    public Optional<Action> act(Prompt asked) {
        prompt = Optional.of(asked);
        send(new Asked(asked));
        return Optional.empty();
    }
}
