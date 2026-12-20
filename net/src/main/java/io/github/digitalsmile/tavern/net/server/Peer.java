package io.github.digitalsmile.tavern.net.server;

import io.github.digitalsmile.tavern.net.protocol.ClientMessage;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.transport.Connection;

import java.util.Objects;

/// A client as a [MatchTable] sees it (ADR 0200): a connection the table writes to, and what becomes of
/// it when the table is done. A match served alone closes it then; a lobby keeps it for the Series'
/// next Match. One peer per connection: tables tell peers apart by identity.
public final class Peer {

    private final Connection<ClientMessage, ServerMessage> connection;
    private final boolean closeAtEnd;

    private Peer(Connection<ClientMessage, ServerMessage> connection, boolean closeAtEnd) {
        this.connection = Objects.requireNonNull(connection, "connection");
        this.closeAtEnd = closeAtEnd;
    }

    /// A peer whose connection closes when its table is done.
    public static Peer closingAtEnd(Connection<ClientMessage, ServerMessage> connection) {
        return new Peer(connection, true);
    }

    /// A peer whose connection stays open when its table is done.
    public static Peer staying(Connection<ClientMessage, ServerMessage> connection) {
        return new Peer(connection, false);
    }

    public void send(ServerMessage message) {
        connection.send(message);
    }

    /// Drops the connection: an older one of a person who came back on a newer one.
    public void close() {
        connection.close();
    }

    /// The table is done with this peer.
    public void end() {
        if (closeAtEnd) {
            connection.closeWhenSent();
        }
    }
}
