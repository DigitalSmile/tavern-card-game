package io.github.digitalsmile.gwent.roster.character;

import io.github.digitalsmile.gwent.ai.belief.BeliefFlaw;
import io.github.digitalsmile.gwent.ai.character.Mask;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/// One of a Character's Flaws (game-flow 2.2): what the player reads, the evaluation terms it sets
/// to zero (ADR 0099) and what it gets wrong in the belief (ADR 0104). A Flaw of targets or a changing
/// risk does neither yet and waits for slice 2b.
///
/// @param text   the Flaw in words
/// @param masked the terms it sets to zero
/// @param belief what it gets wrong about the opponent's unknown cards
public record Flaw(Localized text, Set<Mask> masked, Set<BeliefFlaw> belief) {

    public Flaw {
        Objects.requireNonNull(text, "text");
        masked = masked.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(masked));
        belief = belief.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(belief));
    }

    /// A Flaw that masks terms.
    public Flaw(Localized text, Set<Mask> masked) {
        this(text, masked, Set.of());
    }

    /// Whether the search plays it.
    public boolean played() {
        return !masked.isEmpty() || !belief.isEmpty();
    }
}
