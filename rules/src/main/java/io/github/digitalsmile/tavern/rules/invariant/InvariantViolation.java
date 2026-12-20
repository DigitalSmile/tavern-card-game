package io.github.digitalsmile.tavern.rules.invariant;

import java.util.Objects;

/// One broken invariant of a game state.
///
/// @param kind    which invariant
/// @param detail  English description with the offending ids and values
public record InvariantViolation(Kind kind, String detail) {

    public InvariantViolation {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(detail, "detail");
    }

    /// The invariants of plan section 10 plus internal consistency checks.
    public enum Kind {
        /// A row holds more cards than the row limit.
        ROW_LIMIT,
        /// A hand holds more cards than the hand limit.
        HAND_LIMIT,
        /// An instance is in no zone or in more than one.
        ZONE_MEMBERSHIP,
        /// The location index of an instance disagrees with the zone lists.
        LOCATION_INDEX,
        /// Effects are queued at an action boundary without a pending choice.
        QUEUE_NOT_EMPTY,
        /// Phase bookkeeping is inconsistent (active player passed, result missing, …).
        FLOW,
        /// A card off the board carries board data (statuses, order charges, cooldown).
        BOARD_DATA
    }

    @Override
    public String toString() {
        return kind + ": " + detail;
    }
}
