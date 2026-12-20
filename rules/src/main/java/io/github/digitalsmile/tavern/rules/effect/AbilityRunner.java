package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.AbilityTriggered;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScript.Grace;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.Kill;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;

/// Hands control to a script: the effects that run a card's ability (`Fire`, `Continue`, `Deathblow`,
/// `GraceReached`), an infusion's (`FireInfusion`) or a reaction ([ReactionDispatcher] queued: `React`,
/// `ReactInZone`, `ReactInfusion`), each in an [EffectContext] whose queued effects go to `produced`.
final class AbilityRunner extends ResolverPart {

    AbilityRunner(ResolverPart shared) {
        super(shared);
    }

    void fire(GameState state, int source, Trigger trigger, int side, Zone zone, int memo,
              List<Effect> produced, List<Event> events) {
        var ability = script(state, source).flatMap(s -> s.ability(trigger));
        if (ability.isEmpty()) {
            return;
        }
        events.add(new AbilityTriggered(source, trigger));
        ability.get().run(new EffectContext(scripts, state, source, side, zone, produced, memo));
    }

    void continueStep(GameState state, int source, int step, int side, Zone zone, int memo,
                      List<Effect> produced, List<Event> events) {
        // a card transformed since the step was queued has another script: the step fizzles (ADR 0034)
        var ability = script(state, source).map(s -> s.steps().get(step));
        if (ability.isEmpty() || ability.get() == null) {
            return;
        }
        ability.get().run(new EffectContext(scripts, state, source, side, zone, produced, memo));
    }

    /// Runs an infused ability, unless it fires for a Locked board card (a Deathwish runs off the board).
    void fireInfusion(GameState state, int source, int infusion, Trigger trigger, int side, Zone zone,
                      List<Effect> produced, List<Event> events) {
        var script = infusions[infusion];
        if (script == null || (onBoard(state, source) && state.hasStatus(source, Status.LOCK))) {
            return;
        }
        var ability = script.ability(trigger);
        if (ability.isEmpty()) {
            return;
        }
        events.add(new AbilityTriggered(source, trigger));
        ability.get().run(new EffectContext(scripts, state, source, side, zone, produced, PendingChoice.NO_MEMO));
    }

    /// Runs the killer's Deathblow, unless it is a Locked board card.
    void deathblow(GameState state, int killer, Kill kill, List<Effect> produced, List<Event> events) {
        var ability = script(state, killer).flatMap(CardScript::deathblow);
        if (ability.isEmpty() || (onBoard(state, killer) && state.hasStatus(killer, Status.LOCK))) {
            return;
        }
        int side = onBoard(state, killer) ? state.sideOf(killer) : state.owner(killer);
        events.add(new AbilityTriggered(killer, Trigger.DEATHBLOW));
        ability.get().run(new EffectContext(scripts, state, killer, side, state.zoneOf(killer), produced, PendingChoice.NO_MEMO), kill);
    }

    void grace(GameState state, int id, int index, List<Effect> produced, List<Event> events) {
        if (!onBoard(state, id) || state.hasStatus(id, Status.LOCK)) {
            return;
        }
        List<Grace> graces = script(state, id).map(CardScript::graces).orElse(List.of());
        if (index >= graces.size()) {
            return;
        }
        events.add(new AbilityTriggered(id, Trigger.GRACE));
        graces.get(index).ability().run(new EffectContext(scripts, state, id, state.sideOf(id), state.zoneOf(id), produced, PendingChoice.NO_MEMO));
    }

    void react(GameState state, int listener, Reaction reaction, int player, int subject, int amount,
               List<Effect> produced, List<Event> events) {
        if (!onBoard(state, listener) || state.hasStatus(listener, Status.LOCK)) {
            return;
        }
        var ability = script(state, listener).map(s -> s.reactions().get(reaction));
        if (ability.isEmpty() || ability.get() == null) {
            return;
        }
        ability.get().react(new EffectContext(scripts, state, listener, state.sideOf(listener), state.zoneOf(listener), produced, PendingChoice.NO_MEMO),
                player, subject, amount);
    }

    void reactInZone(GameState state, int listener, Zone zone, Reaction reaction, int player, int subject,
                     int amount, List<Effect> produced) {
        if (state.zoneOf(listener) != zone) {
            return;
        }
        script(state, listener).flatMap(s -> s.reaction(zone, reaction)).ifPresent(ability -> ability.react(
                new EffectContext(scripts, state, listener, state.sideOf(listener), zone, produced, PendingChoice.NO_MEMO), player, subject, amount));
    }

    void reactInfusion(GameState state, int source, int infusion, Zone zone, Reaction reaction, int player,
                       int subject, int amount, List<Effect> produced) {
        var script = infusions[infusion];
        if (script == null || state.zoneOf(source) != zone || (state.infusions(source) & (1 << infusion)) == 0
                || (zone.isRow() && state.hasStatus(source, Status.LOCK))) {
            return;
        }
        var ability = script.reaction(zone, reaction);
        if (ability.isEmpty()) {
            return;
        }
        ability.get().react(new EffectContext(scripts, state, source, state.sideOf(source), zone, produced, PendingChoice.NO_MEMO), player, subject, amount);
    }
}
