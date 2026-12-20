package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.effect.Effect.ChangeVitality;
import io.github.digitalsmile.tavern.rules.effect.Effect.DamageRandom;
import io.github.digitalsmile.tavern.rules.effect.Effect.RowEffectHit;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectChanged;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectEnded;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectTriggered;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// The effects on a side's rows (Frost, Fog, Rain and the others): spawned, ticking at the start of the side's
/// turn, their hits, their turns changed, and their end.
final class RowEffects extends ResolverPart {

    private final ReactionDispatcher dispatcher;
    private final CombatOps combat;

    RowEffects(ReactionDispatcher dispatcher, CombatOps combat) {
        super(dispatcher);
        this.dispatcher = dispatcher;
        this.combat = combat;
    }

    static void spawnRowEffect(GameState state, int side, Row row, RowEffect effect, int turns,
                               List<Event> events) {
        state.rowEffect(side, row).ifPresent(old -> events.add(new RowEffectEnded(side, row, old)));
        state.setRowEffect(side, row, Optional.of(effect), turns);
        events.add(new RowEffectSpawned(side, row, effect, turns));
    }

    /// The row effect acts (damage credited to nobody), then loses a turn; at 0 it ends. Dragon's
    /// Dream only acts when it runs out.
    void rowEffectTick(GameState state, int side, Row row, List<Effect> produced, List<Event> events) {
        var current = state.rowEffect(side, row);
        if (current.isEmpty()) {
            return;
        }
        var effect = current.get();
        int left = state.rowEffectTurns(side, row) - 1;
        events.add(new RowEffectTriggered(side, row, effect, left));
        var units = Board.row(state, side, row);
        int extra = rowEffectBonus(state, effect);
        switch (effect) {
            case FROST -> Board.highestOne(state, units)
                    .ifPresent(id -> produced.add(new RowEffectHit(-1, id, 2 + extra, effect)));
            case FOG -> Board.lowestOne(state, units)
                    .ifPresent(id -> produced.add(new RowEffectHit(-1, id, 2 + extra, effect)));
            case RAIN -> {
                var pool = new ArrayList<>(units);
                for (int i = 0; i < 2 && !pool.isEmpty(); i++) {
                    produced.add(new RowEffectHit(-1, pool.remove(state.rng().nextInt(pool.size())), 1 + extra, effect));
                }
            }
            case STORM -> units.forEach(id -> produced.add(new RowEffectHit(-1, id, 1 + extra, effect)));
            case CATACLYSM -> {
                for (int i = 0; i < 3; i++) {
                    produced.add(new DamageRandom(-1, side, DamageRandom.rowMask(row), 1 + extra));
                }
            }
            case DRAGONS_DREAM -> {
                if (left == 0) {
                    units.forEach(id -> produced.add(new RowEffectHit(-1, id, 3 + extra, effect)));
                }
            }
            case BLOOD_MOON -> {
                if (!units.isEmpty()) {
                    int id = units.get(state.rng().nextInt(units.size()));
                    produced.add(state.vitality(id) < 0 ? new RowEffectHit(-1, id, 2 + extra, effect)
                            : new ChangeVitality(-1, id, -2));
                }
            }
        }
        if (left <= 0) {
            state.setRowEffect(side, row, Optional.empty(), 0);
            events.add(new RowEffectEnded(side, row, effect));
        } else {
            state.setRowEffect(side, row, current, left);
        }
    }

    /// The extra damage per hit of `effect`'s tick: the bonuses of the board cards that are not Locked ("Increase
    /// the damage dealt by Frost by 1", Eredin Bréacc Glas), added up.
    private int rowEffectBonus(GameState state, RowEffect effect) {
        int extra = 0;
        for (int side = 0; side < GameState.PLAYERS; side++) {
            for (var row : Row.values()) {
                for (int id : state.cards(side, row.zone())) {
                    var script = scriptOrNull(state, id);
                    if (script != null && script.rowEffectBonus().isPresent() && !state.hasStatus(id, Status.LOCK)) {
                        extra += script.rowEffectBonus().get().extra(state, id, effect);
                    }
                }
            }
        }
        return extra;
    }

    /// A row effect's damage to one unit, from nobody; then `ROW_EFFECT_DAMAGED` with the armor and power it
    /// took (at most the damage).
    void rowEffectHit(GameState state, int target, int amount, RowEffect effect, List<Effect> produced,
                      List<Event> events) {
        if (!onBoard(state, target)) {
            return;
        }
        int side = state.sideOf(target);
        int before = state.power(target) + state.armor(target);
        combat.damage(state, -1, target, amount, false, produced, events);
        int after = onBoard(state, target) ? state.power(target) + state.armor(target) : 0;
        int dealt = Math.min(amount, before - after);
        if (dealt > 0) {
            dispatcher.listen(state, Reaction.ROW_EFFECT_DAMAGED, side, target, RowEffectHit.packed(effect, dealt), produced);
        }
    }

    static void changeRowEffectTurns(GameState state, int side, Row row, int delta, List<Event> events) {
        var effect = state.rowEffect(side, row);
        if (effect.isEmpty() || delta == 0) {
            return;
        }
        int before = state.rowEffectTurns(side, row);
        int after = Math.max(0, before + delta);
        events.add(new RowEffectChanged(side, row, effect.get(), before, after));
        if (after == 0) {
            state.setRowEffect(side, row, Optional.empty(), 0);
            events.add(new RowEffectEnded(side, row, effect.get()));
        } else {
            state.setRowEffect(side, row, effect, after);
        }
    }

    /// Ends every row effect (round end).
    static void clearRowEffects(GameState state, List<Event> events) {
        for (int side = 0; side < GameState.PLAYERS; side++) {
            for (var row : Row.values()) {
                var effect = state.rowEffect(side, row);
                if (effect.isPresent()) {
                    state.setRowEffect(side, row, Optional.empty(), 0);
                    events.add(new RowEffectEnded(side, row, effect.get()));
                }
            }
        }
    }
}
