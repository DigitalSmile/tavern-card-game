package io.github.digitalsmile.tavern.tournament.control;

import io.github.digitalsmile.tavern.tournament.collection.Holdings;

import java.util.Objects;
import java.util.Optional;

/// A Cup as its Tournament Controller has it at one moment (ADR 0185): its Bracket, and in Modern what every
/// entrant holds, the two read together so that a Series' end is in both or in neither.
///
/// @param cup      the Cup
/// @param holdings what the entrants hold, in a Modern Cup
public record CupState(Cup cup, Optional<Holdings> holdings) {

    public CupState {
        Objects.requireNonNull(cup, "cup");
        Objects.requireNonNull(holdings, "holdings");
    }
}
