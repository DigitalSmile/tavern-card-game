package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.input.key.Key;
import dev.goldberry.input.key.Modifiers;
import dev.goldberry.widget.semantics.Role;
import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.app.match.menu.MatchMenu;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.sign.SignArrangement;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The match screen through a match: the opening deal, a round played with clicks, the coin and
/// the keys that end a mulligan, a turn or pass, and the result.
@Tag("data")
class MatchScreenTurnTest extends MatchScreenTestBase {

    @Test
    void theSceneAndTheNumbersFillTheWindow() {
        for (var id : List.of(MatchScreen.ROOT, MatchScreen.CANVAS, MatchScreen.LABELS, MatchScreen.TAGS,
                MatchScreen.SIGNS)) {
            var region = region(id);
            assertEquals(WIDTH, region.width(), id);
            assertEquals(HEIGHT, region.height(), id);
        }
        assertTrue(session.byId(MatchHud.INFO).isPresent());
        assertEquals(state.controller().table().cards().size(), state.scene().cards().size());
    }

    @Test
    void theOpeningDealsFromTheDecksAndLeavesTheBoardOfTheState() {
        var match = state.controller().session().snapshot();
        assertEquals(state.controller().table().board(), state.board());
        var piles = state.scene().piles();
        assertEquals(4, piles.size());
        assertEquals(match.zoneSize(MatchSession.HUMAN, Zone.DECK), piles.get(Pile.PLAYER_DECK).count());
        assertEquals(match.zoneSize(MatchSession.AI, Zone.DECK), piles.get(Pile.OPPONENT_DECK).count());
        assertEquals(Optional.of(TableSide.of(match.activePlayer(), MatchSession.HUMAN)), state.board().turn());
        assertTrue(state.scene().cards().stream().anyMatch(card -> card.key() == match.leaderInstance(MatchSession.HUMAN)),
                "the leaders are on the board");
    }

    @Test
    void theResultScreenWaitsForTheLastActionAndOffersANewMatch() {
        var match = state.controller().session();
        for (int i = 0; i < 60 && !match.isOver(); i++) {
            answerTheAi();
            if (match.isOver() || !match.humanToAct()) {
                continue;
            }
            if (match.snapshot().phase() == Phase.MULLIGAN) {
                session.click(button("Done"));
            } else {
                passOnTheCoin();
            }
            if (match.isOver()) {
                session.frame();
                assertTrue(state.busy(), "the last pass is being shown");
                assertTrue(session.byId(MatchHud.RESULT).isEmpty(), "the result waits for it");
            }
            settle();
        }
        answerTheAi();
        assertTrue(match.isOver());
        settle();
        assertTrue(session.byId(MatchHud.RESULT).isPresent());
        assertTrue(session.byId(MatchHud.BANNER).isPresent());
        var crowns = state.board().player().roundWins() + state.board().opponent().roundWins();
        assertEquals(match.snapshot().roundWins(0) + match.snapshot().roundWins(1), crowns, "every crown lit");
        session.click(session.byId(MatchHud.NEW_MATCH).orElseThrow());
        session.advance(Duration.ofMillis(5));
        assertTrue(state.busy(), "the new match opens with its deal");
        settle();
        assertFalse(state.controller().session().isOver());
        assertTrue(session.byId(MatchHud.RESULT).isEmpty());
    }

    @Test
    void aWholeRoundIsPlayedWithClicksAndTheCoin() throws IOException {
        var match = state.controller().session();
        answerTheAi();
        assertTrue(match.humanToAct());
        assertEquals(Phase.MULLIGAN, match.snapshot().phase());
        session.click(button("Done"));
        settle();
        answerTheAi();
        assertEquals(Phase.PLAYING, match.snapshot().phase());

        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        clickOnCard(card);
        assertEquals(OptionalInt.of(card), state.scene().selected(), "picked up");
        clickOnLane(Lane.PLAYER_MELEE);
        assertEquals(Zone.MELEE, match.snapshot().zoneOf(card), "played where it was dropped");
        assertTrue(state.busy(), "the play is being shown");
        assertTrue(state.scene().settledAt() > state.scene().now(), "the card is on its way");
        int other = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        clickOnCard(other);
        assertTrue(state.scene().selected().isEmpty(), "input waits for the animation");
        settle();
        assertFalse(state.busy());
        writeFrame("match-screen-turn.png");

        answerTheAi();
        passOnTheCoin();
        settle();
        answerTheAi();
        assertTrue(match.snapshot().round() >= 2 || match.isOver() || match.snapshot().hasPassed(MatchSession.HUMAN));
    }

    @Test
    void enterEndsTheMulliganAndSpaceHeldForASecondPasses() {
        var match = state.controller().session();
        answerTheAi();
        assertEquals(Phase.MULLIGAN, match.snapshot().phase());
        session.key(Key.ENTER);
        settle();
        answerTheAi();
        assertEquals(Phase.PLAYING, match.snapshot().phase(), "Enter: Done");
        assertTrue(match.humanToAct());
        var router = session.router();

        session.key(Key.SPACE);
        settle();
        assertFalse(match.snapshot().hasPassed(MatchSession.HUMAN), "a tap of Space does not pass");
        assertTrue(session.byId(PassRing.RING).isEmpty());

        router.keyPressed(Key.SPACE, Modifiers.NONE, false);
        session.advance(Duration.ofMillis(500));
        session.frame();
        assertTrue(session.byId(PassRing.RING).isPresent(), "the ring fills while it is held");
        router.keyPressed(Key.SPACE, Modifiers.NONE, true);
        router.keyReleased(Key.SPACE, Modifiers.NONE);
        session.advance(Duration.ofMillis(1000));
        session.frame();
        assertFalse(match.snapshot().hasPassed(MatchSession.HUMAN), "let go after half a second: no pass");
        assertTrue(session.byId(PassRing.RING).isEmpty(), "and the ring goes");

        // Over a focused button too: the scene hears Space before the button would press itself.
        session.focus(MatchMenu.BUTTON);
        router.keyPressed(Key.SPACE, Modifiers.NONE, false);
        session.advance(Duration.ofMillis(1100));
        session.frame();
        assertFalse(state.menuOpen(), "the focused Menu button was not pressed");
        assertTrue(match.snapshot().hasPassed(MatchSession.HUMAN) || match.snapshot().round() > 1, "held a second: pass");
        router.keyReleased(Key.SPACE, Modifiers.NONE);
        session.frame();
        assertTrue(session.byId(PassRing.RING).isEmpty());
    }

    @Test
    void onceACardIsPlayedATapOfSpaceEndsTheTurn() {
        // The starter decks' leaders have charges: after a play the turn waits for End turn.
        open(() -> MatchFixture.starter(61));
        var match = state.controller().session();
        answerTheAi();
        session.key(Key.ENTER);
        settle();
        answerTheAi();
        assertTrue(match.humanToAct());
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var from = cardScreen(card);
        var melee = laneScreen(Lane.PLAYER_MELEE);
        var router = session.router();
        router.pointerPressed(from[0], from[1], PointerEvent.Button.PRIMARY, 1);
        router.pointerMoved(melee[0], melee[1]);
        router.pointerReleased(melee[0], melee[1], PointerEvent.Button.PRIMARY, 1);
        settle();
        assertTrue(match.humanToAct(), "the leader is still to use: the turn waits for End turn");
        assertTrue(match.legalActions().contains(new EndTurn()));
        assertFalse(match.legalActions().contains(new Pass()), "no pass once a card is played");

        router.keyPressed(Key.SPACE, Modifiers.NONE, false);
        assertFalse(match.humanToAct(), "Space went down: the turn is over, no hold");
        assertTrue(session.byId(PassRing.RING).isEmpty(), "and no ring fills");
        router.keyReleased(Key.SPACE, Modifiers.NONE);
        settle();
        assertFalse(match.snapshot().hasPassed(MatchSession.HUMAN), "ending a turn is not a pass");
    }

    @Test
    void thePaintedCaptionEndsTheTurnAfterAPlayAndPassesWhenHeldOnTheNextTurn() {
        open(() -> MatchFixture.starter(61));
        var match = state.controller().session();
        answerTheAi();
        session.key(Key.ENTER);
        settle();
        answerTheAi();
        clickOnCard(match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0]);
        clickOnLane(Lane.PLAYER_MELEE);
        settle();
        assertTrue(match.legalActions().contains(new EndTurn()));

        // Inside the printed label, outside the coin and its ring.
        var beside = SignArrangement.coinAt().plus(new Vec3(SignArrangement.coinRadius() * CoinCaption.BESIDE, 0, 0));
        var anchor = state.scene().camera().screen(beside, ASPECT);
        float x = anchor.x() * WIDTH + 18;
        float y = anchor.y() * HEIGHT;
        assertFalse(SignArrangement.onCoin(state.scene().surface(x / WIDTH, y / HEIGHT, ASPECT).orElseThrow()));
        var router = session.router();
        router.pointerMoved(x, y);
        session.frame();
        assertEquals(BoardCursor.POINTER, state.cursor());
        session.click(x, y);
        assertFalse(match.humanToAct(), "clicking End turn hands play to the opponent");
        assertFalse(match.snapshot().hasPassed(MatchSession.HUMAN));

        settle();
        answerTheAi();
        assertTrue(match.legalActions().contains(new Pass()));
        session.click(x, y);
        assertTrue(match.humanToAct(), "a tap on Hold to pass keeps the turn");
        router.pointerPressed(x, y, PointerEvent.Button.PRIMARY, 1);
        session.advance(Duration.ofMillis(1100));
        router.pointerReleased(x, y, PointerEvent.Button.PRIMARY, 1);
        assertTrue(match.snapshot().hasPassed(MatchSession.HUMAN) || match.snapshot().round() > 1);
    }

    @Test
    void theCoinEndsTheMulliganOnAClickAndPassesWhenHeldAndThereIsNoCommandPanel() {
        var match = state.controller().session();
        answerTheAi();
        assertEquals(Phase.MULLIGAN, match.snapshot().phase());
        session.click(session.byId(PickView.HIDE).orElseThrow());
        session.frame();
        var coin = coinScreen();
        session.click(coin[0], coin[1]);
        settle();
        answerTheAi();
        assertEquals(Phase.PLAYING, match.snapshot().phase(), "a click on the coin: Done");
        assertTrue(match.humanToAct());
        assertTrue(session.byRole(Role.BUTTON, "Pass").isEmpty(), "no Pass button");
        assertTrue(session.byId(MatchScreen.COIN).isPresent() && session.byId(MatchScreen.ROWS).isPresent());

        session.click(coin[0], coin[1]);
        settle();
        assertFalse(match.snapshot().hasPassed(MatchSession.HUMAN), "a click does not pass");
        var router = session.router();
        router.pointerPressed(coin[0], coin[1], PointerEvent.Button.PRIMARY, 1);
        session.advance(Duration.ofMillis(400));
        session.frame();
        assertTrue(session.byId(PassRing.RING).isPresent(), "the ring fills while the coin is held");
        router.pointerReleased(coin[0], coin[1], PointerEvent.Button.PRIMARY, 1);
        session.advance(Duration.ofMillis(1000));
        session.frame();
        assertFalse(match.snapshot().hasPassed(MatchSession.HUMAN), "let go early: no pass");
        assertTrue(session.byId(PassRing.RING).isEmpty());
        passOnTheCoin();
        assertTrue(match.snapshot().hasPassed(MatchSession.HUMAN) || match.snapshot().round() > 1, "held: pass");
    }
}
