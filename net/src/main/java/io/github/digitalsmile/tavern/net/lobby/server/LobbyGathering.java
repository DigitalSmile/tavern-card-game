package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.server.Peer;
import io.github.digitalsmile.tavern.net.transport.Connection;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/// Who is in a lobby and which phase it is in (ADR 0199, ADR 0202): its entrants in the order they came, each
/// known by their identity's id, the Characters the host added, the spectators by their connections, and the
/// owner among them. It decides who
/// may start the game and who is connected; the lobby says what each arrival or departure does.
/// Used on the lobby's thread only.
final class LobbyGathering {

    private final UUID owner;
    private final GameSetup setup;
    private final List<CharacterProfile> characters;
    private final List<Member> entrants = new ArrayList<>();
    private final Map<Connection<ClientMessage, ServerMessage>, Spectator> spectators = new HashMap<>();
    private LobbyPhase phase = LobbyPhase.GATHERING;

    /// A spectator's identity and the peer the tables write to.
    record Spectator(UUID id, Peer peer) {
    }

    /// @param characters the Characters the host added
    LobbyGathering(UUID owner, GameSetup setup, List<CharacterProfile> characters) {
        this.owner = Objects.requireNonNull(owner, "owner");
        this.setup = Objects.requireNonNull(setup, "setup");
        this.characters = List.copyOf(characters);
    }

    LobbyPhase phase() {
        return phase;
    }

    void phase(LobbyPhase value) {
        phase = Objects.requireNonNull(value, "value");
    }

    /// The Characters the host added.
    List<CharacterProfile> characters() {
        return characters;
    }

    /// The entrants in the order they came, as they are now.
    List<Member> entrants() {
        return Collections.unmodifiableList(entrants);
    }

    /// The entrant `peer` is connected as.
    Optional<Member> entrantOf(Connection<ClientMessage, ServerMessage> peer) {
        return entrants.stream().filter(entrant -> entrant.heldBy(peer)).findFirst();
    }

    /// The entrant of identity `id`, connected or away.
    Optional<Member> entrant(UUID id) {
        return entrants.stream().filter(entrant -> entrant.id().equals(id)).findFirst();
    }

    /// The spectator `peer` watches as.
    Optional<Spectator> spectator(Connection<ClientMessage, ServerMessage> peer) {
        return Optional.ofNullable(spectators.get(peer));
    }

    /// The spectators' connections.
    Iterable<Connection<ClientMessage, ServerMessage>> spectators() {
        return Collections.unmodifiableSet(spectators.keySet());
    }

    /// Whether every place is taken.
    boolean full() {
        return entrants.size() == setup.places();
    }

    void add(Member entrant) {
        entrants.add(Objects.requireNonNull(entrant, "entrant"));
    }

    void remove(Member entrant) {
        entrants.remove(entrant);
    }

    /// `guest` watches as the person of identity `id`.
    void watch(Connection<ClientMessage, ServerMessage> guest, UUID id) {
        spectators.put(guest, new Spectator(id, Peer.staying(guest)));
    }

    /// `peer` stops watching; returns the spectator it was.
    Optional<Spectator> stopWatching(Connection<ClientMessage, ServerMessage> peer) {
        return Optional.ofNullable(spectators.remove(peer));
    }

    /// Whether `peer` is the owner's, as an entrant or a spectator.
    boolean owns(Connection<ClientMessage, ServerMessage> peer) {
        return entrantOf(peer).map(entrant -> entrant.id().equals(owner))
                .orElseGet(() -> Optional.ofNullable(spectators.get(peer)).map(Spectator::id).filter(owner::equals)
                        .isPresent());
    }

    /// Whether `entrant` is the owner.
    boolean owner(Member entrant) {
        return entrant.id().equals(owner);
    }

    /// Whether anybody is connected: a spectator, or an entrant who is here.
    boolean connected() {
        return !spectators.isEmpty() || entrants.stream().anyMatch(Member::present);
    }

    /// Whether the game may start: a Series once both people are in, a Cup once its people and Characters are at
    /// least [GameSetup#MIN_LEAGUE] with a person among them; every person here and ready.
    boolean startable() {
        var enough = setup.oneSeries() ? entrants.size() == GameSetup.MIN_FIELD
                : !entrants.isEmpty() && entrants.size() + characters.size() >= GameSetup.MIN_LEAGUE;
        return enough && entrants.stream().allMatch(entrant -> entrant.present() && entrant.ready());
    }

    /// Closes every connection, the entrants' first.
    void dropAll() {
        entrants.forEach(Member::drop);
        spectators.keySet().forEach(Connection::close);
    }
}
