package io.github.digitalsmile.gwent.app.match;

import io.github.digitalsmile.gwent.app.match.input.Target;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.rules.action.Action.EndMulligan;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchControllerTest {

    /// A controller whose human is to play a card in round 1.
    private static MatchController humanTurn(long seed) {
        var session = MatchFixture.vanilla(seed);
        assertTrue(MatchFixture.advance(session, legal -> legal.stream().anyMatch(a -> a instanceof PlayCard), seed));
        return MatchFixture.controller(session);
    }

    @Test
    void theAiTurnIsHandedOutOnceAndItsAnswerApplied() {
        var session = MatchFixture.vanilla(11);
        while (!session.aiToAct()) {
            session.play(session.legalActions().getLast());
        }
        var controller = MatchFixture.controller(session);
        var turn = controller.aiTurnIfDue().orElseThrow();
        assertTrue(controller.aiThinking());
        assertTrue(controller.aiTurnIfDue().isEmpty(), "one search at a time");
        long revision = session.revision();
        controller.aiAnswered(turn.revision(), turn.search().get());
        assertEquals(revision + 1, session.revision());
        assertFalse(controller.aiThinking());
    }

    @Test
    void aStaleAnswerIsDropped() {
        var session = MatchFixture.vanilla(12);
        while (!session.aiToAct()) {
            session.play(session.legalActions().getLast());
        }
        var controller = MatchFixture.controller(session);
        var turn = controller.aiTurnIfDue().orElseThrow();
        var action = turn.search().get();
        controller.aiAnswered(turn.revision() + 5, action);
        assertEquals(turn.revision(), session.revision(), "an answer for another revision changes nothing");
        assertTrue(controller.aiThinking());
    }

    @Test
    void theMulliganEndsFromItsButton() {
        var session = MatchFixture.vanilla(13);
        MatchFixture.advance(session, legal -> legal.contains(new EndMulligan()), 13);
        var controller = MatchFixture.controller(session);
        assertTrue(controller.status().commands().stream().anyMatch(c -> c.label().equals("Done")));
        controller.command(new EndMulligan());
        assertTrue(session.state().mulliganDone(MatchSession.HUMAN));
        assertTrue(controller.log().stream().noneMatch(String::isBlank));
    }

    @Test
    void aPickedUpCardIsPlayedOnTheClickedRow() {
        var controller = humanTurn(14);
        var state = controller.session().state();
        int card = state.cards(MatchSession.HUMAN, Zone.HAND)[0];
        int before = state.zoneSize(MatchSession.HUMAN, Zone.RANGED);
        controller.click(new Target.OnCard(card));
        assertEquals(OptionalInt.of(card), controller.selected());
        assertTrue(controller.status().prompt().startsWith("Click a row to play"), controller.status().prompt());
        controller.click(new Target.OnLane(Lane.PLAYER_RANGED, 0));
        assertEquals(Zone.RANGED, state.zoneOf(card));
        assertEquals(before + 1, state.zoneSize(MatchSession.HUMAN, Zone.RANGED));
        assertTrue(controller.selected().isEmpty());
        assertTrue(controller.log().stream().anyMatch(line -> line.startsWith("You play Card")), controller.log().toString());
    }

    @Test
    void aClickThatDoesNothingSaysWhy() {
        var controller = humanTurn(15);
        controller.click(new Target.OnLane(Lane.PLAYER_MELEE, 0));
        assertTrue(controller.status().message().orElseThrow().contains("pick up a card"));
        controller.click(new Target.Elsewhere());
        assertTrue(controller.status().message().isPresent());
    }

    @Test
    void theOpponentsTurnTakesNoClicks() {
        var session = MatchFixture.vanilla(16);
        while (!session.aiToAct()) {
            session.play(session.legalActions().getLast());
        }
        var controller = MatchFixture.controller(session);
        long revision = session.revision();
        controller.click(new Target.Elsewhere());
        controller.command(session.legalActions().getFirst());
        assertEquals(revision, session.revision());
        assertEquals("Wait for the opponent.", controller.status().message().orElseThrow());
    }

    @Test
    void marksFollowTheSelection() {
        var controller = humanTurn(17);
        var hand = List.of(controller.session().state().cards(MatchSession.HUMAN, Zone.HAND)[0]);
        assertTrue(controller.marks().containsAll(hand), "playable hand cards are marked");
        controller.click(new Target.OnCard(hand.getFirst()));
        assertTrue(controller.marks().isEmpty(), "with a card picked up, the rows take the click");
    }

    @Test
    void hoverReportsChangesOnly() {
        var controller = humanTurn(18);
        int card = controller.session().state().cards(MatchSession.HUMAN, Zone.HAND)[0];
        assertTrue(controller.hover(OptionalInt.of(card)));
        assertFalse(controller.hover(OptionalInt.of(card)));
        assertEquals("Card " + controller.session().state().def(card).id(), controller.status().hovered().getFirst());
        assertTrue(controller.hover(OptionalInt.empty()));
    }
}
