package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.effect.Effect.Damage;
import io.github.digitalsmile.tavern.rules.effect.Effect.DamageRandom;
import io.github.digitalsmile.tavern.rules.effect.Effect.Fire;
import io.github.digitalsmile.tavern.rules.effect.Effect.Heal;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.ArmorChanged;
import io.github.digitalsmile.tavern.rules.event.Event.PowerChanged;
import io.github.digitalsmile.tavern.rules.event.Event.StatusChanged;
import io.github.digitalsmile.tavern.rules.event.Event.VitalityChanged;
import io.github.digitalsmile.tavern.rules.event.PowerChangeCause;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.List;

/// Power, armor and Vitality: damage (a Shield, armor, Bleeding instead, the destroy at 0 power), boosts, heals,
/// set and base power, armor gained and lost, Duels, and what keeps a unit's power from changing.
final class CombatOps extends ResolverPart {

    /// Safety net for a Duel between units that can't hurt each other.
    static final int MAX_DUEL_HITS = 1_000;

    private final ReactionDispatcher dispatcher;
    private final BoardLifecycle lifecycle;

    CombatOps(ReactionDispatcher dispatcher, BoardLifecycle lifecycle) {
        super(dispatcher);
        this.dispatcher = dispatcher;
        this.lifecycle = lifecycle;
    }

    /// Damage from `source`: a Shield blocks it whole, armor absorbs first (unless `ignoreArmor`),
    /// then power. Taking the last armor of a unit that survives fires its Exposed; reaching 0
    /// power destroys it, credited to `source` (`-1` = nobody) for Deathblow.
    void damage(GameState state, int source, int target, int amount, boolean ignoreArmor,
                List<Effect> produced, List<Event> events) {
        if (amount <= 0 || !onBoard(state, target)) {
            return;
        }
        if (state.hasStatus(target, Status.SHIELD)) {
            state.removeStatus(target, Status.SHIELD);
            events.add(new StatusChanged(target, Status.SHIELD, false));
            return;
        }
        int remaining = amount;
        int armor = state.armor(target);
        int side = state.sideOf(target);
        int dealt = 0;
        boolean exposed = false;
        if (!ignoreArmor && armor > 0) {
            int absorbed = Math.min(armor, remaining);
            state.setArmor(target, armor - absorbed);
            state.addDamageThisTurn(side, absorbed);
            events.add(new ArmorChanged(target, armor, armor - absorbed, PowerChangeCause.DAMAGE));
            remaining -= absorbed;
            dealt += absorbed;
            exposed = armor == absorbed;
        }
        if (remaining > 0 && bleedsInstead(state, target, source)) {
            changeVitality(state, target, -remaining, events);
            remaining = 0;
        }
        if (remaining > 0 && !fixed(state, target, source)) {
            int power = state.power(target);
            int after = Math.max(0, power - remaining);
            state.setPower(target, after);
            state.addDamageThisTurn(side, power - after);
            dealt += power - after;
            events.add(new PowerChanged(target, power, after, PowerChangeCause.DAMAGE, source));
            if (after == 0) {
                int excess = remaining - power;
                lifecycle.destroy(state, target, source, excess, produced, events);
                if (excess > 0) {
                    dispatcher.listen(state, Reaction.EXCESS_DAMAGE, side, target, excess, produced);
                }
                damagedByCard(state, source, target, side, dealt, produced);
                return;
            }
        }
        damagedByCard(state, source, target, side, dealt, produced);
        if (followArmor(state, target, produced, events)) {
            return;
        }
        if (exposed && !state.hasStatus(target, Status.LOCK)
                && has(state, target, Trigger.EXPOSED)) {
            produced.add(new Fire(target, Trigger.EXPOSED, state.sideOf(target), state.zoneOf(target)));
        }
    }

    /// Queues the `DAMAGED_BY_CARD` reactions to `dealt` damage a card's ability did to `target` (on `side`); none
    /// for damage from nobody or none dealt.
    private void damagedByCard(GameState state, int source, int target, int side, int dealt, List<Effect> produced) {
        if (dealt > 0 && source >= 0 && source < state.instanceCount()) {
            dispatcher.listen(state, Reaction.DAMAGED_BY_CARD, side, target, Damage.packed(source, dealt), produced);
        }
    }

    /// Boosts a card on the board, in a hand or in a deck; `source` (`-1` = none) is the instance whose
    /// ability gave the boost ("a boost from other abilities"). Board boosts count for the turn.
    void boost(GameState state, int source, int target, int amount, List<Effect> produced, List<Event> events) {
        if (amount <= 0 || !inPlayOrHand(state, target) || fixed(state, target, source)
                || boostBlocked(state, target)) {
            return;
        }
        int power = state.power(target);
        state.setPower(target, power + amount);
        if (onBoard(state, target)) {
            state.addBoostThisTurn(state.sideOf(target), amount);
        }
        events.add(new PowerChanged(target, power, power + amount, PowerChangeCause.BOOST, source));
        followArmor(state, target, produced, events);
    }

    /// Whether `target`'s power can't be changed by `source`'s ability: "cannot be changed by other
    /// abilities" (ADR 0034). Abilities of nobody (`-1`: Bleeding, row effects) are other abilities.
    private boolean fixed(GameState state, int target, int source) {
        if (source == target) {
            return false;
        }
        var script = scriptOrNull(state, target);
        return script != null && script.fixedPower();
    }

    /// Whether a board card that is not Locked keeps the board unit `target` from being boosted ("Units on
    /// this row and the opposite row can't be boosted", Dire Bear).
    private boolean boostBlocked(GameState state, int target) {
        if (!scripts.blocksBoosts() || !onBoard(state, target)) {
            return false;
        }
        for (int side = 0; side < GameState.PLAYERS; side++) {
            for (var row : Row.values()) {
                var zone = row.zone();
                for (int index = 0, size = state.zoneSize(side, zone); index < size; index++) {
                    int id = state.cardAt(side, zone, index);
                    var script = scriptOrNull(state, id);
                    if (script != null && script.boostBlock().isPresent() && !state.hasStatus(id, Status.LOCK)
                            && script.boostBlock().get().blocks(state, id, target)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /// Whether damage from `source` to `target`'s power becomes Bleeding instead (Sigvald, ADR 0112): the
    /// target's card says so, it is not Locked, and the damage comes from another card's ability, not from
    /// nobody (`-1`: Bleeding, row effects).
    private boolean bleedsInstead(GameState state, int target, int source) {
        if (source < 0 || source == target || state.hasStatus(target, Status.LOCK)) {
            return false;
        }
        var script = scriptOrNull(state, target);
        return script != null && script.bleedsInstead();
    }

    /// "This unit's power is always equal to its Armor": a board unit with that script takes its armor
    /// as power (`SET`), and is destroyed at 0. Returns whether it was destroyed.
    private boolean followArmor(GameState state, int id, List<Effect> produced, List<Event> events) {
        if (!onBoard(state, id)) {
            return false;
        }
        var script = scriptOrNull(state, id);
        if (script == null || !script.powerIsArmor() || state.power(id) == state.armor(id)) {
            return false;
        }
        int power = state.power(id);
        state.setPower(id, state.armor(id));
        events.add(new PowerChanged(id, power, state.armor(id), PowerChangeCause.SET));
        if (state.armor(id) == 0) {
            lifecycle.destroy(state, id, produced, events);
            return true;
        }
        return false;
    }

    /// Armor on a board unit, or on a card in a hand or deck ("Boost a unit in your hand by 3 and
    /// give it 2 Armor"), which keeps it when played.
    void gainArmor(GameState state, int target, int amount, List<Effect> produced, List<Event> events) {
        if (amount <= 0 || !inPlayOrHand(state, target)) {
            return;
        }
        int armor = state.armor(target);
        state.setArmor(target, armor + amount);
        events.add(new ArmorChanged(target, armor, armor + amount, PowerChangeCause.BOOST));
        followArmor(state, target, produced, events);
    }

    void setPower(GameState state, int source, int target, int value, List<Effect> produced,
                  List<Event> events) {
        if (!inPlayOrHand(state, target) || fixed(state, target, source)) {
            return;
        }
        int power = state.power(target);
        int after = Math.max(0, value);
        if (after != power) {
            state.setPower(target, after);
            events.add(new PowerChanged(target, power, after, PowerChangeCause.SET));
        }
        if (after == 0 && onBoard(state, target)) {
            lifecycle.destroy(state, target, produced, events);
            return;
        }
        followArmor(state, target, produced, events);
    }

    /// "Increase own base power by `amount`": the base and the current power move together, wherever
    /// the card is but banished (the base never below 0); a board unit at 0 power is destroyed.
    void changeBasePower(GameState state, int source, int target, int amount, List<Effect> produced,
                         List<Event> events) {
        var zone = state.zoneOf(target);
        if (zone == Zone.BANISHED || zone == Zone.COMMAND || amount == 0 || fixed(state, target, source)) {
            return;
        }
        int base = state.basePower(target);
        int newBase = Math.max(0, base + amount);
        if (newBase == base) {
            return;
        }
        state.setBasePower(target, newBase);
        int power = state.power(target);
        int after = Math.max(0, power + newBase - base);
        if (after != power) {
            state.setPower(target, after);
            events.add(new PowerChanged(target, power, after, PowerChangeCause.SET, source));
        }
        if (after == 0 && onBoard(state, target)) {
            lifecycle.destroy(state, target, produced, events);
            return;
        }
        followArmor(state, target, produced, events);
    }

    void heal(GameState state, int source, int target, int amount, List<Effect> produced, List<Event> events) {
        int base = state.basePower(target);
        int power = state.power(target);
        if (onBoard(state, target) && power < base && amount != 0 && !fixed(state, target, source)) {
            int after = amount == Heal.FULL ? base : Math.min(base, power + amount);
            events.add(new PowerChanged(target, power, after, PowerChangeCause.HEAL));
            state.setPower(target, after);
            int healer = source >= 0 && source < state.instanceCount() ? state.sideOf(source) : state.sideOf(target);
            followArmor(state, target, produced, events);
            dispatcher.listen(state, Reaction.HEALED, healer, target, after - power, produced);
        }
    }

    void loseArmor(GameState state, int target, int amount, List<Effect> produced, List<Event> events) {
        int armor = state.armor(target);
        if (amount <= 0 || armor == 0 || !inPlayOrHand(state, target)) {
            return;
        }
        int after = Math.max(0, armor - amount);
        state.setArmor(target, after);
        events.add(new ArmorChanged(target, armor, after, PowerChangeCause.SET));
        followArmor(state, target, produced, events);
    }

    static void changeVitality(GameState state, int target, int turns, List<Event> events) {
        if (turns == 0 || !onBoard(state, target) || veiled(state, target)) {
            return;
        }
        int before = state.vitality(target);
        state.setVitality(target, before + turns);
        events.add(new VitalityChanged(target, before, before + turns));
    }

    void damageRandom(GameState state, int source, int side, int rows, int amount, boolean ignoreArmor,
                      List<Effect> produced, List<Event> events) {
        var units = new ArrayList<Integer>();
        for (var row : Row.values()) {
            if ((rows & DamageRandom.rowMask(row)) != 0) {
                units.addAll(Board.row(state, side, row));
            }
        }
        if (!units.isEmpty()) {
            damage(state, source, units.get(state.rng().nextInt(units.size())), amount, ignoreArmor, produced, events);
        }
    }

    /// Hits alternate until a duellist leaves the board; the attacker's kills count as `source`'s.
    void duel(GameState state, int source, int attacker, int defender, List<Effect> produced,
              List<Event> events) {
        if (attacker == defender) {
            return;
        }
        int hitter = attacker;
        int target = defender;
        for (int hits = 0; hits < MAX_DUEL_HITS && onBoard(state, hitter) && onBoard(state, target); hits++) {
            damage(state, hitter == attacker ? source : defender, target, state.power(hitter), false, produced, events);
            int next = target;
            target = hitter;
            hitter = next;
        }
    }
}
