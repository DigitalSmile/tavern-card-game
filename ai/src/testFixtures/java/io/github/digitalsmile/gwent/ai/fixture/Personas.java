package io.github.digitalsmile.gwent.ai.fixture;

import io.github.digitalsmile.gwent.ai.belief.Belief;
import io.github.digitalsmile.gwent.ai.card.CardClasses;
import io.github.digitalsmile.gwent.ai.character.Mask;
import io.github.digitalsmile.gwent.ai.character.Persona;
import io.github.digitalsmile.gwent.ai.character.Values;
import io.github.digitalsmile.gwent.ai.eval.RoundPlan;
import io.github.digitalsmile.gwent.ai.habit.Prior;
import io.github.digitalsmile.gwent.ai.policy.ActionFilter;
import io.github.digitalsmile.gwent.ai.tree.Budget;
import io.github.digitalsmile.gwent.ai.tree.Conduct;

import java.util.List;
import java.util.Set;

/// [Persona]s for tests: believing exactly, knowing no card classes, on an even plan, taking the search's answer
/// plainly.
public final class Personas {

    /// A small search, quick enough for whole test matches.
    public static final Budget SMALL = new Budget(60, 0, 0.5);

    private Personas() {
    }

    /// A Character without Habits thinking with [#SMALL].
    public static Persona of(Values values, Set<Mask> masked, List<ActionFilter> filters) {
        return of(values, masked, filters, Prior.NONE, SMALL);
    }

    /// A Character with the Habits `prior`, thinking with `budget`.
    public static Persona of(Values values, Set<Mask> masked, List<ActionFilter> filters, Prior prior,
                             Budget budget) {
        return new Persona(values, masked, filters, prior, budget, Belief.EXACT, CardClasses.NONE, RoundPlan.EVEN,
                Conduct.PLAIN);
    }
}
