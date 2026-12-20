package io.github.digitalsmile.tavern.profile.record;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/// A Tournament Run the player ended (game-flow 4.1 and 7.6, ADR 0173): when, its Cups with their final
/// standings, and the player's Matches, whose Score with the Cup bonuses is the Run's.
///
/// @param mode    the Run's Mode
/// @param ended   when the player ended it
/// @param cups    its Cups, the first first
/// @param matches the player's Matches, the first first
public record FinishedRun(Mode mode, Instant ended, List<RunCup> cups, List<RunMatch> matches) {

    public FinishedRun {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(ended, "ended");
        cups = List.copyOf(cups);
        matches = List.copyOf(matches);
    }

    /// The Cup bonuses.
    public int bonus() {
        return cups.stream().mapToInt(RunCup::bonus).sum();
    }

    /// The Run's Score: its Matches' and its Cup bonuses.
    public int score() {
        return matches.stream().mapToInt(RunMatch::points).sum() + bonus();
    }

    /// How many of its Matches the player won.
    public int wins() {
        return (int) matches.stream().filter(RunMatch::won).count();
    }

    /// Whether the player won a Cup of the preset `preset` in it.
    public boolean won(String preset) {
        return cups.stream().anyMatch(cup -> cup.won() && cup.preset().filter(preset::equals).isPresent());
    }
}
