package io.github.digitalsmile.tavern.roster.card;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class CardClassifierTest {

    private static final CardData DATA = CardData.standard();

    private static Set<CardClass> classes(String words) {
        var set = EnumSet.noneOf(CardClass.class);
        Arrays.stream(words.split(" ")).filter(word -> !word.isBlank()).map(CardClass::parse).forEach(set::add);
        return set;
    }

    @ParameterizedTest
    @CsvSource({
            "113301, removal",          // Alzur's Thunder: damage a unit by 5
            "113207, boost",            // Commander's Horn
            "122301, removal engine",   // Ballista: Deploy and Order damage an enemy
            "122202, engine boost protect", // Priscilla: heal an ally, boost
            "122211, removal engine",   // Margarita Laux-Antille: Order: lock an enemy
            "122403, draw",             // Vicovaro Novice: draw, then a card back on top
            "122312, boost",            // Field Medic: boost adjacent units
            "113319, removal",          // Dimeritium Shackles: lock a unit and damage it
    })
    void theCardsTheRulesLeanOnAreRead(int card, String expected) {
        assertEquals(classes(expected), CardClassifier.standard().of(DATA.pool().require(card)), DATA.name(card));
    }

    @Test
    void wordsMakeTheClasses() {
        assertEquals(Set.of(), CardClassifier.classify(DATA.pool().require(113301), "Boost self by 2."),
                "a self boost is not a boost");
        assertEquals(Set.of(CardClass.DRAW), CardClassifier.classify(DATA.pool().require(113301), "Draw a card."));
        assertEquals(Set.of(), CardClassifier.classify(DATA.pool().require(113301), "Your opponent draws a card."));
    }

    @ParameterizedTest
    @CsvSource({"nr-orders, removal", "nr-control, removal", "nr-knights, boost", "nr-shields, protect",
            "ng-control, draw", "ng-lockup, removal"})
    void theDecksOfTheRulesThatReadClassesHoldThem(String deck, String type) {
        var classes = CardClassifier.standard();
        List<CardDef> cards = DeckPool.standard().find(deck).orElseThrow().deck(DATA.pool()).cards();
        assertTrue(cards.stream().filter(card -> classes.is(card, CardClass.parse(type))).count() >= 3, deck);
        assertSame(classes, CardClassifier.standard(), "worked out once");
    }
}
