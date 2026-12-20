package io.github.digitalsmile.tavern.net.lobby;

import java.util.Locale;

/// A multiplayer game's rule set (game-flow 7.5): where the cards come from and what is at stake.
public enum MultiplayerRules {
    /// The full card pool (Predefined decks in Classic), the standard allowance for everyone, no Stakes:
    /// 1×1 and quick Cups.
    OPEN,
    /// Modern Cups of three or more: the Starter pool, then each entrant's Collection on the host, allowances
    /// that grow, Stakes and the Pot (ADR 0231).
    RUN;

    /// `open`, `run`.
    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }
}
