package io.github.digitalsmile.gwent.roster.build;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.pool.PoolEntry;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Game-flow 4.3's coverage rule on the game's cards and roster (ADR 0183).
@Tag("data")
class CoverageTest {

    private static final CardData DATA = CardData.standard();
    private static final List<CardDef> COLLECTIBLE = DATA.pool().collectible().map(PoolEntry::def).toList();
    private static final CharacterDecks DECKS = new CharacterDecks(DATA.pool(), RuleSet.STANDARD, CardRatings.standard());
    private static final StarterPool STARTER = StarterPool.of(DeckPool.standard(), DATA.pool());

    @Test
    void theStarterPoolAndThePoolsCoverWhatTheyHold() {
        var uncovered = Coverage.uncovered(COLLECTIBLE, STARTER, Roster.standard().all(), DECKS);
        for (var card : uncovered) {
            assertFalse(STARTER.contains(card.id()), card.id() + "");
        }
        var withoutPools = Coverage.uncovered(COLLECTIBLE, STARTER, List.of(), DECKS);
        assertTrue(withoutPools.size() > uncovered.size(), "the Characters' pools cover cards besides");
        assertTrue(withoutPools.containsAll(uncovered));
    }
}
