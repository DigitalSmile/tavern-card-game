package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.CategoryAdded;
import io.github.digitalsmile.tavern.rules.event.Event.InfusionRemoved;
import io.github.digitalsmile.tavern.rules.event.Event.Infused;
import io.github.digitalsmile.tavern.rules.event.Event.MarkedDoomed;
import io.github.digitalsmile.tavern.rules.event.Event.PendingStatusChanged;
import io.github.digitalsmile.tavern.rules.event.Event.StatusChanged;
import io.github.digitalsmile.tavern.rules.event.Event.VitalityChanged;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;

/// Statuses on the board and the ones a hand or deck card holds until it enters it, Doomed off the board, Purify,
/// and the infusions and categories a card gains.
final class StatusOps extends ResolverPart {

    private final BoardLifecycle lifecycle;

    StatusOps(BoardLifecycle lifecycle) {
        super(lifecycle);
        this.lifecycle = lifecycle;
    }

    /// Gives a status unless the unit is Veiled. A second Poison destroys the unit (credited to
    /// nobody, docs/rules.md).
    void giveStatus(GameState state, int source, int target, Status status, List<Effect> produced,
                    List<Event> events) {
        if (status == Status.DOOMED && !onBoard(state, target)) {
            var zone = state.zoneOf(target);
            if (zone != Zone.BANISHED && zone != Zone.COMMAND && !state.doomedOffBoard(target)) {
                state.setDoomedOffBoard(target, true);
                events.add(new MarkedDoomed(target));
            }
            return;
        }
        var zone = state.zoneOf(target);
        if (zone == Zone.HAND || zone == Zone.DECK) {
            if (!status.in(state.pendingStatuses(target))) {
                state.setPendingStatuses(target, state.pendingStatuses(target) | status.bit());
                events.add(new PendingStatusChanged(target, status, true));
                recordSpying(state, source, target, status);
            }
            return;
        }
        if (!onBoard(state, target) || (veiled(state, target) && status != Status.VEIL)) {
            return;
        }
        if (!state.hasStatus(target, status)) {
            state.addStatus(target, status);
            events.add(new StatusChanged(target, status, true));
            recordSpying(state, source, target, status);
        } else if (status == Status.POISON) {
            lifecycle.destroy(state, target, produced, events);
        }
    }

    static void removeStatus(GameState state, int target, Status status, List<Event> events) {
        var zone = state.zoneOf(target);
        if ((zone == Zone.HAND || zone == Zone.DECK) && status.in(state.pendingStatuses(target))) {
            state.setPendingStatuses(target, state.pendingStatuses(target) & ~status.bit());
            events.add(new PendingStatusChanged(target, status, false));
            return;
        }
        if (onBoard(state, target) && state.hasStatus(target, status)) {
            state.removeStatus(target, status);
            events.add(new StatusChanged(target, status, false));
        }
    }

    static void purify(GameState state, int target, List<Event> events) {
        if (!onBoard(state, target)) {
            return;
        }
        for (var status : Status.values()) {
            if (state.hasStatus(target, status)) {
                state.removeStatus(target, status);
                events.add(new StatusChanged(target, status, false));
            }
        }
        if (state.vitality(target) != 0) {
            events.add(new VitalityChanged(target, state.vitality(target), 0));
            state.setVitality(target, 0);
        }
        if (state.infused(target)) {
            state.clearInfusion(target);
            events.add(new InfusionRemoved(target));
        }
    }

    /// A card on the board, in a hand or a deck gains an infused ability; not a Veiled board unit.
    static void infuse(GameState state, int target, int infusion, List<Event> events) {
        if (!infusable(state, target) || (state.infusions(target) & (1 << infusion)) != 0) {
            return;
        }
        state.setInfusions(target, state.infusions(target) | 1 << infusion);
        events.add(new Infused(target, infusion));
    }

    static void addCategory(GameState state, int target, String category, List<Event> events) {
        if (!infusable(state, target) || state.hasCategory(target, category)) {
            return;
        }
        state.addCategory(target, category);
        events.add(new CategoryAdded(target, category));
    }

    private static boolean infusable(GameState state, int target) {
        var zone = state.zoneOf(target);
        return (zone.isRow() && !veiled(state, target)) || zone == Zone.HAND || zone == Zone.DECK
                || isLeader(state, target);
    }
}
