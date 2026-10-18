package io.github.digitalsmile.gwent.net.lobby;

import java.util.Locale;

/// A multiplayer game's rule set (game-flow 7.5): where the cards come from and what is at stake.
public enum MultiplayerRules {
    /// The full card pool (Predefined decks in Classic), the standard allowance for everyone, no Stakes:
    /// 1×1 and quick Cups.
    OPEN,
    /// Modern only: the Starter pool, then each entrant's Collection on the host, allowances that grow,
    /// Stakes and the Pot: Cups of three or more. A lobby refuses it for now (M13 slice 4b).
    RUN;

    /// `open`, `run`.
    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }
}
