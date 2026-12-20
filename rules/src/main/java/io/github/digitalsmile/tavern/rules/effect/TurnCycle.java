package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.effect.Effect.Fire;
import io.github.digitalsmile.tavern.rules.effect.Effect.RowEffectTick;
import io.github.digitalsmile.tavern.rules.effect.Effect.TurnEnd;
import io.github.digitalsmile.tavern.rules.effect.Effect.TurnEndTimers;
import io.github.digitalsmile.tavern.rules.effect.Effect.TurnEndUnits;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.PatienceTriggered;
import io.github.digitalsmile.tavern.rules.event.Event.StatusChanged;
import io.github.digitalsmile.tavern.rules.event.Event.TurnEnding;
import io.github.digitalsmile.tavern.rules.event.Event.VitalityChanged;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.ruleset.RuleVariant;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;

/// The abilities the match's clock triggers: the start and end of a game, a round and a turn, the start
/// placements, Timers, and one unit's turn end (Vitality and Bleeding, Rupture, Patience, Flanking).
final class TurnCycle extends ResolverPart {

    private final ReactionDispatcher dispatcher;
    private final CombatOps combat;

    TurnCycle(ReactionDispatcher dispatcher, CombatOps combat) {
        super(dispatcher);
        this.dispatcher = dispatcher;
        this.combat = combat;
    }

    /// Queues the end of `player`'s turn: first every Timer of their board ([TurnEndTimers], patch
    /// 10.5), then, once the Timers have resolved, the `TURN_ENDED` reactions and the turn-end effects
    /// of the units on their board then, in board order, and of their leader ability ([TurnEndUnits]).
    void queueTurnEnd(GameState state, int player, List<Effect> out) {
        out.add(new TurnEndTimers(-1, player));
        out.add(new TurnEndUnits(-1, player));
    }

    /// Counts down the Timers of `player`'s board units that are not Locked, in board order; those
    /// reaching 0 trigger.
    void turnEndTimers(GameState state, int player, List<Effect> produced) {
        for (var row : Row.values()) {
            for (int id : state.cards(player, row.zone())) {
                if (state.timer(id) > 0 && !state.hasStatus(id, Status.LOCK)) {
                    state.setTimer(id, state.timer(id) - 1);
                    if (state.timer(id) == 0) {
                        produced.add(new Fire(id, Trigger.TIMER, player, row.zone()));
                    }
                }
            }
        }
    }

    /// The `TURN_ENDED` reactions, the units' turn ends, then the leader ability's (a blessing, ADR 0020).
    void turnEndUnits(GameState state, int player, List<Effect> produced) {
        dispatcher.reactions(state, List.of(new TurnEnding(player)), produced);
        for (var row : Row.values()) {
            for (int id : state.cards(player, row.zone())) {
                produced.add(new TurnEnd(id));
            }
        }
        int leader = state.leaderInstance(player);
        if (has(state, leader, Trigger.TURN_END)) {
            produced.add(new Fire(leader, Trigger.TURN_END, player, Zone.COMMAND));
        }
        fireInfusions(leader, state.infusions(leader), Trigger.TURN_END, player, Zone.COMMAND, produced);
    }

    /// Queues the Order abilities of `id`'s infusions: "after using your leader ability, …" runs
    /// once the Order itself resolved (ADR 0020).
    void queueInfusedOrder(GameState state, int id, int side, Zone zone, List<Effect> out) {
        fireInfusions(id, state.infusions(id), Trigger.ORDER, side, zone, out);
    }

    /// Queues the start of `player`'s turn: the row effects on their melee and ranged rows, then the
    /// "at the start of your turn" abilities of their board cards (board order, not Locked).
    void queueTurnStart(GameState state, int player, List<Effect> out) {
        for (var row : Row.values()) {
            if (state.rowEffect(player, row).isPresent()) {
                out.add(new RowEffectTick(-1, player, row));
            }
        }
        for (var row : Row.values()) {
            var zone = row.zone();
            for (int index = 0, size = state.zoneSize(player, zone); index < size; index++) {
                int id = state.cardAt(player, zone, index);
                if (has(state, id, Trigger.TURN_START) && !state.hasStatus(id, Status.LOCK)) {
                    out.add(new Fire(id, Trigger.TURN_START, player, zone));
                }
            }
        }
    }

    /// Queues the "at the start of the round" abilities of every card that has one, wherever it is:
    /// `starter`'s cards first, each side in instance order. Banished cards and leaders don't count.
    void queueRoundStart(GameState state, int starter, List<Effect> out) {
        for (int side : new int[]{starter, GameState.opponent(starter)}) {
            for (int id = 0; id < state.instanceCount(); id++) {
                var zone = state.zoneOf(id);
                if (state.sideOf(id) == side && zone != Zone.BANISHED && zone != Zone.COMMAND
                        && has(state, id, Trigger.ROUND_START)) {
                    out.add(new Fire(id, Trigger.ROUND_START, side, zone));
                }
            }
        }
    }

    /// Queues the "at the end of the round" abilities of the board cards that are not Locked (Locked
    /// ones too with rule variant `LOCKED_ROUND_END`, ADR 0036), before the board is cleared:
    /// `starter`'s side first, each in board order.
    void queueRoundEnd(GameState state, int starter, List<Effect> out) {
        boolean locked = state.rules().has(RuleVariant.LOCKED_ROUND_END);
        for (int side : new int[]{starter, GameState.opponent(starter)}) {
            for (int id : Board.cards(state, side)) {
                if ((locked || !state.hasStatus(id, Status.LOCK)) && has(state, id, Trigger.ROUND_END)) {
                    out.add(new Fire(id, Trigger.ROUND_END, side, state.zoneOf(id)));
                }
            }
        }
    }

    /// Queues the start placements of the starting decks' cards, player 0 first, in instance order.
    void queueStartPlacement(GameState state, List<Effect> out) {
        for (int id = 0; id < state.instanceCount(); id++) {
            if (state.fromStartingDeck(id) && has(state, id, Trigger.START_PLACEMENT)) {
                out.add(new Fire(id, Trigger.START_PLACEMENT, state.owner(id), state.zoneOf(id)));
            }
        }
    }

    /// Queues the "at the start of the game" abilities of the starting decks' cards, player 0 first,
    /// then those of the leader abilities ("All Dwarves in your starting deck get 1 Armor"), from the
    /// command zone.
    void queueGameStart(GameState state, List<Effect> out) {
        for (int id = 0; id < state.instanceCount(); id++) {
            if (state.fromStartingDeck(id) && has(state, id, Trigger.GAME_START)) {
                out.add(new Fire(id, Trigger.GAME_START, state.owner(id), state.zoneOf(id)));
            }
        }
        for (int player = 0; player < GameState.PLAYERS; player++) {
            int leader = state.leaderInstance(player);
            if (has(state, leader, Trigger.GAME_START)) {
                out.add(new Fire(leader, Trigger.GAME_START, player, Zone.COMMAND));
            }
        }
    }

    /// Vitality/Bleeding tick, Rupture, Patience, turn-end ability of one unit (see [TurnEnd]). Rupture, like
    /// Bleeding a status and no ability, acts on a Locked unit too: damage from nobody equal to its base power,
    /// then the status goes (if the unit survives). Patience grows
    /// if the unit's Order was not used this turn (the tooltip, ADR 0035), by 1 or by the growth an
    /// ability set for the side this turn (Leticia Charbonneau).
    void turnEnd(GameState state, int id, List<Effect> produced, List<Event> events) {
        if (!onBoard(state, id)) {
            return;
        }
        int vitality = state.vitality(id);
        if (vitality != 0) {
            int next = vitality > 0 ? vitality - 1 : vitality + 1;
            state.setVitality(id, next);
            events.add(new VitalityChanged(id, vitality, next));
            if (vitality > 0) {
                combat.boost(state, -1, id, 1, produced, events);
            } else {
                combat.damage(state, -1, id, 1, true, produced, events);
                if (!onBoard(state, id)) {
                    return;
                }
            }
        }
        if (state.hasStatus(id, Status.RUPTURE)) {
            combat.damage(state, -1, id, state.basePower(id), false, produced, events);
            if (!onBoard(state, id)) {
                return;
            }
            state.removeStatus(id, Status.RUPTURE);
            events.add(new StatusChanged(id, Status.RUPTURE, false));
        }
        if (state.hasStatus(id, Status.LOCK)) {
            return;
        }
        int side = state.sideOf(id);
        var zone = state.zoneOf(id);
        var script = scriptOrNull(state, id);
        if (script != null && script.patience().isPresent() && !state.orderUsedThisTurn(id)
                && script.patience().get().test(state, id)) {
            int value = state.counter(id);
            int next = value + Math.max(1, state.patienceGrowth(side));
            state.setCounter(id, next);
            events.add(new PatienceTriggered(id, value, next));
        }
        int runs = 1;
        if (script != null && script.flanking() && neighbours(state, id) == 1) {
            if (zone == Zone.MELEE) {
                runs = 2;
            } else {
                combat.gainArmor(state, id, 1, produced, events);
            }
        }
        if (has(state, id, Trigger.TURN_END)) {
            for (int i = 0; i < runs; i++) {
                produced.add(new Fire(id, Trigger.TURN_END, side, zone));
            }
        }
        fireInfusions(id, state.infusions(id), Trigger.TURN_END, side, zone, produced);
    }

    /// Cards (units, artifacts, a stratagem) directly next to a board card: 0, 1 or 2.
    private static int neighbours(GameState state, int id) {
        int index = state.indexOf(id);
        int size = state.zoneSize(state.sideOf(id), state.zoneOf(id));
        return (index > 0 ? 1 : 0) + (index + 1 < size ? 1 : 0);
    }

    void triggerTurnEnd(GameState state, int target, List<Effect> produced, List<Event> events) {
        if (onBoard(state, target) && !state.hasStatus(target, Status.LOCK)
                && has(state, target, Trigger.TURN_END)) {
            produced.add(new Fire(target, Trigger.TURN_END, state.sideOf(target), state.zoneOf(target)));
        }
    }
}
