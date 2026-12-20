package io.github.digitalsmile.tavern.tournament.stake;

import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.collection.ModernFixtures;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Who may stake what, and how Characters stake and pay into a Pot (game-flow 4.3, ADR 0185).
@Tag("data")
class StakeChoicesTest {

    private static final StakeChoices CHOICES = new StakeChoices(ModernFixtures.DECKS);
    private static final Lineup SIEGE = Lineup.of(DeckPool.standard().find("nr-siege").orElseThrow());

    /// The distinct cards of Siege of `band`, the cheapest first.
    private static List<CardDef> siege(Band band) {
        return SIEGE.decks().getFirst().deck(ModernFixtures.DATA.pool()).cards().stream().distinct()
                .filter(card -> Band.of(card.provision()).equals(Optional.of(band)))
                .sorted(Comparator.comparingInt(CardDef::provision).thenComparingInt(CardDef::id)).toList();
    }

    private static CardCollection unbound(Map<Integer, Integer> copies) {
        return new CardCollection(CardStock.EMPTY, new CardStock(copies));
    }

    @Test
    void anEntrantStakesItsUnboundCardsItsLineupHolds() {
        var two = siege(Band.II).getFirst();
        int outside = ModernFixtures.COLLECTIBLE.stream().filter(card -> card.provision() == 7
                && CardStock.of(SIEGE.decks().getFirst().list()).of(card.id()) == 0).findFirst().orElseThrow().id();
        var offered = CHOICES.offered(unbound(Map.of(two.id(), 5, outside, 1)), SIEGE);
        assertEquals(CardStock.of(SIEGE.decks().getFirst().list()).of(two.id()), offered.of(two.id()),
                "no more copies than the deck holds");
        assertEquals(0, offered.of(outside), "a card no deck of the Lineup holds");
    }

    @Test
    void aBandIsCoveredByACardOfItOrTwoOfTheBandBelow() {
        var one = siege(Band.I);
        var two = siege(Band.II).getFirst();
        var oneCard = CHOICES.offered(unbound(Map.of(one.getFirst().id(), 1)), SIEGE);
        assertTrue(CHOICES.covers(oneCard, Band.I));
        assertFalse(CHOICES.covers(oneCard, Band.II));
        var twoCards = CHOICES.offered(unbound(Map.of(one.get(0).id(), 1, one.get(1).id(), 1)), SIEGE);
        assertTrue(CHOICES.covers(twoCards, Band.II), "trade up");
        var withTwo = CHOICES.offered(unbound(Map.of(two.id(), 1, one.getFirst().id(), 1)), SIEGE);
        assertEquals(List.of(Band.II, Band.I), CHOICES.bands(withTwo, twoCards), "the highest first");
        assertEquals(List.of(Band.I), CHOICES.bands(withTwo, oneCard));
        assertEquals(List.of(), CHOICES.bands(withTwo, CardStock.EMPTY));
        assertTrue(CHOICES.valid(Stake.of(two.id()), Band.II, withTwo));
        assertTrue(CHOICES.valid(Stake.tradeUp(one.get(0).id(), one.get(1).id()), Band.II, twoCards));
        assertFalse(CHOICES.valid(Stake.of(two.id()), Band.I, withTwo), "a card of another band");
        assertFalse(CHOICES.valid(Stake.tradeUp(one.get(0).id(), one.get(0).id()), Band.II, twoCards),
                "two copies of a card held once");
        assertEquals(Optional.of(Stake.of(one.getFirst().id())), CHOICES.cheapest(Band.I, withTwo));
        assertEquals(Optional.of(Stake.tradeUp(one.get(0).id(), one.get(1).id())), CHOICES.cheapest(Band.II, twoCards));
    }

    @Test
    void aCharacterStakesWhatItWonFromThisOpponentThenItsBestCardThenTradesUp() {
        var irina = Roster.standard().find("irina-renarde").orElseThrow();
        var value = ModernFixtures.DECKS.value(irina);
        var twos = siege(Band.II);
        var copies = new TreeMap<Integer, Integer>();
        twos.forEach(card -> copies.put(card.id(), 1));
        var offered = CHOICES.offered(unbound(copies), SIEGE);
        var best = twos.stream().max(Comparator.comparingDouble(value::applyAsDouble)
                .thenComparing(Comparator.comparingInt(CardDef::id).reversed())).orElseThrow();
        assertEquals(Optional.of(Stake.of(best.id())), CHOICES.character(irina, Band.II, offered, Map.of()));
        var worst = twos.stream().filter(card -> card != best).findFirst().orElseThrow();
        assertEquals(Optional.of(Stake.of(worst.id())), CHOICES.character(irina, Band.II, offered,
                Map.of(worst.id(), 1)), "a card won from this opponent first");
        assertEquals(Optional.empty(), CHOICES.character(irina, Band.IV, offered, Map.of()));
        var traded = CHOICES.character(irina, Band.III, offered, Map.of()).orElseThrow();
        assertTrue(traded.tradedUp());
        assertTrue(CHOICES.valid(traded, Band.III, offered));
        var pot = CHOICES.pot(irina, Band.II, offered).orElseThrow();
        var least = twos.stream().min(Comparator.comparingDouble(value::applyAsDouble)
                .thenComparingInt(CardDef::id)).orElseThrow();
        assertEquals(Stake.of(least.id()), pot, "the Pot gets the card it values least");
        assertEquals(Optional.empty(), CHOICES.pot(irina, Band.I, CardStock.EMPTY));
    }
}
