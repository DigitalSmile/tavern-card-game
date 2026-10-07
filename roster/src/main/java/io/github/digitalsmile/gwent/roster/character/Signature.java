package io.github.digitalsmile.gwent.roster.character;

import io.github.digitalsmile.gwent.ai.character.rule.SignatureRule;

import java.util.Objects;
import java.util.Optional;

/// One of a Character's Signature rules (game-flow 2.2): what the player reads, and the rule tier 1
/// keeps, when it can (ADR 0099). One it cannot waits for the search of M10.
///
/// @param text the rule in words
/// @param rule the filter tier 1 plays it with
public record Signature(Localized text, Optional<SignatureRule> rule) {

    public Signature {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(rule, "rule");
    }
}
