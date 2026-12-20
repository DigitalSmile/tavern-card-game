package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.json.codec.WireCodec;
import io.github.digitalsmile.tavern.net.lobby.CharacterPick;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage;
import io.github.digitalsmile.tavern.net.transport.Connection;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.Socket;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Who is in a lobby: its entrants, spectators and owner, and when the game may start.
@Tag("data")
class LobbyGatheringTest {

    private static final SeriesFormat BO3 = new SeriesFormat(3, 3, 1);
    private static final GameSetup SERIES = GameSetup.series(Mode.CLASSIC, BO3);

    private final UUID owner = UUID.randomUUID();

    /// A connection that is never started: the gathering only tells connections apart, and closes them.
    private static Connection<ClientMessage, ServerMessage> connection() throws IOException {
        return new Connection<>(new Socket(), WireCodec.builder().build(), ClientMessage.class, ServerMessage.class,
                1024);
    }

    private static Member member(UUID id, String name) throws IOException {
        return new Member(id, name, connection());
    }

    @Test
    void entrantsAreKeptInTheOrderTheyCameAndFoundByConnectionOrIdentity() throws IOException {
        var gathering = new LobbyGathering(owner, SERIES, List.of());
        var ann = member(owner, "Ann");
        var bob = member(UUID.randomUUID(), "Bob");
        var bobs = connection();
        bob.connect(bobs);

        gathering.add(ann);
        gathering.add(bob);

        assertEquals(List.of(ann, bob), gathering.entrants());
        assertEquals(Optional.of(bob), gathering.entrantOf(bobs));
        assertEquals(Optional.empty(), gathering.entrantOf(connection()));
        bob.disconnect();
        assertEquals(Optional.empty(), gathering.entrantOf(bobs), "away");
        assertEquals(Optional.of(bob), gathering.entrant(bob.id()), "known by identity while away");
        assertTrue(gathering.full(), "a Series has two places");
        gathering.remove(bob);
        assertEquals(List.of(ann), gathering.entrants());
        assertEquals(LobbyPhase.GATHERING, gathering.phase());
    }

    @Test
    void theOwnerIsKnownAsAnEntrantOrAsASpectator() throws IOException {
        var gathering = new LobbyGathering(owner, SERIES, List.of());
        var anns = connection();
        var bobs = connection();
        var watching = connection();
        gathering.add(new Member(owner, "Ann", anns));
        gathering.add(new Member(UUID.randomUUID(), "Bob", bobs));
        gathering.watch(watching, owner);

        assertTrue(gathering.owns(anns));
        assertFalse(gathering.owns(bobs));
        assertTrue(gathering.owns(watching), "the owner watching from another connection");
        assertTrue(gathering.owner(gathering.entrants().getFirst()));
        assertFalse(gathering.owner(gathering.entrants().getLast()));
        assertEquals(owner, gathering.spectator(watching).orElseThrow().id());
        assertEquals(Optional.empty(), gathering.spectator(anns));
    }

    @Test
    void itIsConnectedWhileASpectatorOrAnEntrantWhoIsHereIs() throws IOException {
        var gathering = new LobbyGathering(owner, SERIES, List.of());
        assertFalse(gathering.connected(), "nobody came");

        var ann = member(owner, "Ann");
        gathering.add(ann);
        assertTrue(gathering.connected());
        ann.disconnect();
        assertFalse(gathering.connected(), "an entrant away");

        var watching = connection();
        gathering.watch(watching, UUID.randomUUID());
        assertTrue(gathering.connected());
        assertTrue(gathering.stopWatching(watching).isPresent());
        assertFalse(gathering.connected());
        assertEquals(Optional.empty(), gathering.stopWatching(watching), "gone already");
    }

    @Test
    void aSeriesStartsOnceBothPeopleAreHereAndReady() throws IOException {
        var gathering = new LobbyGathering(owner, SERIES, List.of());
        var ann = member(owner, "Ann");
        var bob = member(UUID.randomUUID(), "Bob");
        gathering.add(ann);
        ann.ready(true);
        assertFalse(gathering.startable(), "one person");

        gathering.add(bob);
        assertFalse(gathering.startable(), "Bob is not ready");
        bob.ready(true);
        assertTrue(gathering.startable());
        bob.disconnect();
        assertFalse(gathering.startable(), "Bob is away");
    }

    @Test
    void aCupCountsItsCharactersTowardsTheLeague() throws IOException {
        var picks = List.<CharacterPick>of(new CharacterPick.OfTier(StrengthTier.T2),
                new CharacterPick.OfTier(StrengthTier.T3));
        var cup = GameSetup.cup(Mode.CLASSIC, BracketKind.LEAGUE, 4, BO3).withCharacters(picks);
        var characters = Roster.standard().all().subList(0, 2);
        var ann = member(owner, "Ann");
        ann.ready(true);

        var alone = new LobbyGathering(owner, cup, characters);
        assertFalse(alone.startable(), "nobody to play");
        alone.add(ann);
        assertTrue(alone.startable(), "a person and two Characters");
        assertEquals(characters, alone.characters());
        assertFalse(alone.full(), "two places for people");

        var without = new LobbyGathering(owner, GameSetup.cup(Mode.CLASSIC, BracketKind.LEAGUE, 4, BO3), List.of());
        without.add(ann);
        assertFalse(without.startable(), "one person is not a league");
    }

    @Test
    void droppingClosesEveryConnection() throws IOException {
        var gathering = new LobbyGathering(owner, SERIES, List.of());
        var anns = connection();
        var watching = connection();
        gathering.add(new Member(owner, "Ann", anns));
        gathering.watch(watching, UUID.randomUUID());

        gathering.dropAll();

        assertTrue(anns.closed());
        assertTrue(watching.closed());
    }
}
