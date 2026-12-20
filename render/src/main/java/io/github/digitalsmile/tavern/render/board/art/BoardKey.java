package io.github.digitalsmile.tavern.render.board.art;

import java.util.Arrays;
import java.util.Optional;

/// The ten boards of the art set (board-art.md 5, ADR 0117): one half-board per faction, which a
/// match joins with the other side's at the centre line, and five venues, each drawn as both halves.
public enum BoardKey {

    NORTHERN_REALMS("northern-realms", Kind.FACTION),
    NILFGAARD("nilfgaard", Kind.FACTION),
    MONSTERS("monsters", Kind.FACTION),
    SKELLIGE("skellige", Kind.FACTION),
    SCOIATAEL("scoiatael", Kind.FACTION),
    TAVERN_TABLE("tavern-table", Kind.VENUE),
    HARBOUR_DECK("harbour-deck", Kind.VENUE),
    NOBLES_STUDY("nobles-study", Kind.VENUE),
    MARKET_STALL("market-stall", Kind.VENUE),
    TOURNAMENT_HALL("tournament-hall", Kind.VENUE);

    /// What a board stands for.
    public enum Kind {
        /// A faction's half-board: the player's near, the opponent's far.
        FACTION,
        /// A place a match is played in, the same on both halves.
        VENUE
    }

    private final String key;
    private final Kind kind;

    BoardKey(String key, Kind kind) {
        this.key = key;
        this.kind = kind;
    }

    /// The board's key in the art manifest (`boards[].key`).
    public String key() {
        return key;
    }

    public Kind kind() {
        return kind;
    }

    /// The board the manifest names `key`.
    public static Optional<BoardKey> of(String key) {
        return Arrays.stream(values()).filter(board -> board.key.equals(key)).findFirst();
    }
}
