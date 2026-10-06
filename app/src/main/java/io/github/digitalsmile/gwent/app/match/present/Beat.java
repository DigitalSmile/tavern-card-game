package io.github.digitalsmile.gwent.app.match.present;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/// One step of a [Timeline] before it is turned into keyframes: when it starts, how long it holds
/// the input, and which cards change place or numbers in it.
///
/// @param at        seconds from the start
/// @param duration  seconds it blocks from its start
/// @param placed    cards whose place changes in this beat
/// @param shown     cards whose numbers change in this beat
/// @param cue       what the board announces at its start, if anything (ADR 0046)
record Beat(double at, double duration, Set<Integer> placed, Set<Integer> shown, Optional<Cue> cue) {

    Beat {
        placed = Set.copyOf(placed);
        shown = Set.copyOf(shown);
        Objects.requireNonNull(cue, "cue");
    }

    double end() {
        return at + duration;
    }
}
