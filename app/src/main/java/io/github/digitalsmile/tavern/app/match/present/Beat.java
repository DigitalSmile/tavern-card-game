package io.github.digitalsmile.tavern.app.match.present;

import io.github.digitalsmile.tavern.render.vfx.VfxCue;

import java.util.List;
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
/// @param effects   what it plays on its cards at its start (ADR 0063)
/// @param reveal    seconds from its start until its numbers change: its effect's impact (ADR 0064)
record Beat(double at, double duration, Set<Integer> placed, Set<Integer> shown, Optional<Cue> cue,
            List<VfxCue> effects, double reveal) {

    Beat {
        placed = Set.copyOf(placed);
        shown = Set.copyOf(shown);
        Objects.requireNonNull(cue, "cue");
        effects = List.copyOf(effects);
        if (reveal < 0 || reveal > duration) {
            throw new IllegalArgumentException("numbers at " + reveal + " of a beat of " + duration);
        }
    }

    /// A beat that plays no effect.
    Beat(double at, double duration, Set<Integer> placed, Set<Integer> shown, Optional<Cue> cue) {
        this(at, duration, placed, shown, cue, List.of(), 0);
    }

    /// When its numbers change.
    double revealed() {
        return at + reveal;
    }

    double end() {
        return at + duration;
    }
}
