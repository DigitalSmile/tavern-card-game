package io.github.digitalsmile.tavern.cards.starter;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.pool.CardPool;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.DeckValidator;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class StarterDecksTest {

    private static final Set<String> BASE_SETS = Set.of("BaseSet", "Unmillable");

    private final CardPool pool = CardData.standard().pool();
    private final DeckValidator validator = new DeckValidator(RuleSet.STANDARD);

    @Test
    void everyDeckIsLegal() {
        for (var starter : StarterDecks.all()) {
            var deck = starter.deck(pool);
            assertEquals(List.of(), validator.validate(deck), starter.name());
            assertEquals(starter.faction(), deck.leader().faction());
        }
    }

    @Test
    void theShapeIsAStarterDeck() {
        for (var starter : StarterDecks.all()) {
            var deck = starter.deck(pool);
            assertEquals(25, deck.cards().size(), starter.name());
            assertTrue(deck.cards().stream().filter(card -> card.type() == CardType.UNIT).count() >= 22, starter.name());
            assertEquals(8, deck.cards().stream().filter(card -> card.color() == CardColor.GOLD).count(), starter.name());
            int provisions = deck.cards().stream().mapToInt(CardDef::provision).sum();
            assertTrue(provisions <= RuleSet.STANDARD.baseProvisions() + deck.leader().provision() - 20,
                    starter.name() + " leaves room to grow: " + provisions);
            assertTrue(deck.cards().stream().allMatch(card -> card.faction() == starter.faction()
                    || card.faction() == Faction.NEUTRAL), starter.name());
        }
        assertEquals(List.of(142, 139, 136, 135, 128), StarterDecks.all().stream()
                .map(s -> s.deck(pool).cards().stream().mapToInt(CardDef::provision).sum()).toList());
        assertEquals(List.of(22L, 22L, 23L, 23L, 24L), StarterDecks.all().stream()
                .map(s -> s.deck(pool).cards().stream().filter(card -> card.type() == CardType.UNIT).count()).toList());
    }

    @Test
    void theDecksAreBaseSetDecksOfCollectibleCards() {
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
