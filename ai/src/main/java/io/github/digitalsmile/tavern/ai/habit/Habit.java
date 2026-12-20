package io.github.digitalsmile.tavern.ai.habit;

import java.util.List;
import java.util.Objects;

/// A Habit of a Predefined deck (game-flow glossary: a soft preference for an action, fed to the
/// search as a prior): the words a reader sees and the [Lean]s the search follows.
///
/// @param text  "Cooldown engines on one row"
/// @param leans what it prefers; none for a Habit kept as words only
public record Habit(String text, List<Lean> leans) {

    public Habit {
        Objects.requireNonNull(text, "text");
        leans = List.copyOf(leans);
    }
}
