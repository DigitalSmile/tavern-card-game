package io.github.digitalsmile.tavern.roster.character;

import io.github.digitalsmile.tavern.ai.belief.BeliefFlaw;
import io.github.digitalsmile.tavern.ai.character.Mask;
import io.github.digitalsmile.tavern.ai.character.rule.FlawRule;
import io.github.digitalsmile.tavern.ai.tree.Conduct;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/// One of a Character's Flaws (game-flow 2.2): what the player reads, the evaluation terms it sets
/// to zero or halves (ADR 0099, ADR 0116), what it gets wrong in the belief (ADR 0104), the actions it
/// leaves out, the risk it gains during a match (ADR 0105, ADR 0116) and the noise it adds to the
/// search's values (ADR 0116). A Flaw that follows from the Character's own rules, Values or deck is
/// words only.
///
/// @param text    the Flaw in words
/// @param masked  the terms it sets to zero or halves
/// @param belief  what it gets wrong about the opponent's unknown cards
/// @param rule    the actions it leaves out
/// @param conduct the risk it gains: per gold lost (`tilt`), when hungry (`hunger`), per round lost
///                (`gamble`); [Conduct#PLAIN] for none
/// @param noise   what it multiplies the Budget's noise by (Wham-a-Wham: 2); 1 for nothing
public record Flaw(Localized text, Set<Mask> masked, Set<BeliefFlaw> belief, Optional<FlawRule> rule, Conduct conduct,
                   double noise) {

    public Flaw {
        Objects.requireNonNull(text, "text");
        masked = masked.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(masked));
        belief = belief.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(belief));
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(conduct, "conduct");
        if (conduct.worstCase() > 0 || conduct.safePass() > 0 || conduct.unitsFirst() > 0) {
            throw new IllegalArgumentException("a Flaw's conduct only moves risk: " + conduct);
        }
        if (!(noise >= 1 && noise <= 4)) {
            throw new IllegalArgumentException("a noise factor in [1, 4]: " + noise);
        }
    }

    /// A Flaw that masks terms.
    public Flaw(Localized text, Set<Mask> masked) {
        this(text, masked, Set.of(), Optional.empty(), Conduct.PLAIN, 1);
    }

    /// Whether the search plays it.
    public boolean played() {
        return !masked.isEmpty() || !belief.isEmpty() || rule.isPresent() || conduct.movesRisk() || noise > 1;
    }
}
