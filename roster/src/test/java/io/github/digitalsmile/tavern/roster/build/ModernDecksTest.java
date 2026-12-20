package io.github.digitalsmile.tavern.roster.build;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.DeckValidator;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The decks of a Modern Random game (game-flow 3.3 and 7.4, ADR 0182).
@Tag("data")
class ModernDecksTest {

    private static final CardData DATA = CardData.standard();
    private static final ModernDecks MODERN = new ModernDecks(new CharacterDecks(DATA.pool(), RuleSet.STANDARD,
            CardRatings.standard()), DATA.pool().collectible().map(PoolEntry::def).toList());
    private static final DeckValidator VALIDATOR = new DeckValidator(RuleSet.STANDARD);

    @Test
    void everyArchetypeGivesThePlayerALegalDeckAroundItsLeaderAbility() {
        int offFaction = 0;
        for (var archetype : DeckPool.standard().all()) {
            var deck = MODERN.player(archetype);
            var own = archetype.deck(DATA.pool());
            assertEquals(List.of(), VALIDATOR.validate(deck, MODERN.rules()), archetype.id());
            assertEquals(own.leader(), deck.leader(), archetype.id());
            assertEquals(own.stratagem(), deck.stratagem(), archetype.id());
            offFaction += (int) deck.cards().stream().filter(card -> card.faction() != own.leader().faction()
                    && card.faction() != Faction.NEUTRAL).count();
        }
        assertTrue(offFaction > 0, "free mixes factions somewhere");
        assertEquals(MODERN.player(DeckPool.standard().all().getFirst()),
                MODERN.player(DeckPool.standard().all().getFirst()), "the same deck every time");
    }

    @Test
    void aCharacterPlaysTheDeckItBuildsFromItsCollection() {
        for (var character : Roster.standard().all()) {
            var deck = MODERN.character(character);
            assertEquals(List.of(), VALIDATOR.validate(deck, MODERN.rules()), character.id());
        }
    }
}
