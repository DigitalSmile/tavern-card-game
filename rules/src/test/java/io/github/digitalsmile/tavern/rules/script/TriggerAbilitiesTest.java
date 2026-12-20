package io.github.digitalsmile.tavern.rules.script;

import io.github.digitalsmile.tavern.rules.effect.Trigger;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TriggerAbilitiesTest {

    private final Ability deploy = _ -> {
    };
    private final Ability turnEnd = _ -> {
    };

    @Test
    void theAbilitiesAreAnUnmodifiableMapInTheTriggersOrder() {
        // when
        var abilities = TriggerAbilities.of(Map.of(Trigger.TURN_END, turnEnd, Trigger.DEPLOY, deploy));
        // then
        assertEquals(List.of(Trigger.DEPLOY, Trigger.TURN_END), List.copyOf(abilities.asMap().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> abilities.asMap().put(Trigger.DEATHWISH, deploy));
        assertEquals(abilities, TriggerAbilities.of(Map.of(Trigger.DEPLOY, deploy, Trigger.TURN_END, turnEnd)));
        assertNotEquals(abilities, TriggerAbilities.of(Map.of(Trigger.DEPLOY, deploy)));
        assertTrue(TriggerAbilities.NONE.asMap().isEmpty());
    }

    @Test
    void aLookupHandsOutTheSameOptionalEveryTime() {
        var abilities = TriggerAbilities.of(Map.of(Trigger.DEPLOY, deploy));
        assertSame(deploy, abilities.get(Trigger.DEPLOY).orElseThrow());
        assertSame(abilities.get(Trigger.DEPLOY), abilities.get(Trigger.DEPLOY));
        assertTrue(abilities.has(Trigger.DEPLOY));
        for (var trigger : EnumSet.complementOf(EnumSet.of(Trigger.DEPLOY))) {
            assertFalse(abilities.has(trigger), trigger::name);
            assertTrue(abilities.get(trigger).isEmpty(), trigger::name);
        }
    }

    @Test
    void onlyTheTriggersWithAnAbilityOfTheirOwnAreKeys() {
        assertEquals(EnumSet.of(Trigger.ORDER, Trigger.TIMER, Trigger.DEATHBLOW, Trigger.GRACE),
                EnumSet.complementOf(EnumSet.copyOf(TriggerAbilities.TRIGGERS)));
        for (var trigger : EnumSet.complementOf(EnumSet.copyOf(TriggerAbilities.TRIGGERS))) {
            assertThrows(IllegalArgumentException.class, () -> TriggerAbilities.of(Map.of(trigger, deploy)),
                    trigger::name);
        }
    }
}
