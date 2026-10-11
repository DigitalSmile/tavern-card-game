package io.github.digitalsmile.gwent.net.lobby.series;

/// Where a Series over the network stands (ADR 0200).
public enum SeriesStep {
    /// Each entrant bans decks of the other's Lineup.
    BANS,
    /// Each entrant picks the deck of the next Match, hidden from the other until both have.
    PICKS,
    /// A Match is played.
    MATCH,
    /// The Series is over.
    OVER
}
