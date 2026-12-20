package io.github.digitalsmile.tavern.tournament.collection;

import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.build.StarterPool;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A person's deck repaired after it lost cards (game-flow 4.3 and scenario 3, ADR 0185).
@Tag("data")
class RepairTest {

    private static final Repair REPAIR = new Repair(ModernFixtures.DATA.pool(), RuleSet.STANDARD, ModernFixtures.STARTER);
    private static final DeckCheck CHECK = new DeckCheck(RuleSet.STANDARD);

    /// The Collection without one copy of `card`.
    private static CardCollection without(CardCollection collection, int card) {
        var bound = new TreeMap<>(collection.bound().copies());
        var unbound = new TreeMap<>(collection.unbound().copies());
        var from = unbound.containsKey(card) ? unbound : bound;
        from.merge(card, -1, Integer::sum);
        from.values().removeIf(count -> count == 0);
        return new CardCollection(new CardStock(bound), new CardStock(unbound));
    }

    @Test
    void aDeckItsCollectionHoldsStaysAsItIs() {
        var deck = ModernFixtures.starting("nr-siege", OffFaction.FREE);
        var collection = ModernFixtures.start(deck).player().collection();
        var repaired = REPAIR.repair(deck, collection, new DeckRules(OffFaction.FREE, 130));
        assertEquals(deck, repaired.deck());
        assertEquals(collection, repaired.collection());
    }

    @Test
    void aSpareCardOfTheSameCostFillsTheHole() {
        var deck = ModernFixtures.starting("nr-siege", OffFaction.FREE);
        var start = ModernFixtures.start(deck).player().collection();
        var lost = deck.deck(ModernFixtures.DATA.pool()).cards().stream()
                .filter(card -> card.color() == CardColor.GOLD).findFirst().orElseThrow();
        var spare = ModernFixtures.COLLECTIBLE.stream().filter(card -> card.implemented()
                && card.provision() == lost.provision() && card.type() == lost.type() && card.color() == CardColor.GOLD
                && start.all().of(card.id()) == 0).findFirst().orElseThrow();
        var collection = new CardCollection(start.bound(), without(start, lost.id()).unbound().plus(List.of(spare.id())));
        var repaired = REPAIR.repair(deck, collection, new DeckRules(OffFaction.FREE, 150));
        assertEquals(1, CardStock.of(repaired.deck().list()).of(spare.id()));
        assertEquals(0, CardStock.of(repaired.deck().list()).of(lost.id()));
        assertEquals(collection, repaired.collection(), "no Conscript taken");
        assertEquals(List.of(), CHECK.problems(repaired.deck().deck(ModernFixtures.DATA.pool()),
                new Holding(repaired.collection(), 150), OffFaction.FREE));
    }

    @Test
    void withoutASpareAConscriptFillsItAndJoinsTheCollectionBound() {
        var deck = ModernFixtures.starting("nr-siege", OffFaction.FREE);
        var start = ModernFixtures.start(deck).player().collection();
        var lost = deck.deck(ModernFixtures.DATA.pool()).cards().stream()
                .filter(card -> card.provision() >= 9).findFirst().orElseThrow();
        var collection = without(start, lost.id());
        var repaired = REPAIR.repair(deck, collection, new DeckRules(OffFaction.FREE, 130));
        var cards = CardStock.of(repaired.deck().list());
        assertEquals(deck.list().cardIds().size(), repaired.deck().list().cardIds().size(), "the hole is filled");
        var taken = repaired.collection().bound().size() - collection.bound().size();
        assertEquals(1, taken, "a Conscript taken");
        var conscript = repaired.collection().bound().copies().entrySet().stream()
                .filter(entry -> entry.getValue() > collection.bound().of(entry.getKey())).findFirst().orElseThrow().getKey();
        assertTrue(ModernFixtures.STARTER.isConscript(conscript));
        assertTrue(cards.of(conscript) >= 1);
        assertEquals(List.of(), CHECK.problems(repaired.deck().deck(ModernFixtures.DATA.pool()),
                new Holding(repaired.collection(), 130), OffFaction.FREE));
    }

    @Test
    void withNothingToFillItTheHoleStaysAndTheDeckIsFlagged() {
        var deck = ModernFixtures.starting("nr-siege", OffFaction.NONE);
        var start = ModernFixtures.start(deck).player().collection();
        var lost = deck.deck(ModernFixtures.DATA.pool()).cards().stream()
                .filter(card -> card.provision() >= 9).findFirst().orElseThrow();
        var noConscripts = new Repair(ModernFixtures.DATA.pool(), RuleSet.STANDARD, new StarterPool(List.of()));
        var repaired = noConscripts.repair(deck, without(start, lost.id()), new DeckRules(OffFaction.NONE, 130));
        assertEquals(deck.list().cardIds().size() - 1, repaired.deck().list().cardIds().size());
        assertFalse(CHECK.problems(repaired.deck().deck(ModernFixtures.DATA.pool()),
                new Holding(repaired.collection(), 130), OffFaction.NONE).isEmpty(), "too few cards: flagged");
        assertEquals(Map.of(), repaired.collection().missing(repaired.deck().list()));
    }
}
