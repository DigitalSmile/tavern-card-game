package io.github.digitalsmile.gwent.app.random;

import io.github.digitalsmile.gwent.profile.random.RandomFilters;
import io.github.digitalsmile.gwent.profile.random.Roll;

import java.util.Objects;

/// A Classic Random game as the menus start it (ADR 0101): its first roll, and the filters "again"
/// rolls by.
///
/// @param roll    the opponent and the player's deck
/// @param filters the filters the roll was drawn under
public record RandomGameStart(Roll roll, RandomFilters filters) {

    public RandomGameStart {
        Objects.requireNonNull(roll, "roll");
        Objects.requireNonNull(filters, "filters");
    }
}
