package io.github.digitalsmile.tavern.app.match.view;

import io.github.digitalsmile.tavern.app.card.CardLooks;
import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TallyTest {

    @Test
    void theTallyOfTheViewsIsTheRulesScore() {
        var state = MatchFixture.playedState(31, (played, legal) -> legal.stream().anyMatch(a -> a instanceof PlayCard)
                && played.score(0) > 0 && played.score(1) > 0);
        for (int viewer : new int[]{0, 1}) {
            var table = MatchProjection.of(Snapshot.of(state, Viewer.of(viewer)), viewer, CardLooks.standard(),
                    id -> "Card " + id, _ -> "");
            var tally = Tally.of(table.views(), viewer);
            assertEquals(state.score(viewer), tally.total(TableSide.PLAYER));
            assertEquals(state.score(1 - viewer), tally.total(TableSide.OPPONENT));
            assertEquals(state.rowScore(viewer, Row.MELEE), tally.row(Lane.PLAYER_MELEE));
            assertEquals(state.rowScore(1 - viewer, Row.RANGED), tally.row(Lane.OPPONENT_RANGED));
            assertEquals(state.zoneSize(viewer, Zone.HAND), tally.hand(TableSide.PLAYER));
        }
    }

    @Test
    void anEmptyTableTalliesNothing() {
        var tally = Tally.of(Map.of(), 0);
        assertEquals(0, tally.total(TableSide.PLAYER));
        assertEquals(0, tally.hand(TableSide.OPPONENT));
        assertEquals(0, tally.row(Lane.OPPONENT_MELEE));
    }
}
