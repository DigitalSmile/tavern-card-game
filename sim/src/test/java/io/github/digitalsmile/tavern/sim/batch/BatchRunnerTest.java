package io.github.digitalsmile.tavern.sim.batch;

import io.github.digitalsmile.tavern.ai.agent.Tier;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.sim.demo.DeckSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

@Tag("slow")
class BatchRunnerTest {

    @Test
    void fiveHundredRandomMatchesWithoutViolations() {
        // when
        var summary = new BatchRunner().run(500, 2026);
        // then
        assertTrue(summary.ok(), summary::format);
        assertEquals(500, summary.matches());
        assertEquals(500, summary.player0Wins() + summary.player1Wins() + summary.draws());
        assertTrue(summary.totalRounds() >= 2 * 500 && summary.totalRounds() <= 3 * 500);
        assertTrue(summary.player0Wins() > 0 && summary.player1Wins() > 0);
        assertTrue(summary.format().endsWith("OK"));
    }

    @Test
    void playersFromViewsRunThroughTheHost() {
        // when
        for (var decks : List.of(DeckSet.SCRIPTED, DeckSet.UTILITY, DeckSet.LEADERS, DeckSet.LAST_CARDS)) {
            var summary = new BatchRunner(decks, Contender.VIEW, Contender.RANDOM, RuleSet.STANDARD).run(150, 21);
            // then
            assertTrue(summary.ok(), summary::format);
        }
        var summary = new BatchRunner(DeckSet.STARTER, Contender.VIEW, Contender.VIEW, RuleSet.STANDARD).run(150, 22);
        assertTrue(summary.ok(), summary::format);
        assertTrue(summary.player0Wins() > 0 && summary.player1Wins() > 0);
    }

    /// Matches of tier 1 against itself per deck set, after 200 random ones: the search is what costs (ADR 0208).
    private static final int LOOKAHEAD_MATCHES = 4;

    /// Every deck set, fuzzed by random players and then played by tier 1 against itself, each from its seed.
    @ParameterizedTest(name = "{0}")
    @MethodSource("deckSets")
    void everyDeckSetRunsWithBothTiers(DeckSet set, long seed) {
        var random = new BatchRunner(set).run(200, seed);
        assertTrue(random.ok(), random::format);
        var summary = new BatchRunner(set, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(LOOKAHEAD_MATCHES, seed);
        assertTrue(summary.ok(), summary::format);
    }

    static Stream<Arguments> deckSets() {
        return Stream.of(
                arguments(DeckSet.KEYWORDS, 11L),
                arguments(DeckSet.STANDARD, 12L),
                arguments(DeckSet.UTILITY, 13L),
                arguments(DeckSet.PROGRESS, 15L),
                arguments(DeckSet.INFUSED, 16L),
                arguments(DeckSet.LEADERS, 17L),
                arguments(DeckSet.BASE_SET, 18L),
                arguments(DeckSet.SHUPE, 19L),
                arguments(DeckSet.FACTION_BASE, 20L),
                arguments(DeckSet.CRIMSON_CURSE, 21L),
                arguments(DeckSet.WAY_OF_THE_WITCHER, 22L),
                arguments(DeckSet.IRON_JUDGMENT, 23L),
                arguments(DeckSet.PRICE_OF_POWER, 24L),
                arguments(DeckSet.LAST_CARDS, 25L),
                arguments(DeckSet.MIRROR_AND_OFIR, 25L),
                arguments(DeckSet.THRONEBREAKER, 25L),
                arguments(DeckSet.CURSED_TOAD, 25L),
                arguments(DeckSet.UROBOROS, 25L),
                arguments(DeckSet.STARTER, 14L));
    }

    @Test
    void theFiveStartersRunAgainstEachOtherWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.STARTERS).run(200, 20).ok());
        var summary = new BatchRunner(DeckSet.STARTERS, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(2 * LOOKAHEAD_MATCHES, 20);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theVanillaDecksStillRun() {
        var summary = new BatchRunner(DeckSet.VANILLA).run(100, 7);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void tierOneBeatsRandomFromEitherSeat() {
        var asPlayer0 = new BatchRunner(DeckSet.SCRIPTED, Tier.LOOKAHEAD, Tier.RANDOM).run(20, 3);
        var asPlayer1 = new BatchRunner(DeckSet.SCRIPTED, Tier.RANDOM, Tier.LOOKAHEAD).run(20, 3);
        assertTrue(asPlayer0.ok(), asPlayer0::format);
        assertTrue(asPlayer1.ok(), asPlayer1::format);
        assertTrue(asPlayer0.player0Wins() >= 16, asPlayer0::format);
        assertTrue(asPlayer1.player1Wins() >= 16, asPlayer1::format);
    }

    @Test
    void tierOneMirrorIsReproducible() {
        var a = new BatchRunner(DeckSet.SCRIPTED, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 8);
        var b = new BatchRunner(DeckSet.SCRIPTED, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 8);
        assertTrue(a.ok(), a::format);
        assertEquals(a.player0Wins(), b.player0Wins());
        assertEquals(a.totalActions(), b.totalActions());
    }

    @Test
    void sameSeedSameBatch() {
        var a = new BatchRunner().run(20, 5);
        var b = new BatchRunner().run(20, 5);
        assertEquals(a.player0Wins(), b.player0Wins());
        assertEquals(a.totalActions(), b.totalActions());
    }

    @Test
    void singleMatchReportsItsResult() {
        var report = new BatchRunner().playOne(1, 2, 3);
        assertTrue(report.failure().isEmpty(), () -> report.failure().orElseThrow());
        assertTrue(report.result().isPresent());
        assertTrue(report.actions() > 0);
    }

    @Test
    void failuresAreFormatted() {
        var summary = new BatchSummary(1, 0, 0, 0, 0, 0, 0, 1, List.of("match 0: boom"), 1);
        assertTrue(summary.format().contains("boom"));
        assertTrue(summary.format().endsWith("FAILED"));
    }
}
