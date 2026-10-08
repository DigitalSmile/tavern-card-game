package io.github.digitalsmile.gwent.ai.character;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.ai.agent.LookaheadAgent;
import io.github.digitalsmile.gwent.ai.agent.SearchAgent;
import io.github.digitalsmile.gwent.ai.belief.Belief;
import io.github.digitalsmile.gwent.ai.habit.Prior;
import io.github.digitalsmile.gwent.ai.policy.ActionFilter;
import io.github.digitalsmile.gwent.ai.tree.Budget;
import io.github.digitalsmile.gwent.rules.engine.Engine;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.LongSupplier;

/// How a Character plays (game-flow 2.1): its Values as the evaluation's weights and pass rules, the
/// terms its Flaws mask set to zero, its Signature rules (and any Flaw that leaves actions out) as
/// filters, its deck's Habits as the prior, its Budget, and what it believes of the opponent's cards.
///
/// With a Budget the Character runs the search ([SearchAgent], ADR 0103); without one it plays tier 1's
/// lookahead ([LookaheadAgent], "Budget 0", ADR 0099).
///
/// @param values  the Character's Values
/// @param masked  evaluation terms its Flaws set to zero
/// @param filters its Signature rules and filtering Flaws, applied in this order
/// @param prior   its deck's Habits
/// @param budget  how hard it thinks; empty for tier 1
/// @param belief  what its search believes the opponent's unknown cards are (ADR 0104)
public record Persona(Values values, Set<Mask> masked, List<ActionFilter> filters, Prior prior,
                      Optional<Budget> budget, Belief belief) {

    /// Tier 1 itself.
    public static final Persona NEUTRAL = new Persona(Values.NEUTRAL, Set.of(), List.of());

    public Persona {
        Objects.requireNonNull(values, "values");
        masked = masked.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(masked));
        filters = List.copyOf(filters);
        Objects.requireNonNull(prior, "prior");
        Objects.requireNonNull(budget, "budget");
        Objects.requireNonNull(belief, "belief");
    }

    /// A Character on tier 1, without Habits.
    public Persona(Values values, Set<Mask> masked, List<ActionFilter> filters) {
        this(values, masked, filters, Prior.NONE, Optional.empty(), Belief.EXACT);
    }

    /// This Persona thinking with `value`.
    public Persona withBudget(Budget value) {
        return new Persona(values, masked, filters, prior, Optional.of(value), belief);
    }

    /// This Persona believing `value`.
    public Persona withBelief(Belief value) {
        return new Persona(values, masked, filters, prior, budget, value);
    }

    /// The lookahead's settings for this Character, from `base`.
    public LookaheadAgent.Settings settings(LookaheadAgent.Settings base) {
        return new LookaheadAgent.Settings(values.weights(base.weights(), masked), values.pass(base.pass()),
                base.mulligan(), base.budget(), base.turnPlan(), filter(base.filter()));
    }

    /// The search's settings for this Character, from `base`: its Budget, or `base`'s without one.
    public SearchAgent.Settings search(SearchAgent.Settings base) {
        return new SearchAgent.Settings(values.weights(base.weights(), masked), values.pass(base.pass()),
                base.mulligan(), filter(base.filter()), prior, budget.orElse(base.budget()), values.risk(), belief);
    }

    /// A Character Seat's agent for a match run by `engine` that counts its iterations alone; `seed`
    /// reproduces its play.
    public Agent agent(Engine engine, long seed) {
        return agent(engine, seed, null);
    }

    /// A Character Seat's agent whose search keeps to its time cap by `clock` (nanoseconds; `null`
    /// for none).
    public Agent agent(Engine engine, long seed, LongSupplier clock) {
        return budget.isPresent() ? new SearchAgent(engine, seed, search(SearchAgent.Settings.DEFAULT), clock)
                : new LookaheadAgent(engine, seed, settings(LookaheadAgent.Settings.DEFAULT));
    }

    private ActionFilter filter(ActionFilter base) {
        return filters.isEmpty() ? base : base.then(ActionFilter.all(filters));
    }
}
