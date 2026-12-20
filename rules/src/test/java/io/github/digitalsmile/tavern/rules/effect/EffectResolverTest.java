package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.effect.Effect.Banish;
import io.github.digitalsmile.tavern.rules.effect.Effect.Boost;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChangeVitality;
import io.github.digitalsmile.tavern.rules.effect.Effect.Choose;
import io.github.digitalsmile.tavern.rules.effect.Effect.Damage;
import io.github.digitalsmile.tavern.rules.effect.Effect.Destroy;
import io.github.digitalsmile.tavern.rules.effect.Effect.Draw;
import io.github.digitalsmile.tavern.rules.effect.Effect.Fire;
import io.github.digitalsmile.tavern.rules.effect.Effect.GainArmor;
import io.github.digitalsmile.tavern.rules.effect.Effect.GiveStatus;
import io.github.digitalsmile.tavern.rules.effect.Effect.Heal;
import io.github.digitalsmile.tavern.rules.effect.Effect.Move;
import io.github.digitalsmile.tavern.rules.effect.Effect.Purify;
import io.github.digitalsmile.tavern.rules.effect.Effect.RemoveStatus;
import io.github.digitalsmile.tavern.rules.effect.Effect.SetPower;
import io.github.digitalsmile.tavern.rules.effect.Effect.Spawn;
import io.github.digitalsmile.tavern.rules.effect.Effect.Summon;
import io.github.digitalsmile.tavern.rules.effect.Effect.TurnEnd;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.ArmorChanged;
import io.github.digitalsmile.tavern.rules.event.Event.CardDestroyed;
import io.github.digitalsmile.tavern.rules.event.Event.CardMoved;
import io.github.digitalsmile.tavern.rules.event.Event.CardSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.ChoiceRequested;
import io.github.digitalsmile.tavern.rules.event.Event.DrawSkipped;
import io.github.digitalsmile.tavern.rules.event.Event.PowerChanged;
import io.github.digitalsmile.tavern.rules.event.Event.StatusChanged;
import io.github.digitalsmile.tavern.rules.event.Event.VitalityChanged;
import io.github.digitalsmile.tavern.rules.event.PowerChangeCause;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestScripts;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectResolverTest {

    private final EffectResolver resolver = new EffectResolver(TestScripts.SCRIPTS, TestScripts.CATALOG);
    private final List<Effect> produced = new ArrayList<>();
    private final List<Event> events = new ArrayList<>();

    private void resolve(GameState state, Effect effect) {
        resolver.resolve(state, effect, 0, produced, events);
    }

    @Test
    void armorAbsorbsDamageBeforePower() {
        var state = Given.state().melee(1, unit(1, 5)).hand(1, unit(2, 1)).build();
        state.setArmor(0, 2);
        resolve(state, new Damage(9, 0, 3, false));
        assertEquals(0, state.armor(0));
        assertEquals(4, state.power(0));
        assertEquals(List.of(new ArmorChanged(0, 2, 0, PowerChangeCause.DAMAGE),
                new PowerChanged(0, 5, 4, PowerChangeCause.DAMAGE, 9)), events);
    }

    @Test
    void damageCanIgnoreArmor() {
        var state = Given.state().melee(1, unit(1, 5)).build();
        state.setArmor(0, 2);
        resolve(state, new Damage(9, 0, 3, true));
        assertEquals(2, state.armor(0));
        assertEquals(2, state.power(0));
    }

    @Test
    void aShieldBlocksOneWholeInstanceOfDamage() {
        var state = Given.state().melee(1, unit(1, 5)).build();
        state.addStatus(0, Status.SHIELD);
        resolve(state, new Damage(9, 0, 30, false));
        assertEquals(5, state.power(0));
        assertEquals(List.of(new StatusChanged(0, Status.SHIELD, false)), events);
        resolve(state, new Damage(9, 0, 2, false));
        assertEquals(3, state.power(0));
    }

    @Test
    void lethalDamageDestroysAndQueuesTheDeathwish() {
        var state = Given.state().ranged(1, TestScripts.MARTYR).build();
        state.setPower(0, 4);
        resolve(state, new Damage(9, 0, 4, false));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        assertEquals(TestScripts.MARTYR.power(), state.power(0), "power is reset in the graveyard");
        assertEquals(List.of(new Fire(0, Trigger.DEATHWISH, 1, Zone.RANGED, Fire.neighbours(-1, -1))), produced);
        assertTrue(events.contains(new CardDestroyed(0, 1, Zone.RANGED)));
        assertTrue(events.contains(new CardMoved(0, 1, Zone.RANGED, 1, Zone.GRAVEYARD, 0)));
    }

    @Test
    void aDoomedUnitIsBanishedAndItsDeathwishRuns() {
        var state = Given.state().melee(1, TestScripts.MARTYR).build();
        state.addStatus(0, Status.DOOMED);
        resolve(state, new Destroy(9, 0));
        assertEquals(Zone.BANISHED, state.zoneOf(0));
        assertEquals(0, state.statuses(0), "board data is cleared");
        assertEquals(List.of(new Fire(0, Trigger.DEATHWISH, 1, Zone.MELEE, Fire.neighbours(-1, -1))), produced,
                "Doomed changes where the unit goes, not that it was destroyed (Harald's Pal)");
    }

    @Test
    void aLockedUnitHasNoDeathwish() {
        var state = Given.state().melee(1, TestScripts.MARTYR).build();
        state.addStatus(0, Status.LOCK);
        resolve(state, new Destroy(9, 0));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        assertTrue(produced.isEmpty());
    }

    @Test
    void banishIsNoDestruction() {
        var state = Given.state().melee(1, TestScripts.MARTYR).build();
        resolve(state, new Banish(9, 0));
        assertEquals(Zone.BANISHED, state.zoneOf(0));
        assertTrue(produced.isEmpty());
        assertTrue(events.stream().noneMatch(CardDestroyed.class::isInstance));
    }

    @Test
    void boostArmorAndSetPower() {
        var state = Given.state().melee(0, unit(1, 3)).hand(0, unit(2, 2)).build();
        resolve(state, new Boost(9, 0, 2));
        resolve(state, new GainArmor(9, 0, 3));
        resolve(state, new Boost(9, 1, 4));
        assertEquals(5, state.power(0));
        assertEquals(3, state.armor(0));
        assertEquals(6, state.power(1), "hand cards can be boosted");
        resolve(state, new SetPower(9, 0, 0));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0), "power 0 destroys a board unit");
    }

    @Test
    void effectsOnCardsOffTheBoardFizzle() {
        var state = Given.state().hand(0, unit(1, 3)).graveyard(0, unit(2, 2)).build();
        resolve(state, new Damage(9, 0, 1, false));
        resolve(state, new GainArmor(9, 1, 1));
        resolve(state, new Boost(9, 1, 1));
        resolve(state, new GiveStatus(9, 1, Status.LOCK));
        assertEquals(3, state.power(0));
        assertEquals(2, state.power(1));
        assertTrue(events.isEmpty());
    }

    @Test
    void moveGoesToTheEndOfTheOtherRowUnlessItIsFull() {
        var state = Given.state().melee(0, unit(1, 1)).ranged(0, unit(2, 2)).build();
        resolve(state, new Move(9, 0, Row.RANGED));
        assertEquals(List.of(1, 0), List.of(state.cardAt(0, Zone.RANGED, 0), state.cardAt(0, Zone.RANGED, 1)));
        var full = Given.state().melee(0, unit(1, 1)).ranged(0, nine()).build();
        resolve(full, new Move(9, 0, Row.RANGED));
        assertEquals(Zone.MELEE, full.zoneOf(0));
    }

    @Test
    void spawnAddsAnInstanceWithItsScriptStatuses() {
        var state = Given.state().turn(7).melee(0, unit(1, 1), unit(2, 2)).build();
        resolve(state, new Spawn(9, TestScripts.TOKEN.id(), 0, Row.MELEE, 1));
        int token = state.instanceCount() - 1;
        assertEquals(1, state.indexOf(token));
        assertTrue(state.hasStatus(token, Status.DOOMED));
        assertEquals(7, state.enteredTurn(token));
        assertEquals(List.of(new CardSpawned(token, TestScripts.TOKEN.id(), 0, Row.MELEE, 1)), events);
        resolve(state, new Spawn(9, TestScripts.TOKEN.id(), 0, Row.MELEE, -1));
        assertEquals(3, state.indexOf(state.instanceCount() - 1), "-1 = right end");
    }

    @Test
    void spawnFizzlesOnAFullRow() {
        var state = Given.state().melee(0, nine()).build();
        int before = state.instanceCount();
        resolve(state, new Spawn(9, TestScripts.TOKEN.id(), 0, Row.MELEE, -1));
        assertEquals(before, state.instanceCount());
    }

    @Test
    void drawTakesTheTopCardOrReportsWhyNot() {
        var state = Given.state().deck(0, unit(1, 1), unit(2, 2)).build();
        resolve(state, new Draw(9, 0));
        assertEquals(Zone.HAND, state.zoneOf(1));
        var empty = Given.state().build();
        assertEquals(Optional.of(DrawSkipped.Reason.DECK_EMPTY), EffectResolver.draw(empty, 0, events));
    }

    @Test
    void statusEventsOnlyOnChange() {
        var state = Given.state().melee(0, unit(1, 1)).build();
        resolve(state, new GiveStatus(9, 0, Status.LOCK));
        resolve(state, new GiveStatus(9, 0, Status.LOCK));
        resolve(state, new RemoveStatus(9, 0, Status.LOCK));
        resolve(state, new RemoveStatus(9, 0, Status.LOCK));
        assertEquals(List.of(new StatusChanged(0, Status.LOCK, true), new StatusChanged(0, Status.LOCK, false)), events);
    }

    @Test
    void aChooseWithOptionsOpensAChoiceAndWithoutOptionsFizzles() {
        var state = Given.state().melee(0, TestScripts.STRIKER).melee(1, unit(1, 1)).build();
        resolve(state, new Choose(0, 1, 0, Zone.MELEE));
        assertEquals(Optional.of(new PendingChoice(0, List.of(1), 0, 1, Zone.MELEE, 0)), state.pendingChoice());
        assertEquals(List.of(new ChoiceRequested(0, 0, List.of(1))), events);

        var lonely = Given.state().melee(0, TestScripts.STRIKER).build();
        resolve(lonely, new Choose(0, 1, 0, Zone.MELEE));
        assertTrue(lonely.pendingChoice().isEmpty());
    }

    @Test
    void veilBlocksOtherStatusesAndBleeding() {
        var state = Given.state().melee(0, unit(1, 5)).build();
        state.addStatus(0, Status.VEIL);
        resolve(state, new GiveStatus(9, 0, Status.LOCK));
        resolve(state, new ChangeVitality(9, 0, -3));
        resolve(state, new GiveStatus(9, 0, Status.VEIL));
        assertEquals(Status.VEIL.bit(), state.statuses(0));
        assertEquals(0, state.vitality(0));
        assertTrue(events.isEmpty());
    }

    @Test
    void vitalityAndBleedingCancelOut() {
        var state = Given.state().melee(0, unit(1, 5)).build();
        resolve(state, new ChangeVitality(9, 0, 2));
        resolve(state, new ChangeVitality(9, 0, -3));
        assertEquals(-1, state.vitality(0));
        assertEquals(List.of(new VitalityChanged(0, 0, 2), new VitalityChanged(0, 2, -1)), events);
    }

    @Test
    void purifyRemovesEveryStatusAndHealRestoresBasePowerOnly() {
        var state = Given.state().melee(0, unit(1, 5), unit(2, 5)).build();
        state.setStatuses(0, Status.mask(Status.LOCK, Status.SHIELD, Status.DOOMED));
        state.setVitality(0, -2);
        resolve(state, new Purify(9, 0));
        assertEquals(0, state.statuses(0));
        assertEquals(0, state.vitality(0));
        state.setPower(0, 2);
        state.setPower(1, 8);
        resolve(state, new Heal(9, 0));
        resolve(state, new Heal(9, 1));
        assertEquals(List.of(5, 8), List.of(state.power(0), state.power(1)));
    }

    @Test
    void summonFiresTheSummonedTriggerAndFizzlesOffTheDeckOrOnAFullRow() {
        var state = Given.state().deck(0, TestScripts.RESERVIST).hand(0, TestScripts.RESERVIST).build();
        resolve(state, new Summon(9, 0, 0, Row.RANGED));
        assertEquals(Zone.RANGED, state.zoneOf(0));
        assertEquals(List.of(new Fire(0, Trigger.SUMMONED, 0, Zone.RANGED, Zone.DECK.ordinal())), produced);
        resolve(state, new Summon(9, 1, 0, Row.RANGED));
        assertEquals(Zone.HAND, state.zoneOf(1), "only deck cards are summoned");
        var full = Given.state().deck(0, TestScripts.RESERVIST).ranged(0, nine()).build();
        resolve(full, new Summon(9, 0, 0, Row.RANGED));
        assertEquals(Zone.DECK, full.zoneOf(0));
    }

    @Test
    void turnEndOfALockedUnitOnlyTicksBleeding() {
        var state = Given.state().melee(0, TestScripts.GROWER).build();
        state.addStatus(0, Status.LOCK);
        state.setVitality(0, -1);
        resolve(state, new TurnEnd(0));
        assertEquals(2, state.power(0));
        assertTrue(produced.isEmpty());
    }

    @Test
    void stableHashesDependOnTypeAndData() {
        assertEquals(new Boost(1, 2, 3).stableHash(), new Boost(1, 2, 3).stableHash());
        assertTrue(new Boost(1, 2, 3).stableHash() != new GainArmor(1, 2, 3).stableHash());
        assertTrue(new Boost(1, 2, 3).stableHash() != new Boost(1, 2, 4).stableHash());
    }

    private static CardDef[] nine() {
        var defs = new CardDef[9];
        for (int i = 0; i < 9; i++) {
            defs[i] = unit(100 + i, 1);
        }
        return defs;
    }
}
