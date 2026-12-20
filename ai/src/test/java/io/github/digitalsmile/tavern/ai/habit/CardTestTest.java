package io.github.digitalsmile.tavern.ai.habit;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardTestTest {

    private static final CardDef BALLISTA = new CardDef(1, Faction.NORTHERN_REALMS, CardType.UNIT, CardColor.BRONZE,
            Rarity.COMMON, 6, 0, 6, List.of("Machine", "Siege Engine"), Set.of("order", "cooldown"), 1, false, true);

    @Test
    void anyCardPasses() {
        assertTrue(CardTest.ANY.matches(BALLISTA));
    }

    @Test
    void oneKeywordOrCategoryOfTheListIsEnough() {
        assertTrue(new CardTest(Set.of("cooldown", "zeal"), Set.of(), Optional.empty(), Optional.empty())
                .matches(BALLISTA));
        assertTrue(new CardTest(Set.of(), Set.of("Soldier", "Machine"), Optional.empty(), Optional.empty())
                .matches(BALLISTA));
        assertFalse(new CardTest(Set.of("zeal"), Set.of(), Optional.empty(), Optional.empty()).matches(BALLISTA));
    }

    @Test
    void everyGivenPartMustHold() {
        var bronzeMachine = new CardTest(Set.of(), Set.of("Machine"), Optional.of(CardColor.BRONZE),
                Optional.of(CardType.UNIT));
        var goldMachine = new CardTest(Set.of(), Set.of("Machine"), Optional.of(CardColor.GOLD), Optional.empty());
        var special = new CardTest(Set.of("order"), Set.of(), Optional.empty(), Optional.of(CardType.SPECIAL));
        assertTrue(bronzeMachine.matches(BALLISTA));
        assertFalse(goldMachine.matches(BALLISTA));
        assertFalse(special.matches(BALLISTA));
    }
}
