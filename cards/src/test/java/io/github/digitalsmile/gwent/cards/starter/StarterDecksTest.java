package io.github.digitalsmile.gwent.cards.starter;

import io.github.digitalsmile.gwent.cards.pool.CardPool;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.DeckValidator;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StarterDecksTest {

    private static final Set<String> BASE_SETS = Set.of("BaseSet", "Unmillable");

    private final ScriptRegistry registry = ScriptRegistry.standard();
    private final DeckValidator validator = new DeckValidator(RuleSet.STANDARD);

    @Test
    void bothDecksAreLegalWithTheReferenceStats() {
        for (var starter : StarterDecks.all()) {
            var deck = starter.deck(registry.referenceCatalog());
            assertEquals(List.of(), validator.validate(deck), starter.name());
            assertEquals(starter.faction(), deck.leader().faction());
        }
    }

    @Test
    void theShapeIsAStarterDeck() {
        for (var starter : StarterDecks.all()) {
            var deck = starter.deck(registry.referenceCatalog());
            assertEquals(25, deck.cards().size(), starter.name());
            assertEquals(22, deck.cards().stream().filter(card -> card.type() == CardType.UNIT).count(), starter.name());
            assertEquals(8, deck.cards().stream().filter(card -> card.color() == CardColor.GOLD).count(), starter.name());
            int provisions = deck.cards().stream().mapToInt(CardDef::provision).sum();
            assertTrue(provisions <= RuleSet.STANDARD.baseProvisions() + deck.leader().provision() - 20,
                    starter.name() + " leaves room to grow: " + provisions);
            assertTrue(deck.cards().stream().allMatch(card -> card.faction() == starter.faction()
                    || card.faction() == Faction.NEUTRAL), starter.name());
        }
        assertEquals(List.of(142, 139), StarterDecks.all().stream()
                .map(s -> s.deck(registry.referenceCatalog()).cards().stream().mapToInt(CardDef::provision).sum()).toList());
    }

    @Test
    void theDecksAreLegalBaseSetDecksOfTheRealPoolWhenItIsPresent() throws IOException {
        var cardsJson = Path.of("../dump/card-data/cards.json");
        Assumptions.assumeTrue(Files.exists(cardsJson), "no card-import output in ../dump");
        var pool = CardPool.load(cardsJson, registry);
        for (var starter : StarterDecks.all()) {
            var deck = starter.deck(pool);
            assertEquals(List.of(), validator.validate(deck), starter.name() + ": every card is implemented and legal");
            for (var card : deck.cards()) {
                var entry = pool.entry(card.id()).orElseThrow();
                assertTrue(BASE_SETS.contains(entry.set()), card.id() + " is from " + entry.set());
                assertTrue(entry.collectible(), card.id() + " is collectible");
            }
        }
    }
}
