package io.github.digitalsmile.gwent.sim.batch;

import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.sim.demo.DeckSet;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void theKeywordDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.KEYWORDS).run(200, 11).ok());
        var summary = new BatchRunner(DeckSet.KEYWORDS, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 11);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theStandardDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.STANDARD).run(200, 12).ok());
        var summary = new BatchRunner(DeckSet.STANDARD, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 12);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theUtilityDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.UTILITY).run(200, 13).ok());
        var summary = new BatchRunner(DeckSet.UTILITY, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 13);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theProgressDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.PROGRESS).run(200, 15).ok());
        var summary = new BatchRunner(DeckSet.PROGRESS, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 15);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theInfusedDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.INFUSED).run(200, 16).ok());
        var summary = new BatchRunner(DeckSet.INFUSED, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 16);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theLeaderDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.LEADERS).run(200, 17).ok());
        var summary = new BatchRunner(DeckSet.LEADERS, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 17);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theBaseSetDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.BASE_SET).run(200, 18).ok());
        var summary = new BatchRunner(DeckSet.BASE_SET, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 18);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theShupeDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.SHUPE).run(200, 19).ok());
        var summary = new BatchRunner(DeckSet.SHUPE, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 19);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theFiveStartersRunAgainstEachOtherWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.STARTERS).run(200, 20).ok());
        var summary = new BatchRunner(DeckSet.STARTERS, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(20, 20);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theFactionBaseSetDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.FACTION_BASE).run(200, 20).ok());
        var summary = new BatchRunner(DeckSet.FACTION_BASE, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 20);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theCrimsonCurseDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.CRIMSON_CURSE).run(200, 21).ok());
        var summary = new BatchRunner(DeckSet.CRIMSON_CURSE, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 21);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theWayOfTheWitcherDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.WAY_OF_THE_WITCHER).run(200, 22).ok());
        var summary = new BatchRunner(DeckSet.WAY_OF_THE_WITCHER, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 22);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theIronJudgmentDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.IRON_JUDGMENT).run(200, 23).ok());
        var summary = new BatchRunner(DeckSet.IRON_JUDGMENT, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 23);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void thePriceOfPowerDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.PRICE_OF_POWER).run(200, 24).ok());
        var summary = new BatchRunner(DeckSet.PRICE_OF_POWER, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 24);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theLastCardsDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.LAST_CARDS).run(200, 25).ok());
        var summary = new BatchRunner(DeckSet.LAST_CARDS, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 25);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theMirrorAndOfirDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.MIRROR_AND_OFIR).run(200, 25).ok());
        var summary = new BatchRunner(DeckSet.MIRROR_AND_OFIR, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 25);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theThronebreakerDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.THRONEBREAKER).run(200, 25).ok());
        var summary = new BatchRunner(DeckSet.THRONEBREAKER, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 25);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theCursedToadDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.CURSED_TOAD).run(200, 25).ok());
        var summary = new BatchRunner(DeckSet.CURSED_TOAD, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 25);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theUroborosDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.UROBOROS).run(200, 25).ok());
        var summary = new BatchRunner(DeckSet.UROBOROS, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 25);
        assertTrue(summary.ok(), summary::format);
    }

    @Test
    void theStarterDecksRunWithBothTiers() {
        assertTrue(new BatchRunner(DeckSet.STARTER).run(200, 14).ok());
        var summary = new BatchRunner(DeckSet.STARTER, Tier.LOOKAHEAD, Tier.LOOKAHEAD).run(10, 14);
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
