package io.github.digitalsmile.tavern.tournament.series;

/// One of a Series' two entrants. [#A] is the one seeded higher: a Series that can find no winner by its
/// Matches goes to it (ADR 0166).
public enum Side {
    A,
    B;

    /// The entrant across the table.
    public Side other() {
        return this == A ? B : A;
    }
}
