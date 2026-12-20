package io.github.digitalsmile.tavern.roster.character;

import io.github.digitalsmile.tavern.ai.character.rule.SignatureRule;
import io.github.digitalsmile.tavern.ai.tree.Conduct;

import java.util.Objects;
import java.util.Optional;

/// One of a Character's Signature rules (game-flow 2.2): what the player reads, and how it is played:
/// a filter on the actions (ADR 0099, ADR 0105), or a conduct of the search (ADR 0105).
///
/// @param text    the rule in words
/// @param rule    the filter it is played with
/// @param conduct how it takes the search's answer
public record Signature(Localized text, Optional<SignatureRule> rule, Optional<Conduct> conduct) {

    public Signature {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(conduct, "conduct");
    }

    /// A rule played as a filter, or as words only.
    public Signature(Localized text, Optional<SignatureRule> rule) {
        this(text, rule, Optional.empty());
    }

    /// Whether it is played at all.
    public boolean played() {
        return rule.isPresent() || conduct.isPresent();
    }
}
