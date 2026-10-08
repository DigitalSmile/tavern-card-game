package io.github.digitalsmile.gwent.app.random;

import io.github.digitalsmile.gwent.profile.random.RandomFilters;
import io.github.digitalsmile.gwent.profile.random.Roll;
import io.github.digitalsmile.gwent.rules.replay.Replay;

import java.util.Objects;
import java.util.Optional;

/// A Classic Random game as the menus start it (ADR 0101): its first roll, the filters "again" rolls
/// by, and for a saved game the match so far, which its first match goes on from (ADR 0102).
///
/// @param roll    the opponent and the player's deck
/// @param filters the filters the roll was drawn under
/// @param resume  the saved match's replay, if it goes on from one
public record RandomGameStart(Roll roll, RandomFilters filters, Optional<Replay> resume) {

    public RandomGameStart {
        Objects.requireNonNull(roll, "roll");
        Objects.requireNonNull(filters, "filters");
        Objects.requireNonNull(resume, "resume");
    }

    /// A new game.
    public RandomGameStart(Roll roll, RandomFilters filters) {
        this(roll, filters, Optional.empty());
    }
}
