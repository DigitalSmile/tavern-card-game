package io.github.digitalsmile.tavern.app.match.input;

import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.app.match.input.ClickMeaning.Clear;
import io.github.digitalsmile.tavern.app.match.input.ClickMeaning.Nothing;
import io.github.digitalsmile.tavern.app.match.input.ClickMeaning.Select;
import io.github.digitalsmile.tavern.app.match.input.ClickMeaning.Submit;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class BoardInputTest {

    private static final int HUMAN = MatchSession.HUMAN;
    private static final OptionalInt NONE = OptionalInt.empty();

    @Test
    void theMulliganSwapsAClickedHandCard() {
        var session = MatchFixture.vanilla(31);
        MatchFixture.advance(session, legal -> legal.contains(new EndMulligan()), 31);
        var legal = session.legalActions();
        int card = session.snapshot().cards(HUMAN, Zone.HAND)[0];
        assertEquals(new Submit(new Mulligan(card)),
                BoardInput.click(session.snapshot(), HUMAN, legal, NONE, new Target.OnCard(card)));
        assertInstanceOf(Nothing.class, BoardInput.click(session.snapshot(), HUMAN, legal, NONE, new Target.Elsewhere()));
        assertTrue(BoardInput.marks(session.snapshot(), HUMAN, legal, NONE).contains(card));
    }

    @Test
    void aUnitIsPickedUpAndPlayedAtTheNearestLegalSlot() {
        var session = MatchFixture.vanilla(32);
        MatchFixture.advance(session, legal -> legal.stream().anyMatch(a -> a instanceof PlayCard), 32);
        var state = session.snapshot();
        var legal = session.legalActions();
        int card = state.cards(HUMAN, Zone.HAND)[0];
        assertEquals(new Select(card), BoardInput.click(state, HUMAN, legal, NONE, new Target.OnCard(card)));
        var picked = OptionalInt.of(card);
        assertEquals(new Clear(), BoardInput.click(state, HUMAN, legal, picked, new Target.OnCard(card)));
        assertEquals(new Clear(), BoardInput.click(state, HUMAN, legal, picked, new Target.Elsewhere()));
        int size = state.zoneSize(HUMAN, Zone.MELEE);
        var intent = BoardInput.click(state, HUMAN, legal, picked, new Target.OnLane(Lane.PLAYER_MELEE, 99));
        assertEquals(new Submit(new PlayCard(card, Row.MELEE, size)), intent, "past the end goes to the end");
        assertTrue(BoardInput.marks(state, HUMAN, legal, picked).isEmpty());
        assertTrue(BoardInput.marks(state, HUMAN, legal, NONE).contains(card));
    }

    @Test
    void nothingHappensOnTheOpponentsMove() {
        var session = MatchFixture.vanilla(33);
        while (!session.aiToAct()) {
            session.play(session.legalActions().getLast());
        }
        var legal = session.legalActions();
        assertInstanceOf(Nothing.class, BoardInput.click(session.snapshot(), HUMAN, legal, NONE, new Target.Elsewhere()));
        assertTrue(BoardInput.marks(session.snapshot(), HUMAN, legal, NONE).isEmpty());
    }

    @Test
    void aTargetOnTheTableIsChosenByClickingIt() {
        var real = MatchFixture.playedState(34, (_, legal) -> legal.stream().anyMatch(a -> a instanceof PlayCard));
        int target = real.cards(HUMAN, Zone.HAND)[1];
        int other = real.cards(HUMAN, Zone.HAND)[2];
        real.setPendingChoice(new PendingChoice(HUMAN, List.of(target, PendingChoice.DECLINE), target, 0, Zone.HAND, HUMAN));
        var state = MatchFixture.seen(real);
        List<Action> legal = List.of(new Choose(List.of(target)), new Choose(List.of(PendingChoice.DECLINE)));
        assertEquals(new Submit(new Choose(List.of(target))),
                BoardInput.click(state, HUMAN, legal, NONE, new Target.OnCard(target)));
        assertInstanceOf(Nothing.class, BoardInput.click(state, HUMAN, legal, NONE, new Target.OnCard(other)));
        assertEquals(Set.of(target), BoardInput.marks(state, HUMAN, legal, NONE), "skip is not on the table");
    }

    @Test
    void aSpecialIsPlayedByAClickOnTheBoard() {
        var session = MatchFixture.starter(35);
        assertTrue(MatchFixture.advance(session, legal -> legal.stream().anyMatch(a -> a instanceof PlaySpecial), 35));
        var legal = session.legalActions();
        int special = legal.stream().filter(a -> a instanceof PlaySpecial).map(a -> ((PlaySpecial) a).instanceId())
                .findFirst().orElseThrow();
        var state = session.snapshot();
        assertEquals(new Select(special), BoardInput.click(state, HUMAN, legal, NONE, new Target.OnCard(special)));
        var picked = OptionalInt.of(special);
        assertEquals(new Submit(new PlaySpecial(special)), BoardInput.click(state, HUMAN, legal, picked, new Target.Elsewhere()));
        assertEquals(new Submit(new PlaySpecial(special)), BoardInput.click(state, HUMAN, legal, picked, new Target.OnCard(special)));
    }

    @Test
    void anOrderIsUsedByClickingItsCard() {
        var session = MatchFixture.starter(36);
        assertTrue(MatchFixture.advance(session, legal -> legal.stream().anyMatch(a -> a instanceof UseOrder u
                && session.snapshot().zoneOf(u.instanceId()).isRow()), 36));
        var legal = session.legalActions();
        int card = legal.stream().filter(a -> a instanceof UseOrder u && session.snapshot().zoneOf(u.instanceId()).isRow())
                .map(a -> ((UseOrder) a).instanceId()).findFirst().orElseThrow();
        assertEquals(new Submit(new UseOrder(card)),
                BoardInput.click(session.snapshot(), HUMAN, legal, NONE, new Target.OnCard(card)));
        assertTrue(BoardInput.marks(session.snapshot(), HUMAN, legal, NONE).contains(card));
    }

    @Test
    void theLeaderAbilityIsUsedByClickingTheLeader() {
        var session = MatchFixture.starter(37);
        assertTrue(MatchFixture.advance(session, legal -> legal.contains(new UseLeader()), 37));
        var state = session.snapshot();
        var legal = session.legalActions();
        int leader = state.leaderInstance(HUMAN);
        assertEquals(new Submit(new UseLeader()), BoardInput.click(state, HUMAN, legal, NONE, new Target.OnCard(leader)));
        assertTrue(BoardInput.marks(state, HUMAN, legal, NONE).contains(leader));
        assertInstanceOf(Nothing.class, BoardInput.click(state, HUMAN, legal, NONE,
                new Target.OnCard(state.leaderInstance(MatchSession.AI))), "the opponent's leader does nothing");
    }

    @Test
    void aRowQuestionIsAnsweredByClickingTheRowOrACardOnIt() {
        var real = MatchFixture.playedState(38, (_, legal) -> legal.stream().anyMatch(a -> a instanceof PlayCard));
        int source = real.cards(HUMAN, Zone.HAND)[0];
        var enemyMelee = new RowRef(MatchSession.AI, Row.MELEE).code();
        var yourRanged = new RowRef(HUMAN, Row.RANGED).code();
        real.setPendingChoice(new PendingChoice(HUMAN, List.of(enemyMelee, yourRanged, PendingChoice.DECLINE), source, 0,
                Zone.HAND, HUMAN, 1, List.of(), ChoiceKind.ROW));
        var state = MatchFixture.seen(real);
        List<Action> legal = List.of(new Choose(List.of(enemyMelee)), new Choose(List.of(yourRanged)),
                new Choose(List.of(PendingChoice.DECLINE)));
        assertEquals(Set.of(Lane.OPPONENT_MELEE, Lane.PLAYER_RANGED), BoardInput.rows(state, HUMAN, legal));
        assertEquals(new Submit(new Choose(List.of(enemyMelee))),
                BoardInput.click(state, HUMAN, legal, NONE, new Target.OnLane(Lane.OPPONENT_MELEE, 0)));
        assertEquals(new Submit(new Choose(List.of(yourRanged))),
                BoardInput.click(state, HUMAN, legal, NONE, new Target.OnLane(Lane.PLAYER_RANGED, 3)));
        assertInstanceOf(Nothing.class, BoardInput.click(state, HUMAN, legal, NONE, new Target.OnLane(Lane.PLAYER_MELEE, 0)),
                "a row the question does not accept");
        assertInstanceOf(Nothing.class, BoardInput.click(state, HUMAN, legal, NONE, new Target.Elsewhere()));
        int onRow = real.cards(MatchSession.AI, Zone.MELEE).length > 0 ? real.cards(MatchSession.AI, Zone.MELEE)[0] : -1;
        if (onRow >= 0) {
            assertEquals(new Submit(new Choose(List.of(enemyMelee))),
                    BoardInput.click(state, HUMAN, legal, NONE, new Target.OnCard(onRow)), "a card on the row is the row");
        }
        assertTrue(BoardInput.marks(state, HUMAN, legal, NONE).isEmpty(), "no card is marked for a row question");
    }

    @Test
    void aPlacementRowIsTheRowOfEitherSide() {
        var real = MatchFixture.playedState(39, (_, legal) -> legal.stream().anyMatch(a -> a instanceof PlayCard));
        int source = real.cards(HUMAN, Zone.HAND)[0];
        real.setPendingChoice(new PendingChoice(HUMAN, List.of(Row.MELEE.ordinal(), Row.RANGED.ordinal()), source,
                PendingChoice.PLACE_ROW, Zone.HAND, HUMAN, 1, List.of(), ChoiceKind.ROW));
        var state = MatchFixture.seen(real);
        List<Action> legal = List.of(new Choose(List.of(Row.RANGED.ordinal())));
        assertEquals(Set.of(Lane.PLAYER_RANGED, Lane.OPPONENT_RANGED), BoardInput.rows(state, HUMAN, legal),
                "the rules pick the side: either side's ranged row says ranged");
        assertEquals(new Submit(new Choose(List.of(Row.RANGED.ordinal()))),
                BoardInput.click(state, HUMAN, legal, NONE, new Target.OnLane(Lane.PLAYER_RANGED, 0)));
        assertTrue(BoardInput.rows(state, MatchSession.AI, legal).isEmpty(), "not the viewer's question");
    }
}
