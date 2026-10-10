package io.github.digitalsmile.gwent.tournament.run;

import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.record.Difficulty;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.profile.store.Loaded.Found;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.tournament.collection.ModernFixtures;
import io.github.digitalsmile.gwent.tournament.cup.BracketKind;
import io.github.digitalsmile.gwent.tournament.cup.CupRules;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.cup.FieldRule;
import io.github.digitalsmile.gwent.tournament.run.store.FileRunStore;
import io.github.digitalsmile.gwent.tournament.run.store.RunCodec;
import io.github.digitalsmile.gwent.tournament.series.Lineup;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
import io.github.digitalsmile.gwent.tournament.series.Side;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A Run of two Cups played through its session (game-flow 7.3, ADR 0168): saved after every Match, left
/// at the hub and inside a Match and taken up again from its file, its Matches moving the Rating at once
/// and its Score reaching the ladder when it ends. A Character stands in for the player.
class RunSessionTest {

    @TempDir
    Path dir;

    private final ProfileStore profiles = ProfileStore.inMemory();

    /// The first Cup: four, knockout, Bo1. The second: four, league, Bo3 with two decks.
    private static final CupRules FIRST = new CupRules(4, new FieldRule.HandPicked(List.of(RunFixtures.character("zyvik"),
            RunFixtures.character("dodger"), RunFixtures.character("willis"))), BracketKind.KNOCKOUT, SeriesFormat.BO1);
    private static final CupRules SECOND = new CupRules(4, new FieldRule.HandPicked(List.of(
            RunFixtures.character("velerad"), RunFixtures.character("cedric"), RunFixtures.character("vaska"))),
            BracketKind.LEAGUE, SeriesFormat.BO3);

    private FileRunStore store() {
        return FileRunStore.beside(dir.resolve("profile.json"), new RunCodec(Roster.standard(), RunFixtures.decks()));
    }

    private RunSession session(Run run, ExecutorService executor) {
        var services = new RunServices(RunFixtures.ENGINE, Roster.standard(), RunFixtures.decks(),
                Calibration.standard(), RunFixtures.EFFORT, profiles, store(), RunFixtures.COLLECTIBLE);
        return new RunSession(run, services, executor);
    }

    /// Plays the player's Series of the Cup until none is due; leaves inside a Match after `leaveAfter`
    /// Matches when that is not negative, and returns the Matches played.
    private int playSeries(RunSession session, int leaveAfter) throws InterruptedException {
        var standIn = RunFixtures.character("aldert-geert");
        int played = 0;
        while (true) {
            session.awaitOthers();
            if (session.playerFixture().isEmpty()) {
                return played;
            }
            var series = session.series();
            var side = PlayerSeries.side(session.playerFixture().get());
            var plan = session.nextMatch(series.remaining(side).decks().getFirst());
            var host = RunFixtures.host(plan, standIn);
            if (played == leaveAfter) {
                host.run(12);
                session.progress(plan, host.replay());
                return played;
            }
            host.run(5_000);
            assertTrue(host.over());
            session.played(plan, host.replay(), Difficulty.NORMAL);
            played++;
            var last = session.lastSeries();
            if (last.isPresent() && last.get().series().matches().size() == series.matches().size() + 1) {
                assertTrue(last.get().series().over(), "the Series that ended last, as it ended");
            }
        }
    }

    @Test
    void aRunOfTwoCupsIsPlayedSavedAndTakenUpAtTheHubAndInsideAMatch() throws Exception {
        profiles.save(Profile.empty());
        int matches = 0;
        try (var executor = Executors.newFixedThreadPool(2)) {
            // given: a Run entering its first Cup with Siege
            var session = session(Run.classic(5), executor);
            session.enter(FIRST, Lineup.of(RunFixtures.decks().find("nr-siege").orElseThrow()));
            // when: the player's Series are played, and the Cup finished
            matches += playSeries(session, -1);
            session.awaitOthers();
            assertTrue(session.cupOver());
            var first = session.finishCup();
            assertEquals(4, first.standings().size());
            assertEquals(matches, session.run().matches().size());
            session.stop();
            // then: the Run is left at the hub and taken up from its file
            var saved = store().load().orElseThrow();
            assertEquals(session.run(), saved);
            session = session(saved, executor);
            // when: the second Cup, left inside its second Match and taken up there
            session.enter(SECOND, new Lineup(List.of(RunFixtures.decks().find("nr-siege").orElseThrow(),
                    RunFixtures.decks().find("ng-knights").orElseThrow())));
            matches += playSeries(session, 1);
            var inside = store().load().orElseThrow();
            assertTrue(inside.current().orElseThrow().match().isPresent(), "saved inside the Match");
            session.stop();
            session = session(inside, executor);
            var series = session.series();
            var resumed = session.nextMatch(series.remaining(Side.B).decks().getFirst());
            assertTrue(resumed.resume().isPresent(), "the Match goes on from where it was left");
            matches += playSeries(session, -1);
            session.awaitOthers();
            assertTrue(session.cupOver());
            session.finishCup();
            // and the Run ends: its Score on the Classic ladder, its Matches having moved the Rating
            var run = session.run();
            assertEquals(matches, run.matches().size());
            var at = Instant.parse("2026-10-10T18:00:00Z");
            var record = session.end(at);
            assertEquals(List.of(run.ended(at)), record.runs(), "among the finished Runs");
            assertEquals(run.score(), record.ladders().of(Mode.CLASSIC).score());
            assertEquals(matches, record.ladders().of(Mode.CLASSIC).matches());
            assertFalse(Files.exists(store().file()), "an ended Run leaves no file");
            var kept = ((Found) profiles.load()).profile().record();
            assertEquals(record, kept);
        }
    }
    /// A Modern Cup: four, knockout, Bo1, the Characters all building (T2, T2, T3).
    private static final CupRules MODERN = new CupRules(4, new FieldRule.HandPicked(List.of(
            RunFixtures.character("irina-renarde"), RunFixtures.character("zyvik"), RunFixtures.character("cedric"))),
            BracketKind.KNOCKOUT, SeriesFormat.BO1);

    @Test
    void aModernRunPlaysACupOnTheEntrantsCollectionsAndGrowsTheirAllowances() throws Exception {
        profiles.save(Profile.empty());
        try (var executor = Executors.newFixedThreadPool(2)) {
            // given: a Modern Run whose player starts with a deck built from the Starter pool
            var deck = ModernFixtures.starting("nr-siege", OffFaction.FREE);
            var session = session(Run.modern(6, ModernFixtures.start(deck)), executor);
            var predefined = RunFixtures.decks().find("nr-siege").orElseThrow();
            assertFalse(session.problems(predefined, OffFaction.FREE).isEmpty(), "the Predefined deck is not owned");
            assertThrows(IllegalArgumentException.class, () -> session.enter(MODERN, OffFaction.FREE,
                    Lineup.of(predefined)));
            assertThrows(IllegalArgumentException.class, () -> session(Run.classic(6), executor).enter(MODERN,
                    OffFaction.FREE, Lineup.of(predefined)), "a Classic Cup is played under none");
            // when: the player enters the Cup with their deck
            session.enter(MODERN, OffFaction.FREE, Lineup.of(deck));
            // then: the Characters hold their Collections and play rebuilt decks
            var holdings = session.run().holdings().orElseThrow();
            for (var character : session.run().current().orElseThrow().cup().characters()) {
                var holding = holdings.of(new Entrant.Seated(character));
                assertEquals(ModernFixtures.ALLOWANCE.start(character.tier(), 130), holding.allowance());
            }
            var opponent = PlayerSeries.opponent(session.playerFixture().orElseThrow());
            var theirs = session.series().lineup(PlayerSeries.side(session.playerFixture().orElseThrow()).other())
                    .decks().getFirst();
            assertEquals(opponent.deck().id(), theirs.id());
            assertNotEquals(opponent.deck().list(), theirs.list(), "rebuilt from its Collection");
            // when: the Cup is played to its end
            playSeries(session, -1);
            session.awaitOthers();
            assertTrue(session.cupOver());
            var bracket = session.run().current().orElseThrow().cup().bracket();
            var live = session.run().allowance(Entrant.PLAYER).orElseThrow();
            session.finishCup();
            // then: every entrant keeps the allowance it gained, and the Run reads back as it is
            var after = session.run().holdings().orElseThrow();
            assertEquals(live, after.player().allowance());
            var winner = bracket.standings().getFirst();
            assertEquals(holdings.of(winner).allowance() + 2 + 2 + 4, after.of(winner).allowance(), winner.id());
            assertEquals(session.run(), store().load().orElseThrow());
            for (var played : session.watched().values()) {
                assertTrue(played.replays().stream().allMatch(replay -> replay.setup(RunFixtures.ENGINE.catalog())
                        != null), "the Characters' Series replay");
            }
            session.stop();
        }
    }
}
