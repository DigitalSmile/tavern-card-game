package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.effect.Effect.FireInfusion;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.ArmorChanged;
import io.github.digitalsmile.tavern.rules.event.Event.PowerChanged;
import io.github.digitalsmile.tavern.rules.event.PowerChangeCause;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.ScriptTable;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.Optional;

/// What the parts of [EffectResolver] share: the card scripts by card id, the catalog for created cards and
/// the infusions' scripts, with the lookups and the checks of a card's place that every part makes.
///
/// The parts hold no state of their own beyond these tables (and [ReactionDispatcher]'s, worked out from
/// them): everything an effect changes lives in the [GameState].
abstract sealed class ResolverPart
        permits AbilityRunner, BoardLifecycle, ChoiceOps, CombatOps, CounterOps, ReactionDispatcher, RowEffects,
        StatusOps, TurnCycle, ZoneOps {

    final ScriptTable scripts;
    final CardCatalog catalog;
    /// The infusions' scripts by infusion id; `null` where none is registered.
    final CardScript[] infusions;

    ResolverPart(ScriptTable scripts, CardCatalog catalog, CardScript[] infusions) {
        this.scripts = scripts;
        this.catalog = catalog;
        this.infusions = infusions;
    }

    /// A part over `shared`'s tables.
    ResolverPart(ResolverPart shared) {
        this(shared.scripts, shared.catalog, shared.infusions);
    }

    /// The script of an instance's card, if it has one.
    final Optional<CardScript> script(GameState state, int id) {
        return scripts.find(state.def(id).id());
    }

    /// The script of an instance's card, or `null`; for loops over the board that run after every
    /// effect and must not allocate.
    final CardScript scriptOrNull(GameState state, int id) {
        return scripts.get(state.def(id).id());
    }

    /// Whether the instance's card has an ability for `trigger` (false without a script).
    final boolean has(GameState state, int id, Trigger trigger) {
        return scripts.has(state.def(id).id(), trigger);
    }

    /// Queues the `trigger` abilities of `id`'s infusions in `mask`.
    final void fireInfusions(int id, int mask, Trigger trigger, int side, Zone zone, List<Effect> out) {
        for (int infusion = 0; mask != 0; infusion++, mask >>>= 1) {
            if ((mask & 1) != 0 && infusions[infusion] != null && infusions[infusion].has(trigger)) {
                out.add(new FireInfusion(id, infusion, trigger, side, zone));
            }
        }
    }

    /// The catalog's definition of `cardId`, else the one of a card already in the match (a copy of
    /// a deck card that the catalog doesn't know, e.g. in tests).
    final CardDef definition(GameState state, int cardId) {
        var known = catalog.find(cardId);
        if (known.isPresent()) {
            return known.get();
        }
        for (int id = 0; id < state.instanceCount(); id++) {
            if (state.def(id).id() == cardId) {
                return state.def(id);
            }
        }
        return catalog.require(cardId);
    }

    /// Power and armor back to the definition's values.
    static void resetStats(GameState state, int id, List<Event> events) {
        var def = state.def(id);
        int base = state.basePower(id);
        if (state.power(id) != base) {
            events.add(new PowerChanged(id, state.power(id), base, PowerChangeCause.RESET));
            state.setPower(id, base);
        }
        if (state.armor(id) != def.armor()) {
            events.add(new ArmorChanged(id, state.armor(id), def.armor(), PowerChangeCause.RESET));
            state.setArmor(id, def.armor());
        }
    }

    /// "You gave Spying to": the source's controller records the unit (ADR 0034).
    static void recordSpying(GameState state, int source, int target, Status status) {
        int controller = controller(state, source);
        if (status == Status.SPYING && controller >= 0) {
            state.recordSpying(controller, target);
        }
    }

    /// Who controls an ability of `source`: the side of a board card, else its owner; -1 for nobody.
    static int controller(GameState state, int source) {
        if (source < 0 || source >= state.instanceCount()) {
            return -1;
        }
        return onBoard(state, source) ? state.sideOf(source) : state.owner(source);
    }

    static boolean veiled(GameState state, int id) {
        return state.hasStatus(id, Status.VEIL);
    }

    static boolean onBoard(GameState state, int id) {
        return state.zoneOf(id).isRow();
    }

    /// A player's leader ability (in the command zone).
    static boolean isLeader(GameState state, int id) {
        int owner = state.owner(id);
        return state.zoneOf(id) == Zone.COMMAND && state.leaderInstance(owner) == id;
    }

    /// Board cards and leader abilities keep Order charges and cooldowns.
    static boolean hasOrderData(GameState state, int id) {
        return onBoard(state, id) || isLeader(state, id);
    }

    /// Board, hand or deck: where power is still meaningful.
    static boolean inPlayOrHand(GameState state, int id) {
        var zone = state.zoneOf(id);
        return zone != Zone.GRAVEYARD && zone != Zone.BANISHED;
    }
}
