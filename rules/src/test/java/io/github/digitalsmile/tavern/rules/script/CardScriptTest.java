package io.github.digitalsmile.tavern.rules.script;

import io.github.digitalsmile.tavern.rules.effect.Effect;
import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;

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
    void deployTargetAsksTheTargetQuestionItRegisters() {
        // given
        Choice.Targets targets = _ -> List.of(7);
        Choice.Chosen chosen = (_, _) -> {
        };
        // when
        var script = CardScript.builder().deployTarget(targets, chosen).build();
        // then
        assertEquals(Set.of(CardScript.Builder.TARGET_STEP), script.choices().keySet());
        assertSame(targets, script.choices().get(CardScript.Builder.TARGET_STEP).targets());
        assertSame(chosen, script.choices().get(CardScript.Builder.TARGET_STEP).chosen());
        assertEquals(List.of(asked(CardScript.Builder.TARGET_STEP)), run(script.ability(Trigger.DEPLOY).orElseThrow()));
        assertFalse(script.has(Trigger.ORDER));
        assertEquals(1, CardScript.Builder.TARGET_STEP, "the step the expanded form `choose(1)` used");
    }

    @Test
    void orderTargetAsksTheTargetQuestionFromTheOrder() {
        // given
        Choice.Targets targets = _ -> List.of(7);
        Choice.Chosen chosen = (_, _) -> {
        };
        CardScript.Availability melee = (_, _) -> false;
        // when
        var always = CardScript.builder().orderTarget(OrderSpec.charges(2), targets, chosen).build();
        var onMelee = CardScript.builder().orderTarget(OrderSpec.cooldown(3), melee, targets, chosen).build();
        // then
        var order = always.order().orElseThrow();
        assertEquals(OrderSpec.charges(2), order.spec());
        assertSame(CardScript.Availability.ALWAYS, order.available());
        assertEquals(List.of(asked(CardScript.Builder.TARGET_STEP)), run(order.ability()));
        assertSame(chosen, always.choices().get(CardScript.Builder.TARGET_STEP).chosen());
        assertFalse(always.has(Trigger.DEPLOY));
        assertEquals(OrderSpec.cooldown(3), onMelee.order().orElseThrow().spec());
        assertSame(melee, onMelee.order().orElseThrow().available());
        assertSame(targets, onMelee.choices().get(CardScript.Builder.TARGET_STEP).targets());
    }

    @Test
    void theTargetQuestionIsRegisteredOnce() {
        Choice.Targets targets = _ -> List.of();
        Choice.Chosen chosen = (_, _) -> {
        };
        var builder = CardScript.builder().deployTarget(targets, chosen);
        assertThrows(IllegalArgumentException.class, () -> builder.orderTarget(OrderSpec.once(), targets, chosen));
    }

    /// What `ability` queues, run for card 0 of player 0 in the hand.
    private static List<Effect> run(Ability ability) {
        var out = new ArrayList<Effect>();
        var state = Given.state().hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        ability.run(new EffectContext(state, 0, 0, Zone.HAND, out));
        return out;
    }

    /// The question `step`, asked by card 0 of player 0 from the hand.
    private static Effect asked(int step) {
        return new Effect.Choose(0, step, 0, Zone.HAND);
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
