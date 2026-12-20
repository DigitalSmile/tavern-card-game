package io.github.digitalsmile.tavern.roster.build.search;

import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.roster.build.search.SearchFixtures.card;
import static io.github.digitalsmile.tavern.roster.build.search.SearchFixtures.greedy;
import static io.github.digitalsmile.tavern.roster.build.search.SearchFixtures.holds;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// One- and two-card swaps (ADR 0187).
class SwapTest {

    @Test
    void aSwapTakesOneCopyOutAndPutsTheOtherCardIn() {
        // given: the greedy deck holds both copies of 1000 and no 1019
        var deck = greedy();
        assertTrue(holds(deck, 1000));
        assertFalse(holds(deck, 1019));
        // when
        var swapped = new Swap(List.of(card(1000)), List.of(card(1019))).apply(deck);
        // then
        assertEquals(deck.cards().size(), swapped.cards().size());
        assertTrue(holds(swapped, 1019));
        assertEquals(deck.cards().stream().filter(found -> found.id() == 1000).count() - 1,
                swapped.cards().stream().filter(found -> found.id() == 1000).count());
        assertEquals(deck.leader(), swapped.leader());
        assertEquals("[1000] -> [1019]", new Swap(List.of(card(1000)), List.of(card(1019))).toString());
    }

    @Test
    void aSwapTradesOneOrTwoCardsForAsManyThatTheDeckHolds() {
        assertThrows(IllegalArgumentException.class, () -> new Swap(List.of(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Swap(List.of(card(1000)), List.of(card(1001), card(1002))));
        assertThrows(IllegalArgumentException.class, () -> new Swap(List.of(card(1000), card(1001), card(1002)),
                List.of(card(1003), card(1004), card(1005))));
        assertThrows(IllegalArgumentException.class, () -> new Swap(List.of(card(1019)), List.of(card(1000)))
                .apply(greedy()));
    }
}
