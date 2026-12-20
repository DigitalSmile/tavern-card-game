package io.github.digitalsmile.tavern.roster.build;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.DeckValidator;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Deck builder's greedy pass (game-flow 3.3, ADR 0181).
class GreedyBuilderTest {

    private static final DeckRules MODERN = DeckRules.modern(RuleSet.STANDARD);
    private static final DeckValidator VALIDATOR = new DeckValidator(RuleSet.STANDARD);

    /// The test cards: 20 Northern Realms bronze units (ids 1000…) costing 5, 10 golds (2000…) costing 10,
    /// 10 Nilfgaard bronze units (3000…) costing 4 and 5 Neutral specials (4000…) costing 6.
    private static final List<CardDef> CARDS = cards();
    private static final CardCatalog CATALOG = CardCatalog.of(withCommand(CARDS));
    private static final GreedyBuilder BUILDER = new GreedyBuilder(CATALOG, RuleSet.STANDARD);

    private static List<CardDef> cards() {
        var cards = new ArrayList<CardDef>();
        for (int i = 0; i < 20; i++) {
            cards.add(TestCards.unit(1000 + i, 4, Faction.NORTHERN_REALMS, CardColor.BRONZE, 5));
        }
        for (int i = 0; i < 10; i++) {
            cards.add(TestCards.unit(2000 + i, 9, Faction.NORTHERN_REALMS, CardColor.GOLD, 10));
        }
        for (int i = 0; i < 10; i++) {
            cards.add(TestCards.unit(3000 + i, 4, Faction.NILFGAARD, CardColor.BRONZE, 4));
        }
        for (int i = 0; i < 5; i++) {
            cards.add(TestCards.card(4000 + i, Faction.NEUTRAL, CardType.SPECIAL, CardColor.BRONZE, 0, 6));
        }
        return List.copyOf(cards);
    }

    private static List<CardDef> withCommand(List<CardDef> cards) {
        var all = new ArrayList<>(cards);
        all.add(TestCards.LEADER);
        all.add(TestCards.STRATAGEM);
        return all;
    }

    /// Two copies of everything.
    private static CardStock all() {
        return CardStock.each(CARDS, 2);
    }

    private static Deck build(CardStock stock, DeckRules rules, ToDoubleFunction<CardDef> value) {
        return BUILDER.build(TestCards.LEADER, TestCards.STRATAGEM, stock, rules, value).orElseThrow();
    }

    private static long count(Deck deck, int from, int to) {
        return deck.cards().stream().filter(card -> card.id() >= from && card.id() < to).count();
    }

    @Test
    void theBestCardsGoInAsFarAsTheProvisionsAllowAndTheDeckIsLegal() {
        // given: the golds valued most, then the Nilfgaard units, then the rest
        ToDoubleFunction<CardDef> value = card -> card.id() >= 2000 && card.id() < 3000 ? 10
                : card.id() >= 3000 && card.id() < 4000 ? 5 : 1;
        // when
        var deck = build(all(), MODERN, value);
        // then: one copy of each gold, the twenty Nilfgaard units, and cheap fill within 165
        assertEquals(List.of(), VALIDATOR.validate(deck, MODERN));
        assertEquals(25, deck.cards().size());
        int provisions = deck.cards().stream().mapToInt(CardDef::provision).sum();
        assertTrue(provisions <= 165, "within the limit: " + provisions);
        assertTrue(count(deck, 2000, 3000) >= 5, "golds first while they fit: " + count(deck, 2000, 3000));
        assertTrue(deck.cards().stream().filter(card -> card.color() == CardColor.GOLD)
                .map(CardDef::id).distinct().count() == count(deck, 2000, 3000), "one copy of a gold");
    }

    @Test
    void offFactionCardsFollowTheRule() {
        ToDoubleFunction<CardDef> nilfgaardFirst = card -> card.faction() == Faction.NILFGAARD ? 10 : 1;
        var none = build(all(), new DeckRules(OffFaction.NONE, 150), nilfgaardFirst);
        assertEquals(0, count(none, 3000, 4000), "none: one faction and Neutral");
        var free = build(all(), MODERN, nilfgaardFirst);
        assertEquals(20, count(free, 3000, 4000), "free: as many as are valued");
        var limitedRules = new DeckRules(OffFaction.LIMITED, 150);
        var limited = build(all(), limitedRules, nilfgaardFirst);
        assertEquals(OffFaction.LIMIT, count(limited, 3000, 4000), "limited: six");
        assertEquals(List.of(), VALIDATOR.validate(limited, limitedRules), "their extra provision paid");
    }

    @Test
    void aSmallerAllowanceTakesCheaperCardsAndTheUnitsStayEnough() {
        // given: the specials and golds valued above the cheap units
        ToDoubleFunction<CardDef> value = card -> card.type() == CardType.SPECIAL ? 20
                : card.color() == CardColor.GOLD ? 10 : 1;
        var tight = new DeckRules(OffFaction.FREE, 110);
        // when
        var deck = build(all(), tight, value);
        // then
        assertEquals(List.of(), VALIDATOR.validate(deck, tight));
        assertTrue(deck.cards().stream().filter(card -> card.type() == CardType.UNIT).count() >= 13);
    }

    @Test
    void noDeckWhenTheStockCannotFillOne() {
        var few = CardStock.each(CARDS.subList(0, 10), 2);
        assertTrue(BUILDER.build(TestCards.LEADER, TestCards.STRATAGEM, few, MODERN, _ -> 1).isEmpty(), "20 cards");
        var golds = new HashMap<Integer, Integer>();
        CARDS.stream().filter(card -> card.color() == CardColor.GOLD).forEach(card -> golds.put(card.id(), 1));
        CARDS.stream().filter(card -> card.id() >= 4000).forEach(card -> golds.put(card.id(), 2));
        CARDS.stream().filter(card -> card.id() >= 1000 && card.id() < 1005).forEach(card -> golds.put(card.id(), 2));
        assertTrue(BUILDER.build(TestCards.LEADER, TestCards.STRATAGEM, new CardStock(golds),
                new DeckRules(OffFaction.FREE, 60), _ -> 1).isEmpty(), "too dear for the allowance");
    }

    @Test
    void aStockAddsUpItsCopies() {
        var stock = CardStock.EMPTY.plus(List.of(1, 1, 2));
        assertEquals(Map.of(1, 2, 2, 1), stock.copies());
        assertEquals(3, stock.size());
        assertEquals(0, stock.of(9));
    }
}
