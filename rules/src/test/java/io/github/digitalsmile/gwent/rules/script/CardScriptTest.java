package io.github.digitalsmile.gwent.rules.script;

import io.github.digitalsmile.gwent.rules.effect.Trigger;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardScriptTest {

    @Test
    void builderRecordsAbilitiesStatusesAndChoices() {
        var script = CardScript.builder()
                .statuses(Status.SHIELD, Status.ZEAL)
                .deploy(ctx -> ctx.choose(1))
                .choice(1, _ -> List.of(), (_, _) -> {
                })
                .order(OrderSpec.charges(3), _ -> {
                })
                .build();
        assertEquals(Status.mask(Status.SHIELD, Status.ZEAL), script.statuses());
        assertTrue(script.has(Trigger.DEPLOY));
        assertTrue(script.has(Trigger.ORDER));
        assertFalse(script.has(Trigger.DEATHWISH));
        assertEquals(3, script.order().orElseThrow().spec().charges());
        assertTrue(script.choices().containsKey(1));
        assertTrue(script.ability(Trigger.DEATHWISH).isEmpty());
    }

    @Test
    void eachPlainBuilderMethodSetsItsTrigger() {
        // given
        Ability first = _ -> {
        };
        Ability second = _ -> {
        };
        // when
        var script = CardScript.builder()
                .startPlacement(first).roundEnd(first).topOfDeck(first).gameStart(first).roundStart(first)
                .turnStart(first).exposed(first).summoned(first).turnEnd(first).deathwish(first)
                .deploy(first).deploy(second)
                .build();
        // then
        assertEquals(List.copyOf(TriggerAbilities.TRIGGERS), List.copyOf(script.abilities().asMap().keySet()),
                "in the triggers' order");
        for (var trigger : Trigger.values()) {
            boolean plain = TriggerAbilities.TRIGGERS.contains(trigger);
            assertEquals(plain, script.has(trigger), trigger::name);
            assertEquals(plain, script.ability(trigger).isPresent(), trigger::name);
        }
        assertSame(second, script.ability(Trigger.DEPLOY).orElseThrow(), "a later ability replaces an earlier one");
        assertSame(first, script.ability(Trigger.TURN_END).orElseThrow());
        assertEquals(TriggerAbilities.NONE, CardScript.builder().build().abilities());
        assertThrows(NullPointerException.class, () -> CardScript.builder().deploy(null));
    }

    @Test
    void aStepCanOnlyBeRegisteredOnce() {
        var builder = CardScript.builder().choice(1, _ -> List.of(), (_, _) -> {
        });
        assertThrows(IllegalArgumentException.class, () -> builder.choice(1, _ -> List.of(), (_, _) -> {
        }));
    }

    @Test
    void orderSpecs() {
        assertEquals(new OrderSpec(1, 0), OrderSpec.once());
        assertEquals(new OrderSpec(4, 0), OrderSpec.charges(4));
        assertEquals(new OrderSpec(-1, 2), OrderSpec.cooldown(2));
        assertEquals(new OrderSpec(0, 0), OrderSpec.charges(0), "Charges: 0");
        assertThrows(IllegalArgumentException.class, () -> new OrderSpec(-2, 0));
        assertThrows(IllegalArgumentException.class, () -> new OrderSpec(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> new OrderSpec(1, -1));
        assertThrows(IllegalArgumentException.class, () -> OrderSpec.cooldown(0));
    }

    @Test
    void statusMasks() {
        assertEquals(0b1001, Status.mask(Status.SHIELD, Status.ZEAL));
        assertTrue(Status.LOCK.in(Status.LOCK.bit()));
        assertFalse(Status.LOCK.in(Status.SHIELD.bit()));
    }
}
