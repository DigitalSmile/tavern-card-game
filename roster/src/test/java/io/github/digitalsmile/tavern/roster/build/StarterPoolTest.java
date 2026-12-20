package io.github.digitalsmile.tavern.roster.build;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.DeckValidator;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Starter pool and its Conscripts on the game's cards (game-flow glossary, 4.3, 4.4; ADR 0183).
@Tag("data")
class StarterPoolTest {

    private static final CardData DATA = CardData.standard();
    private static final StarterPool POOL = StarterPool.of(DeckPool.standard(), DATA.pool());
    private static final ModernDecks MODERN = new ModernDecks(new CharacterDecks(DATA.pool(), RuleSet.STANDARD,
            CardRatings.standard()), DATA.pool().collectible().map(PoolEntry::def).toList());
    private static final DeckValidator VALIDATOR = new DeckValidator(RuleSet.STANDARD);
    /// A person's starting allowance: `S − 20`.
    private static final int START = RuleSet.STANDARD.baseProvisions() - 20;

    @Test
    void itHoldsTheStarterDecksMainCardsAndNoLeaderOrStratagem() {
        var expected = new HashSet<Integer>();
        DeckPool.standard().all().stream().filter(deck -> deck.starter())
                .forEach(deck -> expected.addAll(deck.list().cardIds()));
        assertEquals(expected, new HashSet<>(POOL.cards().stream().map(card -> card.id()).toList()));
        assertEquals(94, POOL.cards().size(), "the five starter decks' main cards");
        var stock = POOL.stock(RuleSet.STANDARD);
        for (var card : POOL.cards()) {
            assertTrue(POOL.contains(card.id()));
            assertEquals(RuleSet.STANDARD.maxCopies(card.color()), stock.of(card.id()), "a deck's copies of each");
        }
        var leader = DATA.pool().require(DeckPool.standard().all().getFirst().list().leaderId());
        assertThrows(IllegalArgumentException.class, () -> new StarterPool(List.of(leader)));
    }

    @Test
    void itsConscriptsAreItsBronzesOfFourProvisions() {
        var conscripts = POOL.conscripts();
        assertFalse(conscripts.isEmpty());
        for (var card : POOL.cards()) {
            boolean conscript = card.color() == CardColor.BRONZE && card.provision() == StarterPool.CONSCRIPT_PROVISION;
            assertEquals(conscript, conscripts.contains(card), card.id() + "");
            assertEquals(conscript, POOL.isConscript(card.id()), card.id() + "");
        }
        assertFalse(POOL.isConscript(DATA.pool().collectible().map(PoolEntry::def)
                .filter(card -> card.color() == CardColor.BRONZE && card.provision() == 4 && !POOL.contains(card.id()))
                .findFirst().orElseThrow().id()), "a 4-provision bronze outside the Starter pool is no Conscript");
    }

    @Test
    void underFreeAPersonNeverFallsBelowADeckOfConscripts() {
        var copies = new TreeMap<Integer, Integer>();
        POOL.conscripts().forEach(card -> copies.put(card.id(), RuleSet.STANDARD.maxCopies(card.color())));
        var conscripts = new CardStock(copies);
        var rules = new DeckRules(OffFaction.FREE, START);
        for (int leader : DeckPool.standard().leaders()) {
            var archetype = DeckPool.standard().archetype(leader).orElseThrow();
            var deck = MODERN.player(archetype, conscripts, rules).orElseThrow(() -> new AssertionError(archetype.id()));
            assertEquals(List.of(), VALIDATOR.validate(deck, rules), archetype.id());
            assertTrue(deck.cards().stream().allMatch(card -> card.type() != CardType.LEADER_ABILITY
                    && POOL.isConscript(card.id())), archetype.id());
        }
    }

    @Test
    void everyLeaderAbilityMakesALegalStartingDeckFromItAtTheStartingAllowance() {
        var stock = POOL.stock(RuleSet.STANDARD);
        for (var offFaction : OffFaction.values()) {
            var rules = new DeckRules(offFaction, START);
            for (int leader : DeckPool.standard().leaders()) {
                var archetype = DeckPool.standard().archetype(leader).orElseThrow();
                var deck = MODERN.player(archetype, stock, rules).orElseThrow(
                        () -> new AssertionError(archetype.id() + " " + offFaction));
                assertEquals(List.of(), VALIDATOR.validate(deck, rules), archetype.id() + " " + offFaction);
                assertTrue(deck.cards().stream().allMatch(card -> POOL.contains(card.id())), archetype.id());
            }
        }
    }
}
