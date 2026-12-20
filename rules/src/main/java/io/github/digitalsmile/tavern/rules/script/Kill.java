package io.github.digitalsmile.tavern.rules.script;

import io.github.digitalsmile.tavern.rules.state.Row;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// A unit a card destroyed, as its `Deathblow` ability sees it. The unit has already left the
/// board, so where it stood is recorded here.
///
/// @param victim the destroyed instance (now in the graveyard or banished)
/// @param side   the side it was on
/// @param row    the row it was on
/// @param left   the unit that was directly left of it, `-1` for none
/// @param right  the unit that was directly right of it, `-1` for none
/// @param excess damage beyond what destroyed it (0 when destroyed without damage)
public record Kill(int victim, int side, Row row, int left, int right, int excess) {

    public Kill {
        Objects.requireNonNull(row, "row");
    }

    /// The units that stood next to the victim, left first.
    public List<Integer> adjacent() {
        var ids = new ArrayList<Integer>(2);
        if (left >= 0) {
            ids.add(left);
        }
        if (right >= 0) {
            ids.add(right);
        }
        return ids;
    }

    /// The unit that stood right of the victim.
    public Optional<Integer> rightUnit() {
        return right < 0 ? Optional.empty() : Optional.of(right);
    }
}
