package io.github.digitalsmile.tavern.net.lobby.cup;

/// Where one Series of a multiplayer Cup stands (ADR 0202).
public enum CupSeriesStatus {
    /// Its round has not begun, or a paused Cup has not opened it yet (ADR 0232).
    WAITING,
    /// A person plays it on the host's tables: it may be watched.
    PLAYING,
    /// In a `run`, it waits for a person to repair a deck that lost a card (ADR 0231).
    REPAIRING,
    /// Two Characters play it headless; its replays are kept.
    HEADLESS,
    /// It is over.
    PLAYED,
    /// One side is the bye: the other went through without a Series.
    BYE
}
