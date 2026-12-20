package io.github.digitalsmile.tavern.app.random;

import io.github.digitalsmile.tavern.profile.random.RandomFilters;
import io.github.digitalsmile.tavern.profile.random.Roll;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.rules.replay.Replay;

import java.util.Objects;
import java.util.Optional;

/// A Random game as the menus start it (ADR 0101): its first roll, the filters "again" rolls by, its Mode
/// (ADR 0182), and for a saved game the match so far, which its first match goes on from (ADR 0102).
///
/// @param roll    the opponent and the player's deck; in Modern the archetype the deck is built around
/// @param filters the filters the roll was drawn under
/// @param mode    Classic or Modern
/// @param resume  the saved match's replay, if it goes on from one
public record RandomGameStart(Roll roll, RandomFilters filters, Mode mode, Optional<Replay> resume) {

    public RandomGameStart {
        Objects.requireNonNull(roll, "roll");
        Objects.requireNonNull(filters, "filters");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(resume, "resume");
    }

    /// A Classic game, going on from `resume` if present.
    public RandomGameStart(Roll roll, RandomFilters filters, Optional<Replay> resume) {
        this(roll, filters, Mode.CLASSIC, resume);
    }

    /// A new Classic game.
    public RandomGameStart(Roll roll, RandomFilters filters) {
        this(roll, filters, Optional.empty());
    }
}
