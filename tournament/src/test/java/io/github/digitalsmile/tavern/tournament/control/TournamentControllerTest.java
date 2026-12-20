package io.github.digitalsmile.tavern.tournament.control;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.dossier.MatchReader;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.tavern.tournament.cup.CupPreset;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterChoices;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.tavern.tournament.lineup.DeckStrengths;
import io.github.digitalsmile.tavern.tournament.play.SeriesPlayer;
import io.github.digitalsmile.tavern.tournament.score.SeriesPoints;
import io.github.digitalsmile.tavern.tournament.series.Side;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Tournament Controller plays a Cup's other Series in the background while the player plays theirs
/// (game-flow 7.3, ADR 0167). A Character stands in for the player.
@Tag("data")
class TournamentControllerTest {

    private static final CardData DATA = CardData.standard();
    private static final Engine ENGINE = new Engine(ScriptRegistry.standard(), DATA.pool());
    /// The Cup's rules are checked, not the Characters' strength: a fiftieth of their Budgets.
    private static final SeriesPlayer PLAYER = new SeriesPlayer(ENGINE, CharacterLineups.standard(),
            new CharacterChoices(DeckStrengths.standard()), 0.02, null);
    private static final SeriesPoints POINTS = new SeriesPoints(new MatchReader(ENGINE, DATA.pool()));

    /// A Tavern Cup played to its end, the stand-in playing the player's Series.
    private static List<String> tavernCup(long seed) throws InterruptedException {
        var standIn = Roster.standard().find("aldert-geert").orElseThrow();
        var cup = Cup.create(CupPreset.TAVERN_CUP.rules(), Roster.standard(), Calibration.standard(), seed);
        try (var executor = Executors.newFixedThreadPool(3)) {
            var controller = new TournamentController(cup, PLAYER, POINTS, executor);
            controller.start();
            while (true) {
                controller.awaitOthers();
                var mine = controller.cup().playerSeries();
                if (mine.isEmpty()) {
                    break;
                }
                var fixture = mine.get();
                var opponent = ((Entrant.Seated) fixture.a()).character();
                var played = PLAYER.play(opponent, standIn, controller.cup().rules().format(),
                        controller.cup().seriesSeed(fixture));
                controller.record(fixture, POINTS.outcome(played, opponent.tier(), StrengthTier.T1));
            }
            var done = controller.cup();
            assertTrue(done.over());
            assertEquals(7, done.bracket().played().size());
            assertEquals(List.of(), controller.failures());
            long characters = done.bracket().played().stream().filter(played -> !played.fixture().has(Entrant.PLAYER))
                    .count();
            assertEquals(characters, controller.watched().size(), "every Characters' Series kept as replays");
            var ended = done.bracket().played().stream().map(played -> played.fixture())
                    .filter(controller.watched()::containsKey).toList();
            assertEquals(ended, List.copyOf(controller.watched().keySet()), "in the order they ended (ADR 0179)");
            return done.bracket().standings().stream().map(Entrant::id).toList();
        }
    }

    @Test
    void aBrokenSeriesGoesToTheHigherSeedWithoutPointsAndIsKeptAsAFailure() throws InterruptedException {
        var broken = new SeriesPlayer(ENGINE, (_, _) -> {
            throw new IllegalStateException("no decks");
        }, new CharacterChoices(DeckStrengths.standard()), 0.02, null);
        var cup = Cup.create(CupPreset.TAVERN_CUP.rules(), Roster.standard(), Calibration.standard(), 21);
        try (var executor = Executors.newFixedThreadPool(3)) {
            var controller = new TournamentController(cup, broken, POINTS, executor);
            controller.start();
            controller.awaitOthers();

            var played = controller.cup().bracket().played();
            assertTrue(played.size() >= 3, "at least the first round's Series between Characters: " + played.size());
            for (var done : played) {
                assertEquals(new SeriesOutcome(Side.A, 0, 0, 0, 0), done.outcome());
            }
            assertEquals(played.size(), controller.failures().size());
            assertTrue(controller.failures().getFirst().contains("no decks"), controller.failures().getFirst());
            assertEquals(0, controller.watched().size());
        }
    }

    @Test
    void aTavernCupPlaysItsOtherSeriesInTheBackgroundAndEndsWithStandings() throws InterruptedException {
        var standings = tavernCup(21);
        assertEquals(8, standings.size());
        assertTrue(standings.contains("player"));
        assertEquals(standings, tavernCup(21), "the same seed, the same Cup, whatever the threads did");
    }

    @Test
    void onlyThePlayersPendingSeriesIsRecordedFromOutside() {
        var cup = Cup.create(CupPreset.TAVERN_CUP.rules(), Roster.standard(), Calibration.standard(), 5);
        var other = cup.othersPending().getFirst();
        try (var executor = Executors.newSingleThreadExecutor()) {
            var controller = new TournamentController(cup, PLAYER, POINTS, executor);
            assertThrows(IllegalArgumentException.class, () -> controller.record(other,
                    new SeriesOutcome(Side.A, 1, 0, 0, 0)));
            controller.stop();
        }
    }

    @Test
    void aStoppedControllerStartsNoSeriesAgain() {
        // ADR 0232: a paused Cup schedules nothing behind its save
        var cup = Cup.create(CupPreset.TAVERN_CUP.rules(), Roster.standard(), Calibration.standard(), 5);
        assertFalse(cup.othersPending().isEmpty());
        var executor = Executors.newSingleThreadExecutor();
        var controller = new TournamentController(cup, PLAYER, POINTS, executor);
        controller.stop();
        executor.shutdown();
        assertDoesNotThrow(controller::start, "a Series submitted to the shut executor would be refused");
        assertEquals(Map.of(), controller.watched());
    }

    @Test
    void eachSeriesOfACupHasItsOwnSeedAndThePlayerCountsAsTheirBand() {
        var cup = Cup.create(CupPreset.TAVERN_CUP.rules(), Roster.standard(), Calibration.standard(), 5);
        var seeds = cup.bracket().pending().stream().map(cup::seriesSeed).distinct().count();
        assertEquals(4, seeds);
        assertEquals(StrengthTier.T3, Cup.tier(Entrant.PLAYER, StrengthTier.T3));
        var top = cup.bracket().seeded().getFirst();
        assertEquals(((Entrant.Seated) top).character().tier(), Cup.tier(top, StrengthTier.T3));
    }
}
