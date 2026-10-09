package io.github.digitalsmile.gwent.app.match.table;

import io.github.digitalsmile.gwent.app.match.view.MatchProjection;
import io.github.digitalsmile.gwent.host.view.Snapshot;
import io.github.digitalsmile.gwent.render.board.art.BoardKey;
import io.github.digitalsmile.gwent.render.board.art.TableBoards;
import io.github.digitalsmile.gwent.rules.card.Faction;

/// Which boards a match is drawn on (design system 2.4, ADR 0117): each side's deck brings its
/// faction's half-board, the viewer's near and the other's far. A deck of no faction plays at the
/// Tavern table. The venues are for the Tournament's Cups (M11).
public final class MatchBoards {

    private MatchBoards() {
    }

    /// The half-board of a deck of `faction`.
    public static BoardKey board(Faction faction) {
        return switch (faction) {
            case NORTHERN_REALMS -> BoardKey.NORTHERN_REALMS;
            case NILFGAARD -> BoardKey.NILFGAARD;
            case MONSTERS -> BoardKey.MONSTERS;
            case SKELLIGE -> BoardKey.SKELLIGE;
            case SCOIATAEL -> BoardKey.SCOIATAEL;
            case NEUTRAL -> BoardKey.TAVERN_TABLE;
        };
    }

    /// The table of the match in `state` seen from `viewer`: their deck's board near.
    public static TableBoards of(Snapshot state, int viewer) {
        return new TableBoards(board(MatchProjection.faction(state, viewer)),
                board(MatchProjection.faction(state, 1 - viewer)));
    }
}
