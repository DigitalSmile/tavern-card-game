package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.DeckValidator;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.tavern.roster.build.search.SearchFixtures.MODERN;
import static io.github.digitalsmile.tavern.roster.build.search.SearchFixtures.PROPOSALS;
import static io.github.digitalsmile.tavern.roster.build.search.SearchFixtures.VALUE;
import static io.github.digitalsmile.tavern.roster.build.search.SearchFixtures.greedy;
import static io.github.digitalsmile.tavern.roster.build.search.SearchFixtures.stock;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The swaps a search pass tries (game-flow 3.3, ADR 0187).
class SwapProposalsTest {

    private static final DeckValidator VALIDATOR = new DeckValidator(RuleSet.STANDARD);

    private static double gain(Swap swap) {
        return swap.in().stream().mapToDouble(VALUE).sum() - swap.out().stream().mapToDouble(VALUE).sum();
    }

    @Test
    void everySwapKeepsTheDeckLegalAndTheyComeTheLeastLossFirst() {
        // when
        var swaps = PROPOSALS.propose(greedy(), stock(), MODERN, VALUE, 60, true);
        // then
        assertEquals(60, swaps.size());
        for (var swap : swaps) {
            assertEquals(List.of(), VALIDATOR.validate(swap.apply(greedy()), MODERN), swap.toString());
        }
        for (int i = 1; i < swaps.size(); i++) {
            assertTrue(gain(swaps.get(i - 1)) >= gain(swaps.get(i)) - 1e-9, swaps.get(i - 1) + " before " + swaps.get(i));
        }
        assertTrue(swaps.stream().anyMatch(swap -> swap.out().size() == 2), "two-card swaps too");
        assertEquals(swaps, PROPOSALS.propose(greedy(), stock(), MODERN, VALUE, 60, true), "the same every time");
    }

    @Test
    void withoutPairsEverySwapTradesOneCardAndTheLimitHolds() {
        var swaps = PROPOSALS.propose(greedy(), stock(), MODERN, VALUE, 5, false);
        assertEquals(5, swaps.size());
        assertTrue(swaps.stream().allMatch(swap -> swap.out().size() == 1));
        assertEquals(List.of(), PROPOSALS.propose(greedy(), stock(), MODERN, VALUE, 0, true));
    }

    @Test
    void aCardComesInOnlyAsFarAsTheStockHoldsSpareCopies() {
        // given: a stock of exactly the deck's cards
        var deck = greedy();
        var exact = CardStock.EMPTY.plus(deck.cards().stream().map(CardDef::id).toList());
        // then: nothing to swap in
        assertEquals(List.of(), PROPOSALS.propose(deck, exact, MODERN, VALUE, 60, true));
        // and with one spare card more, every swap puts it in
        var spare = new CardStock(Map.of(1019, 1)).plus(exact);
        var swaps = PROPOSALS.propose(deck, spare, MODERN, VALUE, 60, true);
        assertTrue(!swaps.isEmpty());
        assertTrue(swaps.stream().allMatch(swap -> swap.in().stream().allMatch(card -> card.id() == 1019)
                && swap.in().size() == 1), swaps.toString());
    }
}
