package io.github.digitalsmile.gwent.roster.character;

import io.github.digitalsmile.gwent.ai.character.Mask;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/// One of a Character's Flaws (game-flow 2.2): what the player reads, and the evaluation terms tier 1
/// sets to zero for it (ADR 0099). A Flaw of beliefs, targets or a changing risk masks nothing yet
/// and waits for M10.
///
/// @param text   the Flaw in words
/// @param masked the terms it sets to zero on tier 1
public record Flaw(Localized text, Set<Mask> masked) {

    public Flaw {
        Objects.requireNonNull(text, "text");
        masked = masked.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(masked));
    }

    /// Whether tier 1 plays it.
    public boolean onTierOne() {
        return !masked.isEmpty();
    }
}
