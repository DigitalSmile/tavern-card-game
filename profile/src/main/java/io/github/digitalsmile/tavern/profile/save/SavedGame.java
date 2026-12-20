package io.github.digitalsmile.tavern.profile.save;

import io.github.digitalsmile.tavern.profile.random.RandomFilters;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.rules.replay.Replay;

import java.time.Instant;
import java.util.Objects;

/// An unfinished Random game, kept by Save and exit (game-flow 7.4 and 7.6, ADR 0102): who it is played
/// against with which deck, the filters "again" rolls by, its Mode (ADR 0182), and the match so far as a
/// replay (its seed, both decks and every action), from which a host plays it again to go on.
///
/// @param opponent the Character's id
/// @param deck     the player's Predefined deck's id; in Modern the archetype the deck was built around
/// @param filters  the Random game's filters
/// @param mode     Classic or Modern
/// @param replay   the match so far
/// @param saved    when it was kept
public record SavedGame(String opponent, String deck, RandomFilters filters, Mode mode, Replay replay,
                        Instant saved) {

    public SavedGame {
        Objects.requireNonNull(opponent, "opponent");
        Objects.requireNonNull(deck, "deck");
        Objects.requireNonNull(filters, "filters");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(replay, "replay");
        Objects.requireNonNull(saved, "saved");
        if (replay.conceded().isPresent()) {
            throw new IllegalArgumentException("a conceded match is over, not saved");
        }
    }

    /// A Classic Random game.
    public SavedGame(String opponent, String deck, RandomFilters filters, Replay replay, Instant saved) {
        this(opponent, deck, filters, Mode.CLASSIC, replay, saved);
    }
}
