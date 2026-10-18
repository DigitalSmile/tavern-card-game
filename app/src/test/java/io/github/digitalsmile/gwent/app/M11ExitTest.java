package io.github.digitalsmile.gwent.app;

import io.github.digitalsmile.gwent.app.flow.FlowController;
import io.github.digitalsmile.gwent.app.match.MatchController;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.tournament.TournamentMatch;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.profile.record.RunCup;
import io.github.digitalsmile.gwent.profile.store.FileProfileStore;
import io.github.digitalsmile.gwent.profile.store.Loaded.Found;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.cup.CupPreset;
import io.github.digitalsmile.gwent.tournament.run.Run;
import io.github.digitalsmile.gwent.tournament.run.RunSession;
import io.github.digitalsmile.gwent.tournament.run.PlayerSeries;
import io.github.digitalsmile.gwent.tournament.run.store.FileRunStore;
import io.github.digitalsmile.gwent.tournament.run.store.RunCodec;
import io.github.digitalsmile.gwent.tournament.series.Lineup;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// M11's exit criterion (plan section 11, ADR 0166–0170): a Run of two Classic Cups is played, saved and
/// resumed at the Run hub and inside a Match. The player's Matches are the game's own match controllers
/// with a stand-in in the player's Seat, booked into the Run as the match screen books them; the Run is
/// driven as the Tournament's pages drive it, and taken up from its file as Load does.
@Tag("slow")
class M11ExitTest {

    private static final String PROFILE = "gwent.profile";
    /// The background Characters at a fiftieth of their Budgets: the Run's rules are checked, not their play.
    private static final double EFFORT = 0.02;

    @AfterEach
    void forget() {
        System.clearProperty(PROFILE);
    }

    private static void finish(MatchController controller, int limit) {
        for (int i = 0; i < limit && !controller.session().isOver(); i++) {
            var turn = controller.aiTurnIfDue().orElseThrow();
            controller.aiAnswered(turn.revision(), turn.search().get());
        }
    }

    /// Plays the player's Series of the Cup as long as one is due; leaves the Match after `actions` when
    /// `halfway`, and returns its controller then, else none.
    private static MatchController play(GwentApp app, RunSession session, boolean halfway, int actions)
            throws InterruptedException {
        while (true) {
            session.awaitOthers();
            var fixture = session.playerFixture();
            if (fixture.isEmpty()) {
                return null;
            }
            var series = session.series();
            var deck = series.remaining(PlayerSeries.side(fixture.get())).decks().getFirst();
            var plan = session.nextMatch(deck);
            var controller = app.tournamentMatch(new TournamentMatch(plan, session)).apply(Settings.DEFAULT);
            if (halfway) {
                finish(controller, actions);
                assertFalse(controller.session().isOver());
                session.progress(plan, controller.session().replay());
                return controller;
            }
            finish(controller, 2000);
            assertTrue(controller.session().isOver());
            assertEquals(2, controller.status().result().orElseThrow().notes().size(), "its Score and Rating shown");
        }
    }

    @Test
    void aRunOfTwoClassicCupsIsPlayedSavedAndResumedAtTheHubAndInsideAMatch(@TempDir Path dir) throws Exception {
        var file = dir.resolve("profile.json");
        System.setProperty(PROFILE, file.toString());
        var data = CardData.standard();
        var app = new GwentApp(data, GameOptions.parse("--autoplay", "--think=0.01"), new SplittableRandom(11));
        var store = new FileProfileStore(file);
        var runs = FileRunStore.beside(file, new RunCodec(Roster.standard(), DeckPool.standard()));
        var decks = DeckPool.standard();
        try (ExecutorService executor = Executors.newFixedThreadPool(3)) {
            var flow = new FlowController(store, data.pool(), RuleSet.STANDARD).withRuns(runs, EFFORT);
            flow.open();
            // the first Cup, a Tavern Cup, entered with Blue Stripes
            var session = flow.session(Run.classic(31), executor);
            session.enter(CupPreset.TAVERN_CUP.rules(), Lineup.of(decks.find("nr-commandos").orElseThrow()));
            // saved and resumed at the Run hub: the session stops, and the Run is taken up from its file
            session.stop();
            var atHub = flow.run().orElseThrow();
            assertTrue(atHub.current().orElseThrow().match().isEmpty(), "at the hub");
            session = flow.session(atHub, executor);
            play(app, session, false, 0);
            session.awaitOthers();
            assertTrue(session.cupOver());
            var first = session.finishCup();
            assertEquals(8, first.standings().size());
            // the second Cup, High Stakes, with two decks
            session.enter(CupPreset.HIGH_STAKES.rules(), new Lineup(List.of(decks.find("nr-commandos").orElseThrow(),
                    decks.find("ng-control").orElseThrow())));
            // saved and resumed inside a Match
            var halfway = play(app, session, true, 30);
            session.stop();
            var inside = flow.run().orElseThrow();
            assertTrue(inside.current().orElseThrow().match().isPresent(), "inside a Match");
            session = flow.session(inside, executor);
            var saved = inside.current().orElseThrow().match().orElseThrow();
            var plan = session.nextMatch(decks.find(saved.playerDeck()).orElseThrow());
            var again = app.tournamentMatch(new TournamentMatch(plan, session)).apply(Settings.DEFAULT);
            assertEquals(halfway.session().hash(), again.session().hash(), "it goes on where it stopped");
            finish(again, 2000);
            assertTrue(again.session().isOver());
            play(app, session, false, 0);
            session.awaitOthers();
            assertTrue(session.cupOver());
            session.finishCup();
            // the Run ends: its Score on the Classic ladder, no Run left
            var run = session.run();
            assertEquals(2, run.finished().size());
            var record = session.end(Instant.parse("2026-10-10T18:00:00Z"));
            assertEquals(List.of(Optional.of("tavern-cup"), Optional.of("high-stakes")), record.runs().getFirst().cups()
                    .stream().map(RunCup::preset).toList(), "the Run among the finished ones");
            assertEquals(run.score(), record.ladders().of(Mode.CLASSIC).score());
            assertEquals(run.matches().size(), record.ladders().of(Mode.CLASSIC).matches());
            assertEquals(record, assertInstanceOf(Found.class, store.load()).profile().record());
            assertFalse(Files.exists(runs.file()));
        }
    }
}
