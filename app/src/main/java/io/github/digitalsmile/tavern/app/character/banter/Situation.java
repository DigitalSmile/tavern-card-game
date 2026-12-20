package io.github.digitalsmile.tavern.app.character.banter;

/// What a Character speaks about (ADR 0158), as it sees the match from its own seat.
public enum Situation {

    /// The match begins.
    GREETING("greeting", true),
    /// It won the round.
    ROUND_WON("round-won", true),
    /// It lost the round.
    ROUND_LOST("round-lost", true),
    /// The player passed while it plays on.
    PLAYER_PASSED("player-passed", false),
    /// It passed.
    PASSED("passed", false),
    /// Its move swung the scores its way.
    STRONG_PLAY("strong-play", false),
    /// The player's move swung the scores against it.
    PLAYER_STRONG_PLAY("player-strong-play", false),
    /// It has just fallen far behind in the round.
    FALLING_BEHIND("falling-behind", false),
    /// It made an ordinary move (ADR 0162).
    PLAYED("played", false),
    /// The player made an ordinary move.
    PLAYER_PLAYED("player-played", false),
    /// The player has been thinking over a turn for a while.
    IDLE("idle", false),
    /// It won the match.
    MATCH_WON("match-won", true),
    /// It lost the match.
    MATCH_LOST("match-lost", true);

    private final String key;
    private final boolean always;

    Situation(String key, boolean always) {
        this.key = key;
        this.always = always;
    }

    /// Its key in the book (`round-won`).
    public String key() {
        return key;
    }

    /// Whether it is always spoken about; the others only now and then, and not over another line.
    public boolean always() {
        return always;
    }
}
