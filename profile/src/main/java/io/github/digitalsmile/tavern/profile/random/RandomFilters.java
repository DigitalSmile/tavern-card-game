package io.github.digitalsmile.tavern.profile.random;

import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.Objects;
import java.util.Optional;

/// The Random game's optional filters (game-flow 7.4): the opponent's Tier and faction.
///
/// @param tier    only Characters of this Tier; without it, those within one Tier of the rating band
/// @param faction only Characters playing this faction
public record RandomFilters(Optional<StrengthTier> tier, Optional<Faction> faction) {

    /// No filter.
    public static final RandomFilters ANY = new RandomFilters(Optional.empty(), Optional.empty());

    public RandomFilters {
        Objects.requireNonNull(tier, "tier");
        Objects.requireNonNull(faction, "faction");
    }

    public RandomFilters withTier(Optional<StrengthTier> value) {
        return new RandomFilters(value, faction);
    }

    public RandomFilters withFaction(Optional<Faction> value) {
        return new RandomFilters(tier, value);
    }
}
