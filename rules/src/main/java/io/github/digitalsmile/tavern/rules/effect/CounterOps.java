package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.effect.Effect.Fire;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.ChargesChanged;
import io.github.digitalsmile.tavern.rules.event.Event.CooldownChanged;
import io.github.digitalsmile.tavern.rules.event.Event.CounterChanged;
import io.github.digitalsmile.tavern.rules.event.Event.TimerChanged;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;

/// A card's numbers besides power: its Order's charges (banked off the board) and cooldown, its counter and its
/// Timer.
final class CounterOps extends ResolverPart {

    CounterOps(ResolverPart shared) {
        super(shared);
    }

    /// A Locked board card's cooldown can't be reduced (patch 10.8, Stockpile; ADR 0035).
    static void changeCooldown(GameState state, int target, int delta, List<Event> events) {
        if (!hasOrderData(state, target) || (delta < 0 && state.hasStatus(target, Status.LOCK))) {
            return;
        }
        int before = state.cooldown(target);
        int after = Math.max(0, before + delta);
        if (after != before) {
            state.setCooldown(target, after);
            events.add(new CooldownChanged(target, before, after));
        }
    }

    static void changeCounter(GameState state, int target, int delta, List<Event> events) {
        int before = state.counter(target);
        int after = Math.max(0, before + delta);
        if (after != before) {
            state.setCounter(target, after);
            events.add(new CounterChanged(target, before, after));
        }
    }

    /// The Order of a board card or a leader ability gets its charges back and its cooldown ends.
    void resetOrder(GameState state, int target, List<Event> events) {
        var order = script(state, target).flatMap(CardScript::order);
        if (!hasOrderData(state, target) || order.isEmpty()) {
            return;
        }
        int charges = state.charges(target);
        int full = order.get().spec().charges();
        if (charges != full) {
            state.setCharges(target, full);
            events.add(new ChargesChanged(target, charges, full));
        }
        changeCooldown(state, target, -state.cooldown(target), events);
    }

    /// Charges on a board card or leader ability; a hand or deck card with a charged Order banks them
    /// until it enters the board (ADR 0034).
    void gainCharges(GameState state, int target, int amount, List<Event> events) {
        var zone = state.zoneOf(target);
        if (amount > 0 && (zone == Zone.HAND || zone == Zone.DECK)) {
            var order = script(state, target).flatMap(CardScript::order);
            if (order.isPresent() && order.get().spec().charges() >= 0) {
                int banked = state.bankedCharges(target);
                state.setBankedCharges(target, banked + amount);
                events.add(new ChargesChanged(target, banked, banked + amount));
            }
            return;
        }
        int charges = state.charges(target);
        if (amount <= 0 || !hasOrderData(state, target) || charges < 0) {
            return;
        }
        state.setCharges(target, charges + amount);
        events.add(new ChargesChanged(target, charges, charges + amount));
    }

    static void setTimer(GameState state, int target, int value, List<Effect> produced, List<Event> events) {
        if (!onBoard(state, target)) {
            return;
        }
        int before = state.timer(target);
        int after = Math.max(0, value);
        if (after == before) {
            return;
        }
        state.setTimer(target, after);
        events.add(new TimerChanged(target, before, after));
        if (after == 0 && !state.hasStatus(target, Status.LOCK)) {
            produced.add(new Fire(target, Trigger.TIMER, state.sideOf(target), state.zoneOf(target)));
        }
    }
}
