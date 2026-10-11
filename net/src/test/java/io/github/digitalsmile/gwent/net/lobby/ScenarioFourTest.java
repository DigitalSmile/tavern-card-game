package io.github.digitalsmile.gwent.net.lobby;

import io.github.digitalsmile.gwent.net.client.Joining;
import io.github.digitalsmile.gwent.net.fixture.SeriesPlayer;
import io.github.digitalsmile.gwent.net.fixture.Tables;
import io.github.digitalsmile.gwent.net.lobby.client.LobbyClient;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice.Built;
import io.github.digitalsmile.gwent.net.lobby.server.LobbyServer;
import io.github.digitalsmile.gwent.net.lobby.series.SeriesStep;
import io.github.digitalsmile.gwent.net.protocol.Identity;
import io.github.digitalsmile.gwent.net.transport.Transport;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Game-flow's scenario 4, "Open 1×1", headless between two clients on an embedded host (ADR 0200):
///
/// > The player picks New game → Multiplayer → Host, Modern Mode, rule set `open`, Bo3 Conquest with one
/// > Ban, and shares the lobby code. A Remote player joins. Both build Lineups from the full card pool at
/// > the standard allowance; the Deck validator … checks them. Each bans one deck. Clients send Intents
/// > and render only their own View. One player drops in Round 2, reconnects inside the grace period and
/// > receives a View snapshot. After the Series both receive the replays and their Score with the `E`
/// > factor. There is no Stake, no Collection, and no Dossier is written.
///
/// The same on a dedicated `gwent-host` comes with slice 3c.
class ScenarioFourTest {

    private final DeckPool pool = DeckPool.standard();

    private List<DeckChoice> built(String... ids) {
        var decks = new ArrayList<DeckChoice>();
        for (var id : ids) {
            decks.add(new Built("My " + id, pool.find(id).orElseThrow().list()));
        }
        return decks;
    }

    @Test
    void openOneOnOne() throws Exception {
        var ann = Identity.create("Ann");
        var bob = Identity.create("Bob");
        // Ann hosts: Modern, open, best of three in Conquest with one Ban
        var setup = GameSetup.series(Mode.MODERN, new SeriesFormat(3, 3, 1));
        assertEquals(MultiplayerRules.OPEN, setup.rules());
        try (var host = LobbyServer.builder(setup, Tables.engine(), pool, RuleSet.STANDARD, ann.id())
                .cards(Tables.FINGERPRINT).verifyViews(true).grace(Duration.ofSeconds(60)).start()) {
            var annPlays = new SeriesPlayer(41);
            var annClient = LobbyClient.join(Tables.joining(host.address(), ann), 1000, annPlays, annPlays);
            annPlays.attach(annClient);
            // she shares the code; Bob joins by it, and drops in Round 2 of the first Match
            var code = host.code().orElseThrow();
            var address = LobbyCode.parse(code);
            var bobPlays = new SeriesPlayer(42, view -> view.snapshot().round() == 2);
            var bobClient = LobbyClient.join(Joining.of(Transport.PLAIN, address, bob, Tables.CARDS), 1150, bobPlays,
                    bobPlays);
            bobPlays.attach(bobClient);
            annPlays.lobby.await(view -> view.entrants().size() == 2);
            annClient.ready(true);
            bobClient.ready(true);
            annPlays.lobby.await(view -> view.entrants().size() == 2
                    && view.entrants().stream().allMatch(EntrantView::ready));
            annClient.start();
            // both build Lineups from the full card pool; the host's Deck validator takes them
            annPlays.lobby.await(view -> view.phase() == LobbyPhase.DECKS);
            assertEquals(List.of(), annClient.submit(built("nr-siege", "ng-knights", "sk-alchemy"))
                    .get(Tables.SECONDS, TimeUnit.SECONDS));
            assertEquals(List.of(), bobClient.submit(built("mo-carapace", "st-elves", "ng-control"))
                    .get(Tables.SECONDS, TimeUnit.SECONDS));
            // Bob drops in Round 2 and comes back inside the grace
            for (int i = 0; i < Tables.SECONDS * 50 && !bobPlays.left(); i++) {
                Thread.sleep(20);
            }
            assertTrue(bobPlays.left(), "Bob never reached Round 2");
            var lastSeen = bobPlays.views.getLast();
            annPlays.lobby.await(view -> !view.entrants().get(1).present());
            var bobBack = new SeriesPlayer(43);
            try (var again = LobbyClient.join(Tables.joining(host.address(), bob), 1150, bobBack, bobBack)) {
                bobBack.attach(again);
                var result = host.series(0).get(Tables.SECONDS, TimeUnit.SECONDS);
                // he got a View snapshot of the table as it stood, in Round 2
                var snapshot = bobBack.views.getFirst();
                assertTrue(snapshot.sequence() >= lastSeen.sequence());
                assertEquals(2, snapshot.snapshot().round());
                // each banned one deck
                var over = annPlays.series.getLast();
                assertEquals(SeriesStep.OVER, over.step());
                assertEquals(1, over.banned().get(0).size());
                assertEquals(1, over.banned().get(1).size());
                // both received every replay and their Score with E
                assertTrue(result.winner().isPresent());
                assertEquals(result.replays(), annPlays.replays);
                var bobsReplays = new ArrayList<>(bobPlays.replays);
                bobsReplays.addAll(bobBack.replays);
                assertEquals(result.replays(), bobsReplays);
                assertEquals(result.matches().size(), annPlays.scores.size());
                assertEquals(result.matches().size(), bobPlays.scores.size() + bobBack.scores.size());
                var first = annPlays.scores.getFirst();
                assertEquals(1000, first.ratingBefore());
                assertTrue(first.factorPercent() > 100, "Ann, rated below Bob, plays for more than the base");
                // no Stake, no Collection, no Dossier: an open game's Series has none to give
                assertEquals(List.of(0, 0), result.forfeits());
            }
            annClient.close();
            bobClient.close();
        }
    }
}
