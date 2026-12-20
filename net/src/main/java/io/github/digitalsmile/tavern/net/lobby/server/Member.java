package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.net.protocol.ClientMessage;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.server.Peer;
import io.github.digitalsmile.tavern.net.transport.Connection;
import io.github.digitalsmile.tavern.profile.record.Rating;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.stake.Stake;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/// A person in a lobby (ADR 0199; an entrant, named Member since a Cup's entrants are its own, ADR 0202): who
/// they are, their connection while they are here and the peer a match table writes to over it, whether they
/// are ready, their multiplayer rating and their Lineup once checked, in a `run` with what they pay into the Pot
/// (ADR 0231). Used on the lobby's thread only.
final class Member {

    private final UUID id;
    private final String name;
    private Connection<ClientMessage, ServerMessage> connection;
    private Peer peer;
    private boolean ready;
    private int rating = Rating.START.elo();
    private Optional<Lineup> lineup = Optional.empty();
    private Optional<Stake> pot = Optional.empty();
    private Optional<Boolean> again = Optional.empty();

    Member(UUID id, String name, Connection<ClientMessage, ServerMessage> connection) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        connect(connection);
    }

    /// A person of a saved game (ADR 0232), away until they rejoin: their rating and Lineup as saved.
    Member(UUID id, String name, int rating, Lineup lineup) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.rating = rating;
        lineup(lineup);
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

    boolean heldBy(Connection<ClientMessage, ServerMessage> other) {
        return connection == other;
    }

    /// The peer a match table writes to; empty while away.
    Optional<Peer> peer() {
        return Optional.ofNullable(peer);
    }

    /// They come back, or open a newer connection: an older one is closed.
    void connect(Connection<ClientMessage, ServerMessage> other) {
        if (connection != null && connection != other) {
            connection.close();
        }
        connection = Objects.requireNonNull(other, "other");
        peer = Peer.staying(other);
    }

    /// They left; returns the peer they left from.
    Optional<Peer> disconnect() {
        var left = Optional.ofNullable(peer);
        connection = null;
        peer = null;
        return left;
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

    int rating() {
        return rating;
    }

    void rating(int value) {
        rating = value;
    }

    Optional<Lineup> lineup() {
        return lineup;
    }

    boolean hasLineup() {
        return lineup.isPresent();
    }

    /// Their Lineup as it stands: a `run` repairs it after a Series that took a card of it.
    void lineup(Lineup value) {
        lineup = Optional.of(value);
    }

    /// Their Lineup checked, and what they pay into a `run`'s Pot with it.
    void lineup(Lineup value, Optional<Stake> payment) {
        lineup(value);
        pot = Objects.requireNonNull(payment, "payment");
    }

    /// What they pay into a `run`'s Pot; none when they cannot win it.
    Optional<Stake> pot() {
        return pot;
    }

    void clearLineup() {
        lineup = Optional.empty();
        pot = Optional.empty();
    }

    /// Whether they asked for another Series, and with the same Lineups.
    Optional<Boolean> again() {
        return again;
    }

    void again(Optional<Boolean> value) {
        again = value;
    }

    void send(ServerMessage message) {
        if (connection != null) {
            connection.send(message);
        }
    }

    /// Sends `message` last: their connection closes once it is written.
    void farewell(ServerMessage message) {
        if (connection != null) {
            connection.sendAndClose(message);
        }
    }
}
