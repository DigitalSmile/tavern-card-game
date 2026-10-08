package io.github.digitalsmile.gwent.roster.character;

import io.github.digitalsmile.gwent.ai.belief.BeliefFlaw;
import io.github.digitalsmile.gwent.ai.character.Mask;
import io.github.digitalsmile.gwent.ai.character.rule.FlawRule;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/// One of a Character's Flaws (game-flow 2.2): what the player reads, the evaluation terms it sets
/// to zero (ADR 0099), what it gets wrong in the belief (ADR 0104), the actions it leaves out and the
/// risk it gains as golds are lost (ADR 0105). A Flaw that follows from the Character's own rules,
/// Values or deck is words only.
///
/// @param text   the Flaw in words
/// @param masked the terms it sets to zero
/// @param belief what it gets wrong about the opponent's unknown cards
/// @param rule   the actions it leaves out
/// @param tilt   risk gained per gold of its own lost; 0 for none
public record Flaw(Localized text, Set<Mask> masked, Set<BeliefFlaw> belief, Optional<FlawRule> rule, double tilt) {

    public Flaw {
        Objects.requireNonNull(text, "text");
        masked = masked.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(masked));
        belief = belief.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(belief));
        Objects.requireNonNull(rule, "rule");
        if (!(tilt >= 0 && tilt <= 1)) {
            throw new IllegalArgumentException("a tilt in [0, 1]: " + tilt);
        }
    }

    /// A Flaw that masks terms.
    public Flaw(Localized text, Set<Mask> masked) {
        this(text, masked, Set.of(), Optional.empty(), 0);
    }

    /// Whether the search plays it.
    public boolean played() {
        return !masked.isEmpty() || !belief.isEmpty() || rule.isPresent() || tilt > 0;
    }
}
