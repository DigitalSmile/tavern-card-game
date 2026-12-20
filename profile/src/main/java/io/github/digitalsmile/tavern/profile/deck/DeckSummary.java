package io.github.digitalsmile.tavern.profile.deck;

import io.github.digitalsmile.tavern.rules.deck.DeckViolation;

import java.util.List;

/// The deck builder's counters and validation line (design system 9.3: provision meter, unit
/// count, validation line).
///
/// @param cards      main cards
/// @param units      units among them
/// @param provisions provisions spent by the main cards and the stratagem
/// @param limit      provisions available: the base plus the leader's bonus
/// @param violations what keeps the deck from being played, in the validator's order; empty when legal
public record DeckSummary(int cards, int units, int provisions, int limit, List<DeckViolation> violations) {

    public DeckSummary {
        violations = List.copyOf(violations);
    }

    /// Whether the deck may be played.
    public boolean legal() {
        return violations.isEmpty();
    }

    /// Provisions still free; negative when the deck is over its limit.
    public int provisionsLeft() {
        return limit - provisions;
    }
}
