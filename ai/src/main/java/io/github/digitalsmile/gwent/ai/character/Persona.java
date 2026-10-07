package io.github.digitalsmile.gwent.ai.character;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.ai.agent.LookaheadAgent;
import io.github.digitalsmile.gwent.ai.policy.ActionFilter;
import io.github.digitalsmile.gwent.rules.engine.Engine;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/// How a Character plays on tier 1 (game-flow 2.1, ADR 0099): the lookahead of [LookaheadAgent]
/// with the Character's Values as its weights and pass rules, the terms its Flaws mask set to zero,
/// and its Signature rules (and any Flaw that leaves actions out) as filters.
///
/// @param values  the Character's Values
/// @param masked  evaluation terms its Flaws set to zero
/// @param filters its Signature rules and filtering Flaws, applied in this order
public record Persona(Values values, Set<Mask> masked, List<ActionFilter> filters) {

    /// Tier 1 itself.
    public static final Persona NEUTRAL = new Persona(Values.NEUTRAL, Set.of(), List.of());

    public Persona {
        Objects.requireNonNull(values, "values");
        masked = masked.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(masked));
        filters = List.copyOf(filters);
    }

    /// The lookahead's settings for this Character, from `base`.
    public LookaheadAgent.Settings settings(LookaheadAgent.Settings base) {
        var filter = filters.isEmpty() ? base.filter() : base.filter().then(ActionFilter.all(filters));
        return new LookaheadAgent.Settings(values.weights(base.weights(), masked), values.pass(base.pass()),
                base.mulligan(), base.budget(), base.turnPlan(), filter);
    }

    /// A Character Seat's agent for a match run by `engine`; `seed` reproduces its play.
    public Agent agent(Engine engine, long seed) {
        return new LookaheadAgent(engine, seed, settings(LookaheadAgent.Settings.DEFAULT));
    }
}
