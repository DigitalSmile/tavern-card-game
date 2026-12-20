package io.github.digitalsmile.tavern.app.match.menu;

import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Widget;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.fixture.UiSession;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.settings.Settings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The match menu's way back to the main menu (ADR 0076).
class MatchMenuTest {

    private Session session;

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
    }

    private void show(Widget panel) {
        session = UiSession.open(1280, 720, panel);
        session.frame();
    }

    @Test
    void theMainMenuAndExitAreOfferedWhenThereAreSuch() {
        var left = new AtomicInteger();
        var exited = new AtomicInteger();
        var actions = new MatchMenu.Actions(() -> {
        }, _ -> {
        }, _ -> {
        }, _ -> {
        }, () -> {
        }, Optional.of(left::incrementAndGet), Optional.of(exited::incrementAndGet));
        show(MatchMenu.panel(Settings.DEFAULT, Texts.english(), actions, true, true));
        session.click(session.byId(MatchMenu.LEAVE).orElseThrow());
        assertEquals(1, left.get());
        session.click(session.byId(MatchMenu.EXIT).orElseThrow());
        assertEquals(1, exited.get(), "Exit quits the game");
    }

    @Test
    void resumeClosesAndConcedeAsksOnceMore() {
        var toggled = new AtomicInteger();
        var asked = new AtomicInteger();
        var conceded = new AtomicInteger();
        var cancelled = new AtomicInteger();
        var concession = new MatchMenu.Concession(asked::incrementAndGet, conceded::incrementAndGet,
                cancelled::incrementAndGet, false);
        var actions = new MatchMenu.Actions(toggled::incrementAndGet, _ -> {
        }, _ -> {
        }, _ -> {
        }, () -> {
        }, Optional.empty(), Optional.empty(), Optional.of(concession));
        show(MatchMenu.panel(Settings.DEFAULT, Texts.english(), actions, true, true));
        session.click(session.byId(MatchMenu.RESUME).orElseThrow());
        assertEquals(1, toggled.get(), "Resume closes the menu");
        session.click(session.byId(MatchMenu.CONCEDE).orElseThrow());
        assertEquals(1, asked.get());
        assertEquals(0, conceded.get(), "not before the question");
        assertTrue(session.byId(MatchMenu.CONCEDE_QUESTION).isEmpty());
        session.close();
        var asking = new MatchMenu.Actions(toggled::incrementAndGet, _ -> {
        }, _ -> {
        }, _ -> {
        }, () -> {
        }, Optional.empty(), Optional.empty(), Optional.of(new MatchMenu.Concession(asked::incrementAndGet,
                conceded::incrementAndGet, cancelled::incrementAndGet, true)));
        show(MatchMenu.panel(Settings.DEFAULT, Texts.english(), asking, true, true));
        assertTrue(session.byId(MatchMenu.CONCEDE).isEmpty());
        assertEquals("Concede the match? It counts as a defeat.", ((Text) session.byId(MatchMenu.CONCEDE_QUESTION).orElseThrow().widget()).content());
        session.click(session.byId(MatchMenu.CONCEDE_CANCEL).orElseThrow());
        assertEquals(1, cancelled.get());
        session.click(session.byId(MatchMenu.CONCEDE_CONFIRM).orElseThrow());
        assertEquals(1, conceded.get());
    }

    @Test
    void aMatchWithoutAMainMenuHasNoWayBack() {
        var actions = new MatchMenu.Actions(() -> {
        }, _ -> {
        }, _ -> {
        }, _ -> {
        }, () -> {
        });
        show(MatchMenu.panel(Settings.DEFAULT, Texts.english(), actions, true, true));
        assertTrue(session.byId(MatchMenu.LEAVE).isEmpty());
        assertTrue(session.byId(MatchMenu.EXIT).isEmpty());
        assertTrue(session.byId(MatchMenu.NEW_MATCH).isPresent());
    }
}
