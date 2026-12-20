package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.deck.DeckValidator;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DemoDecksTest {

    @Test
    void bothDecksAreLegalUnderTheStandardRules() {
        var validator = new DeckValidator(RuleSet.STANDARD);
        assertEquals(List.of(), validator.validate(DemoDecks.northernRealms()));
        assertEquals(List.of(), validator.validate(DemoDecks.nilfgaard()));
    }

    @Test
    void decksAreVanillaUnitsOnly() {
        for (var deck : List.of(DemoDecks.northernRealms(), DemoDecks.nilfgaard())) {
            assertEquals(25, deck.cards().size());
            assertTrue(deck.cards().stream().allMatch(card -> card.type() == CardType.UNIT && card.keywords().isEmpty()));
        }
    }

    @Test
    void catalogResolvesTheDeckLists() {
        var catalog = DemoDecks.catalog();
        for (var deck : List.of(DemoDecks.northernRealms(), DemoDecks.nilfgaard())) {
            assertEquals(deck, DeckList.of(deck).resolve(catalog));
        }
    }

    @Test
    void everyCardHasAName() {
        for (var deck : List.of(DemoDecks.northernRealms(), DemoDecks.nilfgaard())) {
            assertFalse(DemoDecks.name(deck.leader().id()).startsWith("#"));
            assertFalse(DemoDecks.name(deck.stratagem().id()).startsWith("#"));
            deck.cards().forEach(card -> assertFalse(DemoDecks.name(card.id()).startsWith("#")));
        }
        assertEquals("#1", DemoDecks.name(1));
    }
}
