package io.github.digitalsmile.tavern.app.match.table;

import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.app.match.view.MatchProjection;
import io.github.digitalsmile.tavern.render.board.art.BoardKey;
import io.github.digitalsmile.tavern.render.board.art.TableBoards;
import io.github.digitalsmile.tavern.rules.card.Faction;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@Tag("data")
class MatchBoardsTest {

    @Test
    void everyFactionHasAHalfBoardOfItsOwn() {
        var boards = EnumSet.noneOf(BoardKey.class);
        for (var faction : Faction.values()) {
            if (faction != Faction.NEUTRAL) {
                var board = MatchBoards.board(faction);
                assertEquals(BoardKey.Kind.FACTION, board.kind(), faction.name());
                boards.add(board);
            }
        }
        assertEquals(Arrays.stream(BoardKey.values()).filter(key -> key.kind() == BoardKey.Kind.FACTION).count(),
                boards.size(), "one each");
    }

    @Test
    void aDeckOfNoFactionPlaysAtTheTavernTable() {
        assertEquals(BoardKey.TAVERN_TABLE, MatchBoards.board(Faction.NEUTRAL));
    }

    @Test
    void theViewersDeckIsNearAndTheOthersFar() {
        var snapshot = MatchFixture.starter(7).snapshot();
        var mine = MatchBoards.board(MatchProjection.faction(snapshot, MatchSession.HUMAN));
        var theirs = MatchBoards.board(MatchProjection.faction(snapshot, MatchSession.AI));
        assertNotEquals(mine, theirs, "the default match is Northern Realms against Nilfgaard");
        assertEquals(new TableBoards(mine, theirs), MatchBoards.of(snapshot, MatchSession.HUMAN));
        assertEquals(new TableBoards(theirs, mine), MatchBoards.of(snapshot, MatchSession.AI));
    }
}
