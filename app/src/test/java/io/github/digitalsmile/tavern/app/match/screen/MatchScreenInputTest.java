package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.input.key.Key;
import dev.goldberry.input.key.Mod;
import dev.goldberry.input.key.Modifiers;
import dev.goldberry.render.Cursor;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.scene.Gap;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The pointer and the keys on the match screen: a hand card hovered, grabbed, dragged and
/// clicked onto a row, put back by a right click or Esc, and the keys that open and close the
/// menu and the panels.
@Tag("data")
class MatchScreenInputTest extends MatchScreenTestBase {

    @Test
    void aHoveredHandCardStaysZoomedWhileThePointerMovesOnIt() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        var hand = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND);
        int card = hand[hand.length / 2];
        var at = cardScreen(card);
        var router = session.router();
        router.pointerMoved(at[0], at[1]);
        session.advance(Duration.ofMillis(800));
        draw();
        assertEquals(OptionalInt.of(card), state.scene().hovered());
        // Every move goes through SceneInput's capture phase, which clears the hover first (ADR 0084).
        // The pointer wanders over the zoomed card, up past the top of its slot at rest.
        for (int step = 0; step < 240; step++) {
            float dx = (float) (Math.sin(step / 9.0) * 45);
            float dy = (float) (Math.cos(step / 7.0) * 60 - 20);
            router.pointerMoved(at[0] + dx, at[1] + dy);
            session.advance(Duration.ofMillis(16));
            draw();
            assertEquals(OptionalInt.of(card), state.scene().hovered(), "still hovered at step " + step);
        }
    }

    @Test
    void aZoomedHandCardStaysStillWhileAFastPointerMovesOnIt() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        var hand = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND);
        int card = hand[hand.length / 2];
        var at = cardScreen(card);
        var router = session.router();
        router.pointerMoved(at[0], at[1]);
        session.advance(Duration.ofMillis(1500));
        var zoomed = drawn(card);
        // A mouse reports far more often than frames come (here 8 moves a frame, 2 ms apart), and every
        // move clears the hover in SceneInput's capture phase before picking (ADR 0084). Picking must
        // not move the cards: the zoomed card stays where it is drawn, zoomed (ADR 0085).
        for (int frame = 0; frame < 30; frame++) {
            for (int move = 0; move < 8; move++) {
                int step = frame * 8 + move;
                router.pointerMoved(at[0] + (float) Math.sin(step / 9.0) * 30, at[1] + (float) Math.cos(step / 7.0) * 30);
                session.advance(Duration.ofMillis(2));
            }
            assertEquals(OptionalInt.of(card), state.scene().hovered());
            assertTrue(drawn(card).near(zoomed, 1e-3f), "still zoomed at frame " + frame + ": " + drawn(card));
        }
    }

    @Test
    void thePointerGrabsAPlayableHandCardAndHoldsAPickedUpOne() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        var router = session.router();
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var at = cardScreen(card);
        router.pointerMoved(at[0], at[1]);
        session.advance(Duration.ofMillis(800));
        draw();
        router.pointerMoved(at[0] + 1, at[1]);
        session.frame();
        assertEquals(BoardCursor.GRAB, state.cursor());
        assertEquals(Cursor.GRAB, router.cursor(), "through the stage's class to the box under the pointer");
        // Picked up by a click (ADR 0122), the card is held: the pointer holds it.
        router.pointerPressed(at[0] + 1, at[1], PointerEvent.Button.PRIMARY, 1);
        router.pointerReleased(at[0] + 1, at[1], PointerEvent.Button.PRIMARY, 1);
        session.frame();
        assertEquals(OptionalInt.of(card), state.controller().selected());
        var melee = laneScreen(Lane.PLAYER_MELEE);
        router.pointerMoved(melee[0], melee[1]);
        session.frame();
        router.pointerMoved(melee[0] + 1, melee[1]);
        assertEquals(BoardCursor.GRABBING, state.cursor());
        assertEquals(Cursor.GRABBING, router.cursor());
    }

    @Test
    void aDraggedCardClosesTheHandOnceItIsLifted() {
        // given: the pointer on a playable hand card, an open hand
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        var router = session.router();
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var at = cardScreen(card);
        router.pointerMoved(at[0], at[1]);
        session.advance(Duration.ofMillis(800));
        draw();
        router.pointerMoved(at[0] + 1, at[1]);
        session.frame();
        assertEquals(Cursor.GRAB, router.cursor());
        // when: pressed and dragged towards the rows, a frame painted while the pointer is held
        var melee = laneScreen(Lane.PLAYER_MELEE);
        router.pointerPressed(at[0] + 1, at[1], PointerEvent.Button.PRIMARY, 1);
        router.pointerMoved((at[0] + melee[0]) / 2, (at[1] + melee[1]) / 2);
        session.frame();
        router.pointerMoved(melee[0], melee[1]);
        session.frame();
        // then: the box holding the pointer turned to grabbing, and the drag follows it (GB-033, ADR 0164)
        assertEquals(OptionalInt.of(card), state.scene().dragged());
        assertEquals(BoardCursor.GRABBING, state.cursor());
        assertEquals(Cursor.GRABBING, router.cursor());
    }

    @Test
    void aCardIsDraggedOntoARowAndADragOffTheRowsPutsItBack() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        var router = session.router();
        int first = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var from = cardScreen(first);
        var melee = laneScreen(Lane.PLAYER_MELEE);

        router.pointerPressed(from[0], from[1], PointerEvent.Button.PRIMARY, 1);
        router.pointerMoved((from[0] + melee[0]) / 2, (from[1] + melee[1]) / 2);
        router.pointerMoved(melee[0], melee[1]);
        assertEquals(OptionalInt.of(first), state.scene().dragged(), "it follows the pointer");
        assertTrue(state.scene().gap().isPresent(), "the row opens where it would land");
        assertEquals(OptionalInt.of(first), state.controller().selected());
        router.pointerReleased(melee[0], melee[1], PointerEvent.Button.PRIMARY, 1);
        assertEquals(Zone.MELEE, match.snapshot().zoneOf(first), "dropped on the row: played");
        assertTrue(state.scene().dragged().isEmpty());
        assertTrue(state.scene().gap().isEmpty());
        settle();
        answerTheAi();

        int second = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var at = cardScreen(second);
        router.pointerPressed(at[0], at[1], PointerEvent.Button.PRIMARY, 1);
        router.pointerMoved(at[0] + 40, at[1] - 20);
        assertEquals(OptionalInt.of(second), state.scene().dragged());
        router.pointerReleased(at[0] + 40, at[1] - 20, PointerEvent.Button.PRIMARY, 1);
        assertEquals(Zone.HAND, match.snapshot().zoneOf(second), "let go over the hand: put back");
        assertTrue(state.controller().selected().isEmpty(), "and the click that ended the drag did nothing");
    }

    @Test
    void aUnitPickedUpByAClickOpensAGapOverARowAndGoesIntoItBetweenTheCards() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        var router = session.router();
        int first = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        clickOnCard(first);
        assertEquals(OptionalInt.of(first), state.controller().selected());
        var melee = laneScreen(Lane.PLAYER_MELEE);
        router.pointerMoved(melee[0], melee[1]);
        router.pointerMoved(melee[0] + 2, melee[1]);
        draw();
        var opened = state.scene().gap().orElseThrow(() -> new AssertionError("the row opens for it"));
        assertEquals(Lane.PLAYER_MELEE, opened.lane());
        session.click(melee[0] + 2, melee[1]);
        assertEquals(Zone.MELEE, match.snapshot().zoneOf(first));
        assertEquals(opened.index(), match.snapshot().indexOf(first), "into the gap");
        assertTrue(state.scene().gap().isEmpty(), "closed once it is played");
        settle();
        answerTheAi();

        // Left of the card on the row: the gap opens before it, and the click puts the unit there.
        int second = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        clickOnCard(second);
        var placed = drawn(first).transformPoint(Vec3.ZERO);
        var left = state.scene().camera().screen(placed.plus(new Vec3(-0.5f, 0, 0)), ASPECT);
        router.pointerMoved(left.x() * WIDTH, left.y() * HEIGHT);
        router.pointerMoved(left.x() * WIDTH + 1, left.y() * HEIGHT);
        draw();
        int before = match.snapshot().indexOf(first);
        assertEquals(Optional.of(new Gap(Lane.PLAYER_MELEE, before)), state.scene().gap(), "just before the card");
        session.click(left.x() * WIDTH + 1, left.y() * HEIGHT);
        assertEquals(Zone.MELEE, match.snapshot().zoneOf(second));
        assertEquals(before, match.snapshot().indexOf(second), "between the cards: where the first was");
        assertEquals(before + 1, match.snapshot().indexOf(first), "which moved aside");
    }

    @Test
    void aRightClickOrEscPutsBackTheCardHeldBeforeItReachesTheTable() {
        var match = state.controller().session();
        answerTheAi();
        session.click(button("Done"));
        settle();
        answerTheAi();
        var router = session.router();
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        clickOnCard(card);
        var melee = laneScreen(Lane.PLAYER_MELEE);
        router.pointerMoved(melee[0], melee[1]);
        router.pointerMoved(melee[0] + 2, melee[1]);
        draw();
        assertTrue(state.scene().gap().isPresent());
        router.pointerPressed(melee[0] + 2, melee[1], PointerEvent.Button.SECONDARY, 1);
        router.pointerReleased(melee[0] + 2, melee[1], PointerEvent.Button.SECONDARY, 1);
        draw();
        assertTrue(state.controller().selected().isEmpty(), "a right click puts it back");
        assertTrue(state.controller().inspection().isEmpty(), "rather than showing a card whole");
        assertTrue(state.scene().gap().isEmpty(), "the row closes");
        assertEquals(Zone.HAND, match.snapshot().zoneOf(card));

        // Dragged, then Esc: back in the hand, and letting go of the button does nothing more.
        var from = cardScreen(card);
        router.pointerPressed(from[0], from[1], PointerEvent.Button.PRIMARY, 1);
        router.pointerMoved((from[0] + melee[0]) / 2, (from[1] + melee[1]) / 2);
        router.pointerMoved(melee[0], melee[1]);
        assertEquals(OptionalInt.of(card), state.scene().dragged());
        session.key(Key.ESCAPE).frame();
        assertTrue(state.scene().dragged().isEmpty(), "Esc puts the dragged card back");
        assertTrue(state.scene().gap().isEmpty());
        assertTrue(state.controller().selected().isEmpty());
        assertFalse(state.menuOpen(), "and does not open the menu");
        router.pointerReleased(melee[0], melee[1], PointerEvent.Button.PRIMARY, 1);
        draw();
        assertEquals(Zone.HAND, match.snapshot().zoneOf(card), "the release over the row plays nothing");
    }

    @Test
    void escapeOpensAndClosesTheMenuAndClosesTheTopmostPanel() {
        answerTheAi();
        session.key(Key.H).frame();
        assertTrue(session.byId(PickView.SHOW).isPresent(), "H hides the picker");
        session.key(Key.ESCAPE).frame();
        assertTrue(state.menuOpen(), "Esc with nothing open: the menu");
        session.key(Key.SPACE).key(Key.G).frame();
        assertTrue(session.byId(BrowseView.SCRIM).isEmpty(), "behind the menu the other keys do nothing");
        session.key(Key.ESCAPE).frame();
        assertFalse(state.menuOpen(), "and Esc closes it");

        var match = state.controller().session();
        int card = match.snapshot().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var at = cardScreen(card);
        session.router().pointerPressed(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.router().pointerReleased(at[0], at[1], PointerEvent.Button.SECONDARY, 1);
        session.frame();
        assertTrue(session.byId(InspectView.SCRIM).isPresent());
        session.key(Key.G).frame();
        assertTrue(session.byId(BrowseView.SCRIM).isEmpty(), "no browser over the inspect view");
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(InspectView.SCRIM).isEmpty(), "Esc closes the inspect view");
        assertFalse(state.menuOpen(), "and only that");

        session.key(Key.G).frame();
        assertTrue(session.byId(BrowseView.SCRIM).isPresent(), "G: your graveyard");
        session.key(Key.ESCAPE).frame();
        assertTrue(session.byId(BrowseView.SCRIM).isEmpty(), "Esc closes the browser");
        assertFalse(state.menuOpen());
        session.key(Key.G, Modifiers.of(Mod.SHIFT)).frame();
        assertTrue(session.byId(BrowseView.SCRIM).isPresent(), "Shift+G: the opponent's");
        session.key(Key.G, Modifiers.of(Mod.SHIFT)).frame();
        assertTrue(session.byId(BrowseView.SCRIM).isEmpty(), "and again closes it");
        session.key(Key.H).frame();
        assertTrue(session.byId(PickView.PANEL).isPresent(), "H brings the picker back");
    }

    @Test
    void aKeyHeldDownFiresOnce() {
        // The window's keys ignore a held key's auto-repeats (GB-022 fixed, ADR 0108): Esc held for a
        // while opens the menu and leaves it open; G held opens the graveyard once.
        answerTheAi();
        session.hold(Key.ESCAPE, 5).frame();
        assertTrue(state.menuOpen(), "Esc held: the menu opened once and stayed");
        session.hold(Key.ESCAPE, 3).frame();
        assertFalse(state.menuOpen(), "held again: closed once");
        session.hold(Key.G, 4).frame();
        assertTrue(session.byId(BrowseView.SCRIM).isPresent(), "G held: the browser once");
    }
}
