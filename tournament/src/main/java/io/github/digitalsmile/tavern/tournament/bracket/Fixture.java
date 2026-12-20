package io.github.digitalsmile.tavern.tournament.bracket;

import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.series.Side;

import java.util.Objects;

/// One Series a Bracket schedules: its round and place in it, and its two entrants, `a` the one seeded
/// higher (the Series' [Side#A]).
///
/// @param round the round, from 0
/// @param slot  its place in the round, from 0
/// @param a     the entrant seeded higher
/// @param b     the other
public record Fixture(int round, int slot, Entrant a, Entrant b) {

    /// More Series than any round of a 16-entrant Cup has; numbers a Fixture across the Cup.
    static final int SLOTS = 64;

    public Fixture {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (a.equals(b)) {
            throw new IllegalArgumentException(a.id() + " cannot play itself");
        }
    }

    /// The entrant at `side`.
    public Entrant entrant(Side side) {
        return side == Side.A ? a : b;
    }

    /// Whether `entrant` plays in it.
    public boolean has(Entrant entrant) {
        return a.equals(entrant) || b.equals(entrant);
    }

    /// Whether it is between two Characters: a Series the Tournament Controller plays itself.
    public boolean betweenCharacters() {
        return a instanceof Entrant.Seated && b instanceof Entrant.Seated;
    }

    /// Whether one side is the [Entrant#BYE]: the other goes through without a Series (ADR 0202).
    public boolean bye() {
        return a instanceof Entrant.Bye || b instanceof Entrant.Bye;
    }

    /// Its number in the Cup, from which its Series' seed is drawn.
    public int index() {
        return round * SLOTS + slot;
    }
}
