package io.github.digitalsmile.tavern.rules.invariant;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.effect.Effect.Boost;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.invariant.InvariantViolation.Kind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvariantCheckerTest {

    private static List<Kind> kinds(GameState state) {
        return InvariantChecker.check(state).stream().map(InvariantViolation::kind).toList();
    }

    private static CardDef[] units(int count) {
        return IntStream.range(0, count).mapToObj(i -> unit(100 + i, 1)).toArray(CardDef[]::new);
    }

    @Test
    void consistentStateHasNoViolations() {
        var state = Given.state().hand(0, unit(1, 1)).melee(1, unit(2, 2)).turnOf(0).build();
        assertEquals(List.of(), InvariantChecker.check(state));
        assertDoesNotThrow(() -> InvariantChecker.requireValid(state));
    }

    @Test
    void rowAboveTheLimit() {
        var state = Given.state().melee(1, units(10)).hand(0, unit(1, 1)).turnOf(0).build();
        assertEquals(List.of(Kind.ROW_LIMIT), kinds(state));
    }

    @Test
    void handAboveTheLimit() {
        var state = Given.state().hand(0, units(11)).turnOf(0).build();
        assertEquals(List.of(Kind.HAND_LIMIT), kinds(state));
        var error = assertThrows(InvariantViolationException.class, () -> InvariantChecker.requireValid(state));
        assertEquals(Kind.HAND_LIMIT, error.violations().getFirst().kind());
    }

    @Test
    void queuedEffectsWithoutPendingChoice() {
        var state = Given.state().hand(0, unit(1, 1)).turnOf(0).build();
        state.queue().add(new Boost(0, 0, 1));
        assertEquals(List.of(Kind.QUEUE_NOT_EMPTY), kinds(state));
        state.setPendingChoice(new PendingChoice(0, List.of(0), 0, 1, Zone.MELEE, 0));
        assertEquals(List.of(), kinds(state));
    }

    @Test
    void aPendingChoiceBelongsToTheActivePlayer() {
        var state = Given.state().hand(0, unit(1, 1)).turnOf(0).build();
        state.setPendingChoice(new PendingChoice(1, List.of(0), 0, 1, Zone.MELEE, 0));
        assertEquals(List.of(Kind.FLOW), kinds(state));
    }

    @Test
    void cardsOffTheBoardCarryNoBoardData() {
        var state = Given.state().hand(0, unit(1, 1)).melee(0, unit(2, 2)).turnOf(0).build();
        state.setCharges(1, 3);
        state.setStatuses(1, Status.SHIELD.bit());
        assertEquals(List.of(), kinds(state), "board unit");
        state.setCharges(0, 1);
        assertEquals(List.of(Kind.BOARD_DATA), kinds(state), "hand card");
    }

    @Test
    void anEmptyHandIsFineAfterPlayingTheLastCard() {
        var state = Given.state().hand(1, unit(1, 1)).turnOf(0).build();
        state.setCardPlayed(true);
        assertEquals(List.of(), kinds(state));
    }

    @Test
    void activePlayerMustNotHavePassedOrHaveAnEmptyHand() {
        var passed = Given.state().hand(0, unit(1, 1)).passed(0).turnOf(0).build();
        assertEquals(List.of(Kind.FLOW), kinds(passed));
        var empty = Given.state().hand(1, unit(1, 1)).turnOf(0).build();
        assertEquals(List.of(Kind.FLOW), kinds(empty));
    }

    @Test
    void resultExistsExactlyWhenTheMatchIsOver() {
        var state = Given.state().hand(0, unit(1, 1)).turnOf(0).build();
        state.setResult(Outcome.DRAW);
        assertEquals(List.of(Kind.FLOW), kinds(state));
        state.setPhase(Phase.MATCH_OVER);
        assertEquals(List.of(), kinds(state));
    }

    @Test
    void finishedMulliganPlayerMustNotBeActive() {
        var state = Given.state().hand(0, unit(1, 1)).mulliganOf(0, 1).build();
        state.setMulliganDone(0, true);
        assertEquals(List.of(Kind.FLOW), kinds(state));
    }

    @Test
    void zoneBookkeepingIsCheckedViaTheStateApi() {
        // the low-level API cannot put one instance into two zones; moving keeps membership exact
        var state = Given.state().hand(0, unit(1, 1), unit(2, 2)).turnOf(0).build();
        state.moveCard(1, 1, Zone.GRAVEYARD);
        assertEquals(List.of(), kinds(state));
        assertTrue(InvariantChecker.check(state).isEmpty());
    }
}
