package io.github.digitalsmile.tavern.host.view;

import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnapshotTest {

    private final Engine engine = new Engine();
    private final GameState state = engine.newMatch(new MatchSetup(RuleSet.STANDARD, 4, TestCards.standardDeck0(),
            TestCards.standardDeck1())).state();

    @Test
    void theOwnHandIsSeenAndTheOtherOnlyCounted() {
        // when
        var snapshot = Snapshot.of(state, Viewer.FIRST);
        // then
        var mine = state.cards(0, Zone.HAND);
        var theirs = state.cards(1, Zone.HAND);
        assertArrayEquals(mine, snapshot.cards(0, Zone.HAND));
        assertArrayEquals(theirs, snapshot.cards(1, Zone.HAND));
        for (int id : mine) {
            assertEquals(state.def(id), snapshot.def(id));
            assertEquals(state.power(id), snapshot.power(id));
            assertEquals(state.indexOf(id), snapshot.indexOf(id));
        }
        for (int id : theirs) {
            assertFalse(snapshot.knows(id));
            assertEquals(Optional.empty(), snapshot.find(id));
            assertEquals(Zone.HAND, snapshot.zoneOf(id));
            assertThrows(IllegalArgumentException.class, () -> snapshot.def(id));
            assertThrows(IllegalArgumentException.class, () -> snapshot.power(id));
        }
    }

    @Test
    void aDeckIsACount() {
        // when
        var snapshot = Snapshot.of(state, Viewer.SPECTATOR);
        // then
        for (int side = 0; side < 2; side++) {
            assertEquals(state.zoneSize(side, Zone.DECK), snapshot.zoneSize(side, Zone.DECK));
            assertEquals(0, snapshot.cards(side, Zone.DECK).length);
            for (int id : state.cards(side, Zone.DECK)) {
                assertFalse(snapshot.has(id));
            }
            for (int id : state.cards(side, Zone.HAND)) {
                assertFalse(snapshot.knows(id));
            }
        }
    }

    @Test
    void theMatchsNumbersAndTheLeadersArePublic() {
        // when
        var snapshot = Snapshot.of(state, Viewer.SECOND);
        // then
        assertEquals(Phase.MULLIGAN, snapshot.phase());
        assertEquals(state.round(), snapshot.round());
        assertEquals(state.activePlayer(), snapshot.activePlayer());
        assertEquals(state.firstPlayer(), snapshot.firstPlayer());
        assertFalse(snapshot.isOver());
        for (int side = 0; side < 2; side++) {
            assertEquals(state.mulligansLeft(side), snapshot.mulligansLeft(side));
            assertEquals(state.leaderInstance(side), snapshot.leaderInstance(side));
            assertEquals(state.def(state.leaderInstance(side)), snapshot.def(snapshot.leaderInstance(side)));
            assertEquals(0, snapshot.roundScore(1, side));
            assertEquals(0, snapshot.roundScore(9, side));
        }
    }

    @Test
    void numbersStatusesAndWeatherAreRead() {
        // given
        int unit = state.cards(0, Zone.HAND)[0];
        state.moveCard(unit, 0, Zone.MELEE);
        state.setPower(unit, 11);
        state.addStatus(unit, Status.SHIELD);
        state.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FOG), 3);
        // when
        var snapshot = Snapshot.of(state, Viewer.SECOND);
        // then
        assertEquals(11, snapshot.power(unit));
        assertTrue(snapshot.hasStatus(unit, Status.SHIELD));
        assertEquals(Zone.MELEE, snapshot.zoneOf(unit));
        assertEquals(0, snapshot.sideOf(unit));
        assertEquals(Optional.of(RowEffect.FOG), snapshot.rowEffect(1, Row.RANGED));
        assertEquals(Optional.empty(), snapshot.rowEffect(0, Row.RANGED));
    }

    @Test
    void theChooserSeesTheOptionsInADeckAndTheOthersDoNot() {
        // given
        var deck = state.cards(0, Zone.DECK);
        state.setPendingChoice(new PendingChoice(0, List.of(deck[0], deck[1], PendingChoice.DECLINE),
                state.leaderInstance(0), 1, Zone.DECK, 0));
        // when
        var chooser = Snapshot.of(state, Viewer.FIRST);
        var other = Snapshot.of(state, Viewer.SECOND);
        // then
        var question = chooser.pendingChoice().orElseThrow();
        assertEquals(ChoiceKind.TARGET, question.kind());
        assertEquals(List.of(deck[0], deck[1], PendingChoice.DECLINE), question.options());
        assertEquals(state.def(deck[0]), chooser.def(deck[0]));
        assertEquals(Zone.DECK, chooser.zoneOf(deck[1]));
        assertEquals(List.of(PendingChoice.DECLINE), other.pendingChoice().orElseThrow().options());
        assertFalse(other.has(deck[0]));
    }

    @Test
    void snapshotsOfTheSameStateAreEqual() {
        assertEquals(Snapshot.of(state, Viewer.FIRST), Snapshot.of(state.copy(), Viewer.FIRST));
        engine.apply(state, new EndMulligan());
        assertEquals(Snapshot.of(state, Viewer.FIRST), Snapshot.of(state, Viewer.FIRST));
    }
}
