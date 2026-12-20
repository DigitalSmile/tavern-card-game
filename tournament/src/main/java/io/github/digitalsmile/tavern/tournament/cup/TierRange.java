package io.github.digitalsmile.tavern.tournament.cup;

import io.github.digitalsmile.tavern.roster.character.StrengthTier;

import java.util.Objects;

/// The Tiers a Cup's field is drawn from (game-flow 7.3: "8, T1–T2"), both ends included.
///
/// @param low  the lowest
/// @param high the highest
public record TierRange(StrengthTier low, StrengthTier high) {

    public TierRange {
        Objects.requireNonNull(low, "low");
        Objects.requireNonNull(high, "high");
        if (low.compareTo(high) > 0) {
            throw new IllegalArgumentException(low + " is above " + high);
        }
    }

    public boolean contains(StrengthTier tier) {
        return tier.compareTo(low) >= 0 && tier.compareTo(high) <= 0;
    }
}
