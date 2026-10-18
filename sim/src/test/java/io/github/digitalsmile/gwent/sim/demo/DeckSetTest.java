package io.github.digitalsmile.gwent.sim.demo;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The real-card deck sets take every value from the dump (ADR 0017).
@Tag("data")
class DeckSetTest {

    private final CardData data = CardData.standard();

    @Test
    void realCardDecksUseThePoolDefinitions() {
        for (var set : DeckSet.values()) {
            if (set == DeckSet.VANILLA) {
                continue;
            }
            for (var deck : Stream.of(set.deck0(), set.deck1()).toList()) {
                Stream.concat(Stream.of(deck.leader(), deck.stratagem()), deck.cards().stream())
                        .forEach(def -> assertSame(data.pool().require(def.id()), def, set + " " + def.id()));
            }
        }
    }

    @Test
    void theCatalogIsThePoolPlusTheDemoCards() {
        var catalog = DeckSet.SCRIPTED.catalog();

        assertEquals(data.pool().creatable(), catalog.creatable(), "Create offers come from the pool");
        assertTrue(catalog.creatable().stream().allMatch(CardDef::implemented));
        var demo = DemoDecks.northernRealms().cards().getFirst();
        assertEquals(demo, catalog.require(demo.id()), "old vanilla replays still resolve");
    }

    @Test
    void namesComeFromTheDump() {
        var ballista = 122301;
        var demo = DemoDecks.northernRealms().cards().getFirst().id();

        assertEquals("Ballista", DeckSet.STARTER.name(ballista));
        assertEquals(DemoDecks.name(demo), DeckSet.STARTER.name(demo));
        assertFalse(DeckSet.STARTER.name(demo).startsWith("#"));
    }
}
