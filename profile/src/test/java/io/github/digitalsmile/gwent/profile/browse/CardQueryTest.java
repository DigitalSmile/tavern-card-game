package io.github.digitalsmile.gwent.profile.browse;

import io.github.digitalsmile.gwent.profile.fixture.TestPool;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardQueryTest {

    private static final CardDef KNIGHT = TestPool.card(1, Faction.NORTHERN_REALMS, CardType.UNIT, CardColor.BRONZE, 5, 5);
    private static final CardDef GERALT = new CardDef(2, Faction.NEUTRAL, CardType.UNIT,
            CardColor.GOLD, KNIGHT.rarity(), 6, 0, 10, List.of("Witcher"), Set.of(), 2, false, true);

    @Test
    void allLetsEverythingThrough() {
        assertTrue(CardQuery.ALL.matches(KNIGHT, "Kaedweni Knight"));
        assertTrue(CardQuery.ALL.matches(GERALT, ""));
    }

    @Test
    void eachFilterNarrows() {
        assertFalse(CardQuery.ALL.withFactions(Set.of(Faction.NEUTRAL)).matches(KNIGHT, "Kaedweni Knight"));
        assertFalse(CardQuery.ALL.withTypes(Set.of(CardType.SPECIAL)).matches(KNIGHT, "Kaedweni Knight"));
        assertFalse(CardQuery.ALL.withColors(Set.of(CardColor.GOLD)).matches(KNIGHT, "Kaedweni Knight"));
        assertTrue(CardQuery.ALL.withColors(Set.of(CardColor.GOLD)).matches(GERALT, "Geralt"));
        assertTrue(CardQuery.ALL.withProvisions(5, 5).matches(KNIGHT, "Kaedweni Knight"));
        assertFalse(CardQuery.ALL.withProvisions(6, 20).matches(KNIGHT, "Kaedweni Knight"));
    }

    @Test
    void textMatchesEveryWordInTheNameOrACategoryInAnyCase() {
        assertTrue(CardQuery.ALL.withText("  KNIGHT kaed ").matches(KNIGHT, "Kaedweni Knight"));
        assertFalse(CardQuery.ALL.withText("knight geralt").matches(KNIGHT, "Kaedweni Knight"));
        assertTrue(CardQuery.ALL.withText("witch").matches(GERALT, "Геральт"));
        assertTrue(CardQuery.ALL.withText("геРАЛ").matches(GERALT, "Геральт"));
    }

    @Test
    void thePowerFilterLetsUnitsOfThatPowerThroughAndNothingWithoutPower() {
        var spell = TestPool.card(4, Faction.NEUTRAL, CardType.SPECIAL, CardColor.BRONZE, 0, 5);
        assertTrue(CardQuery.ALL.withPower(4, 6).matches(KNIGHT, "Kaedweni Knight"), "power " + KNIGHT.power());
        assertTrue(CardQuery.ALL.withPower(6, 9).matches(GERALT, "Geralt"));
        assertFalse(CardQuery.ALL.withPower(7, Integer.MAX_VALUE).matches(GERALT, "Geralt"));
        assertFalse(CardQuery.ALL.withPower(0, 3).matches(spell, "Spell"), "a special has no power to filter by");
        assertTrue(CardQuery.ALL.withPower(0, 3).withPower(0, Integer.MAX_VALUE).matches(spell, "Spell"),
                "every power again lets every card through");
        assertFalse(CardQuery.ALL.powerFiltered());
        assertThrows(IllegalArgumentException.class, () -> CardQuery.ALL.withPower(3, 2));
    }

    @Test
    void provisionsMustMakeARange() {
        assertThrows(IllegalArgumentException.class, () -> CardQuery.ALL.withProvisions(6, 5));
        assertThrows(IllegalArgumentException.class, () -> CardQuery.ALL.withProvisions(-1, 5));
    }

    @Test
    void costOrderIsDearestFirstGoldFirstThenByName() {
        var cheapGold = TestPool.card(3, Faction.NEUTRAL, CardType.UNIT, CardColor.GOLD, 1, 5);
        var cards = new ArrayList<>(List.of(KNIGHT, GERALT, cheapGold));
        cards.sort(CardOrder.byCost(id -> "#" + id));
        assertEquals(List.of(GERALT, cheapGold, KNIGHT), cards);
        cards.sort(CardOrder.byName(id -> id == 1 ? "a" : id == 2 ? "c" : "B"));
        assertEquals(List.of(KNIGHT, cheapGold, GERALT), cards);
    }
}
