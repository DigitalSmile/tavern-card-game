package io.github.digitalsmile.tavern.tournament.collection;

import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The entrants' Collections at the start of a Modern Run (game-flow 4.3, ADR 0183).
@Tag("data")
class CardCollectionTest {

    @Test
    void aPersonsStartingDeckIsTheirCollectionItsConscriptCardsBound() {
        var deck = ModernFixtures.starting("nr-siege", OffFaction.FREE);
        var collection = ModernFixtures.start(deck).player().collection();
        assertEquals(CardStock.of(deck.list()), collection.all());
        collection.bound().copies().keySet().forEach(card -> assertTrue(ModernFixtures.STARTER.isConscript(card)));
        collection.unbound().copies().keySet().forEach(card -> assertTrue(!ModernFixtures.STARTER.isConscript(card)));
        assertTrue(collection.unbound().size() > 0, "a starting deck is stakeable");
        assertEquals(Map.of(), collection.missing(deck.list()));
    }

    @Test
    void decksOfALineupShareTheirCardsInTheCollection() {
        var siege = ModernFixtures.starting("nr-siege", OffFaction.FREE);
        var knights = ModernFixtures.starting("ng-knights", OffFaction.FREE);
        var collection = ModernFixtures.start(siege, knights).player().collection();
        var all = collection.all();
        var one = CardStock.of(siege.list());
        var two = CardStock.of(knights.list());
        all.copies().forEach((card, copies) -> assertEquals(Math.max(one.of(card), two.of(card)), copies));
        assertEquals(Map.of(), collection.missing(siege.list()));
        assertEquals(Map.of(), collection.missing(knights.list()));
    }

    @Test
    void aCharacterHoldsItsPredefinedDeckBoundAndItsPoolUnbound() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var pool = ModernFixtures.DECKS.pool(zyvik, ModernFixtures.COLLECTIBLE);
        var collection = CardCollection.character(zyvik.deck().list(), pool);
        assertEquals(CardStock.of(zyvik.deck().list()), collection.bound());
        assertEquals(pool.size(), collection.unbound().size());
        pool.stream().map(CardDef::id).forEach(card -> assertEquals(1, collection.unbound().of(card)));
    }

    @Test
    void itTellsTheCopiesADeckLacks() {
        var deck = ModernFixtures.starting("nr-siege", OffFaction.FREE);
        var collection = ModernFixtures.start(deck).player().collection();
        var cards = new ArrayList<>(deck.list().cardIds());
        int outside = ModernFixtures.COLLECTIBLE.stream().filter(card -> collection.all().of(card.id()) == 0)
                .findFirst().orElseThrow().id();
        int replaced = cards.set(0, outside);
        // a card other than the one replaced, which may stand in the deck twice
        int doubled = cards.stream().filter(card -> card != replaced && card != outside).findFirst().orElseThrow();
        cards.add(doubled);
        var list = new DeckList(deck.list().leaderId(), deck.list().stratagemId(), cards);
        var missing = collection.missing(list);
        assertEquals(1, missing.get(outside));
        int twice = (int) cards.stream().filter(card -> card == doubled).count();
        assertEquals(List.of(twice - collection.all().of(doubled)), List.of(missing.get(doubled)));
    }
}
