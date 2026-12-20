package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.input.key.Key;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.card.face.PortraitMarks;
import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.app.match.menu.MatchMenu;
import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The panels over the board: the mulligan's card picker, the graveyards' browser, a card shown
/// whole, a special picked up, and the message that says why a click did nothing.
@Tag("data")
class MatchScreenPanelsTest extends MatchScreenTestBase {

    @Test
    void theMulliganIsPlayedOnTheCardPicker() throws IOException {
        answerTheAi();
        var match = state.controller().session();
        assertEquals(Phase.MULLIGAN, match.snapshot().phase());
        assertTrue(session.byId(PickView.SCRIM).isPresent(), "the picker is up");
        var hand = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND);
        assertTrue(session.byId(PickView.cardId(hand.length - 1)).isPresent(), "the whole hand");
        writeFrame("pick-mulligan.png");
        int swapsLeft = match.snapshot().mulligansLeft(MatchSession.HUMAN);
        session.click(session.byId(PickView.cardId(0)).orElseThrow());
        assertEquals(swapsLeft - 1, match.snapshot().mulligansLeft(MatchSession.HUMAN), "the first card swapped");
        assertTrue(state.controller().pick().isPresent(), "still the mulligan");
        settle();
        session.click(session.byId(PickView.HIDE).orElseThrow());
        session.frame();
        assertTrue(session.byId(PickView.SCRIM).isEmpty(), "hidden to look at the board");
        session.click(session.byId(PickView.SHOW).orElseThrow());
        session.frame();
        assertTrue(session.byId(PickView.SCRIM).isPresent(), "and back");
        session.click(button("Done"));
        settle();
        answerTheAi();
        assertEquals(Phase.PLAYING, match.snapshot().phase());
        assertTrue(session.byId(PickView.SCRIM).isEmpty() && session.byId(PickView.SHOW).isEmpty(), "gone");
    }

    @Test
    void theBoardGoesOutOfFocusBehindThePickerAndComesBackWhenItIsHidden() {
        answerTheAi();
        session.advance(Duration.ofMillis(400));
        session.frame();
        assertEquals(1, state.scene().focus(), 1e-6, "blurred and dimmed behind the picker");
        session.click(session.byId(PickView.HIDE).orElseThrow());
        session.frame();
        session.advance(Duration.ofMillis(400));
        session.frame();
        assertEquals(0, state.scene().focus(), 1e-6, "sharp again with the picker hidden");
    }

    @Test
    void aClickOnAGraveyardOpensItsBrowserUntilClosed() {
        answerTheAi();
        session.click(session.byId(PickView.HIDE).orElseThrow());
        session.frame();
        var pile = state.scene().camera().screen(BoardLayout.pile(Pile.OPPONENT_GRAVEYARD).position(), ASPECT);
        session.router().pointerPressed(pile.x() * WIDTH, pile.y() * HEIGHT, PointerEvent.Button.PRIMARY, 1);
        session.router().pointerReleased(pile.x() * WIDTH, pile.y() * HEIGHT, PointerEvent.Button.PRIMARY, 1);
        session.frame();
        assertTrue(session.byId(BrowseView.SCRIM).isPresent(), "the opponent's graveyard, browsed");
        assertTrue(session.byId(BrowseView.cardId(0)).isEmpty(), "empty at the start");
        session.click(session.byId(BrowseView.CLOSE).orElseThrow());
        session.frame();
        assertTrue(session.byId(BrowseView.SCRIM).isEmpty());
    }

    @Test
    void aGraveyardWithCardsIsMarkedAndLightsUnderThePointer() {
        var match = state.controller().session();
        answerTheAi();
        session.key(Key.ENTER);
        settle();
        answerTheAi();
        assertTrue(state.scene().markedPiles().isEmpty(), "empty graveyards are not marked");
        // The first round played out through the screen, two cards and a pass, fills the graveyards.
        var router = session.router();
        int plays = 0;
        for (int i = 0; i < 80 && match.snapshot().round() < 2 && !match.isOver(); i++) {
            if (!state.busy() && match.humanToAct()) {
                if (plays < 2 && match.legalActions().stream().anyMatch(PlayCard.class::isInstance)) {
                    int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
                    var from = cardScreen(card);
                    var melee = laneScreen(Lane.PLAYER_MELEE);
                    router.pointerPressed(from[0], from[1], PointerEvent.Button.PRIMARY, 1);
                    router.pointerMoved(melee[0], melee[1]);
                    router.pointerReleased(melee[0], melee[1], PointerEvent.Button.PRIMARY, 1);
                    plays++;
                } else if (match.legalActions().stream().anyMatch(Pass.class::isInstance)) {
                    passOnTheCoin();
                } else {
                    session.key(Key.ENTER);
                }
            }
            answerTheAi();
            settle();
        }
        assertTrue(match.snapshot().round() >= 2, "a second round reached");
        // Its mulligan done, so that its picker no longer covers the board.
        for (int i = 0; i < 4 && match.snapshot().phase() == Phase.MULLIGAN; i++) {
            if (match.humanToAct()) {
                session.key(Key.ENTER);
            }
            settle();
            answerTheAi();
        }
        settle();
        assertTrue(state.scene().markedPiles().contains(Pile.PLAYER_GRAVEYARD), "a click opens it: marked (ADR 0163)");
        var pile = state.scene().camera().screen(BoardLayout.pile(Pile.PLAYER_GRAVEYARD).position(), ASPECT);
        for (int step = 0; step < 3; step++) {
            router.pointerMoved(pile.x() * WIDTH + step, pile.y() * HEIGHT);
            session.advance(Duration.ofMillis(2));
        }
        session.frame();
        assertEquals(Optional.of(Pile.PLAYER_GRAVEYARD), state.scene().hoveredPile(), "lit under the pointer");
        assertEquals(BoardCursor.POINTER, state.cursor(), "the pointer says a press acts");
        var middle = laneScreen(Lane.PLAYER_MELEE);
        router.pointerMoved(middle[0], middle[1] - 200);
        session.frame();
        assertTrue(state.scene().hoveredPile().isEmpty(), "and goes out off it");
    }

    @Test
    void afterARightClickALeftClickStillNeverShowsACardWhole() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        int leader = match.snapshot().leaderInstance(MatchSession.AI);
        var at = cardScreen(leader);
        session.router().pointerPressed(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.router().pointerReleased(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.frame();
        assertTrue(session.byId(InspectView.SCRIM).isPresent(), "a right click shows it");
        session.click(session.byId(InspectView.CLOSE).orElseThrow());
        session.frame();
        clickOnCard(leader);
        session.frame();
        assertTrue(session.byId(InspectView.SCRIM).isEmpty(), "a left click does not (ADR 0161)");
        assertTrue(state.controller().inspection().isEmpty());
    }

    @Test
    void aRightClickShowsACardWholeUntilClosed() {
        answerTheAi();
        session.click(session.byId(PickView.HIDE).orElseThrow());
        session.frame();
        portraits.clear();
        portraitMarks.clear();
        var match = state.controller().session();
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var at = cardScreen(card);
        session.router().pointerPressed(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.router().pointerReleased(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.frame();
        assertTrue(session.byId(InspectView.SCRIM).isPresent(), "shown whole");
        assertEquals(card, state.controller().inspection().orElseThrow().instanceId());
        assertEquals(List.of(match.snapshot().def(card).id()), portraits, "its portrait asked for once");
        assertEquals(List.of(new PortraitMarks(match.snapshot().power(card), OptionalInt.empty(), 0)), portraitMarks,
                "with its power now");
        assertEquals(Phase.MULLIGAN, match.snapshot().phase(), "and nothing played");
        session.click(session.byId(InspectView.CLOSE).orElseThrow());
        session.frame();
        assertTrue(session.byId(InspectView.SCRIM).isEmpty());
    }

    @Test
    void theMenuTheBrowserAndTheInspectViewCloseByTheCrossInTheirUpperRightCorner() {
        answerTheAi();
        session.click(session.byId(PickView.HIDE).orElseThrow());
        session.frame();
        session.click(session.byId(MatchMenu.BUTTON).orElseThrow());
        session.frame();
        assertInTheUpperRightCorner(MatchMenu.CLOSE, MatchMenu.PANEL);
        session.click(session.byId(MatchMenu.CLOSE).orElseThrow());
        session.frame();
        assertFalse(state.menuOpen());

        session.key(Key.G).frame();
        assertInTheUpperRightCorner(BrowseView.CLOSE, BrowseView.PANEL);
        session.click(session.byId(BrowseView.CLOSE).orElseThrow());
        session.frame();
        assertTrue(session.byId(BrowseView.SCRIM).isEmpty());

        var match = state.controller().session();
        var at = cardScreen(match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0]);
        session.router().pointerPressed(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.router().pointerReleased(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.frame();
        assertInTheUpperRightCorner(InspectView.CLOSE, InspectView.PANEL);
        session.click(session.byId(InspectView.CLOSE).orElseThrow());
        session.frame();
        assertTrue(session.byId(InspectView.SCRIM).isEmpty());
    }

    /// The cross `cross` lies in the upper right corner of `panel`, inside it (ADR 0088): its 10 px are
    /// measured from the panel's padding box, inside the 2 px border, and a pixel of rounding (GB-023
    /// fixed, ADR 0108).
    private void assertInTheUpperRightCorner(String cross, String panel) {
        var at = region(cross);
        var in = region(panel);
        assertTrue(at.left() >= in.left() && at.top() >= in.top() && at.left() + at.width() <= in.left() + in.width()
                && at.top() + at.height() <= in.top() + in.height(), cross + " " + at + " inside " + panel + " " + in);
        assertTrue(in.left() + in.width() - (at.left() + at.width()) <= 13, cross + " at the right: " + at + " in " + in);
        assertTrue(at.top() - in.top() <= 13, cross + " at the top: " + at + " in " + in);
        assertTrue(at.width() <= 40 && at.height() <= 40, cross + " small: " + at);
    }

    @Test
    void theMulligansPaneReadsOutTheCardThePointerIsOn() {
        answerTheAi();
        assertEquals(Phase.MULLIGAN, state.controller().session().snapshot().phase());
        assertEquals(cardName(0), paneName(), "the first card before the pointer comes");
        var router = session.router();
        var fourth = region(PickView.cardId(4));
        for (int step = 0; step < 4; step++) {
            router.pointerMoved(fourth.left() + 20 + step * 5, fourth.top() + 30 + step * 5);
            session.advance(Duration.ofMillis(2));
        }
        session.advance(Duration.ofMillis(16));
        session.frame();
        assertEquals(cardName(4), paneName(), "the card under the pointer");
        var gap = region(PickView.CARDS);
        router.pointerMoved(gap.left() + gap.width() / 2, gap.top() + gap.height() + 4);
        session.frame();
        assertEquals(cardName(4), paneName(), "kept while the pointer is off the cards");
        int swapped = state.controller().pick().orElseThrow().cards().get(4).instance();
        session.click(session.byId(PickView.cardId(4)).orElseThrow());
        settle();
        assertNotEquals(swapped, state.controller().pick().orElseThrow().cards().get(4).instance(), "swapped");
        assertEquals(cardName(4), paneName(), "the pane reads out the card in its place");
    }

    private String cardName(int index) {
        return ((Pressable) session.byId(PickView.cardId(index)).orElseThrow().widget()).name();
    }

    private String paneName() {
        return ((Text) session.byId(PickView.READ_NAME).orElseThrow().widget()).content();
    }

    @Test
    void aSpecialPickedUpStandsAtTheLeftUntilPutBack() {
        open(() -> MatchFixture.starter(61));
        var match = state.controller().session();
        answerTheAi();
        session.key(Key.ENTER);
        settle();
        answerTheAi();
        int special = match.legalActions().stream().filter(a -> a instanceof PlaySpecial)
                .mapToInt(a -> ((PlaySpecial) a).instanceId()).findFirst().orElseThrow();
        assertTrue(session.byId(FocusView.FOCUS).isEmpty());
        clickOnCard(special);
        session.frame();
        assertEquals(OptionalInt.of(special), state.controller().selected());
        var name = ((Text) session.byId(FocusView.NAME).orElseThrow().widget()).content();
        assertEquals(state.controller().lexicon().name(match.snapshot().def(special).id()), name);
        var plate = region(FocusView.FOCUS);
        assertTrue(plate.left() < WIDTH * 0.1 && plate.left() + plate.width() < WIDTH * 0.25, "at the left: " + plate);
        session.key(Key.ESCAPE);
        session.frame();
        assertTrue(session.byId(FocusView.FOCUS).isEmpty(), "put back: gone");
    }

    @Test
    void aPremiumCardShownWholePlaysItsStreamUnderItsFrameAndTheTableRests() {
        answerTheAi();
        session.click(session.byId(PickView.HIDE).orElseThrow());
        session.frame();
        var match = state.controller().session();
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var at = cardScreen(card);
        session.router().pointerPressed(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.router().pointerReleased(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        stops = 0;
        session.frame();
        assertEquals(List.of(match.snapshot().def(card).id()), inspected, "its inspect stream, once");
        assertTrue(state.inspectPlaying());
        assertTrue(session.byId(InspectView.VIDEO).isPresent(), "the video under the portrait's frame");
        assertTrue(stops > 0, "the table's videos rest behind the panel");
        session.click(session.byId(InspectView.CLOSE).orElseThrow());
        session.frame();
        assertEquals(1, inspectsEnded, "closing it stops the stream");
        assertFalse(state.inspectPlaying());
        assertTrue(session.byId(InspectView.VIDEO).isEmpty());
    }

    @Test
    void whyAClickDidNothingStandsLargeAtTheBottomMiddle() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        assertTrue(session.byId(MatchHud.MESSAGE).isEmpty());
        clickOnLane(Lane.PLAYER_MELEE);
        session.frame();
        var message = session.byId(MatchHud.MESSAGE).orElseThrow();
        var text = (Text) message.children().getFirst().widget();
        assertEquals("pick up a card from your hand first", text.content());
        var at = region(MatchHud.MESSAGE);
        assertTrue(at.top() > HEIGHT * 0.85, "at the bottom: " + at);
        assertEquals(WIDTH / 2.0, at.left() + at.width() / 2, 2, "centred");
        assertTrue(at.top() + at.height() <= HEIGHT, "inside the window");
        assertTrue(session.byId("match-hint").isEmpty(), "no controls hint at the bottom (ADR 0161)");
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        clickOnCard(card);
        assertEquals(OptionalInt.of(card), state.scene().selected(), "the message lets the pointer through");
    }
}
