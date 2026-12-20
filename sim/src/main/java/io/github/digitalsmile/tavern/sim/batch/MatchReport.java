package io.github.digitalsmile.tavern.sim.batch;

import io.github.digitalsmile.tavern.rules.state.Outcome;

import java.util.Optional;

/// Result of one batch match.
///
/// @param seed     match seed
/// @param result   match outcome, empty if the match failed
/// @param actions  actions applied
/// @param rounds   rounds played
/// @param failure  first problem found (exception, invariant violation, replay mismatch), if any
public record MatchReport(long seed, Optional<Outcome> result, int actions, int rounds, Optional<String> failure) {
}
