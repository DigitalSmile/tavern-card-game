package io.github.digitalsmile.tavern.app.random;

import io.github.digitalsmile.tavern.app.match.MatchController;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.rules.replay.Replay;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

/// What the match screen needs of a Random game (ADR 0101, ADR 0102): its matches, each booked at its
/// end, and Save and exit, which keeps the one being played.
///
/// @param matches the next match with the settings: the first, then each "again"
/// @param save    keeps the unfinished match being played
public record RandomGamePlay(Function<Settings, MatchController> matches, Consumer<Replay> save) {

    public RandomGamePlay {
        Objects.requireNonNull(matches, "matches");
        Objects.requireNonNull(save, "save");
    }
}
