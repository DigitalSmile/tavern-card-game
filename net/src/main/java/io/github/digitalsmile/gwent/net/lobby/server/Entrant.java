package io.github.digitalsmile.gwent.net.lobby.server;

import io.github.digitalsmile.gwent.net.protocol.ClientMessage;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage;
import io.github.digitalsmile.gwent.net.transport.Connection;
import io.github.digitalsmile.gwent.tournament.series.Lineup;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/// A person in a lobby (ADR 0199): who they are, their connection while they are here, whether they
/// are ready and their Lineup once checked. Used on the lobby's thread only.
final class Entrant {

    private final UUID id;
    private final String name;
    private Connection<ClientMessage, ServerMessage> connection;
    private boolean ready;
    private Optional<Lineup> lineup = Optional.empty();

    Entrant(UUID id, String name, Connection<ClientMessage, ServerMessage> connection) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.connection = Objects.requireNonNull(connection, "connection");
    }

    UUID id() {
        return id;
    }

    String name() {
        return name;
    }

    boolean present() {
        return connection != null;
    }

    boolean heldBy(Connection<ClientMessage, ServerMessage> peer) {
        return connection == peer;
    }

    /// They come back, or open a newer connection: an older one is closed.
    void connect(Connection<ClientMessage, ServerMessage> peer) {
        if (connection != null && connection != peer) {
            connection.close();
        }
        connection = Objects.requireNonNull(peer, "peer");
    }

    void disconnect() {
        connection = null;
    }

    /// Closes their connection, if any.
    void drop() {
        if (connection != null) {
            connection.close();
        }
    }

    boolean ready() {
        return ready;
    }

    void ready(boolean value) {
        ready = value;
    }

    Optional<Lineup> lineup() {
        return lineup;
    }

    boolean hasLineup() {
        return lineup.isPresent();
    }

    void lineup(Lineup value) {
        lineup = Optional.of(value);
    }

    void send(ServerMessage message) {
        if (connection != null) {
            connection.send(message);
        }
    }
}
