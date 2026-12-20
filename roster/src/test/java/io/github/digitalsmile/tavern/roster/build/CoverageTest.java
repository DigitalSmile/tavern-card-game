package io.github.digitalsmile.tavern.roster.build;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Game-flow 4.3's coverage rule on the game's cards and roster (ADR 0183): "every scripted, ownable card is in
/// the Starter pool or in the starting pool of at least one Character. The T5 Character holds every card as a
/// backstop." A Predefined deck's cards are Bound, so they do not count: nobody can win them.
@Tag("data")
class CoverageTest {

    private static final CardData DATA = CardData.standard();
    private static final List<CardDef> COLLECTIBLE = DATA.pool().collectible().map(PoolEntry::def).toList();
    private static final CharacterDecks DECKS = new CharacterDecks(DATA.pool(), RuleSet.STANDARD, CardRatings.standard());
    private static final StarterPool STARTER = StarterPool.of(DeckPool.standard(), DATA.pool());

    @Test
    void theStarterPoolAndThePoolsCoverWhatTheyHold() {
        var uncovered = uncovered(Roster.standard().all());
        for (var card : uncovered) {
            assertFalse(STARTER.contains(card.id()), card.id() + "");
        }
        var withoutPools = uncovered(List.of());
        assertTrue(withoutPools.size() > uncovered.size(), "the Characters' pools cover cards besides");
        assertTrue(withoutPools.containsAll(uncovered));
    }

    /// The scripted, ownable cards that neither the Starter pool nor any of `characters`' Unbound pools holds,
    /// by id.
    private static List<CardDef> uncovered(Collection<CharacterProfile> characters) {
        var covered = new HashSet<Integer>();
        STARTER.cards().forEach(card -> covered.add(card.id()));
        for (var character : characters) {
            DECKS.pool(character, COLLECTIBLE).forEach(card -> covered.add(card.id()));
        }
        return COLLECTIBLE.stream().filter(card -> card.implemented() && card.type() != CardType.LEADER_ABILITY
                        && card.type() != CardType.STRATAGEM && !covered.contains(card.id()))
                .sorted(Comparator.comparingInt(CardDef::id)).toList();
    }
}
