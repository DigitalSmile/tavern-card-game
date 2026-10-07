package io.github.digitalsmile.gwent.app.match.menu;

import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.Theme;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Widget;
import dev.goldberry.widgets.Controls;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.screen.MatchScreen;
import io.github.digitalsmile.gwent.app.settings.Settings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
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
        var sheets = new ArrayList<Stylesheet>(Controls.stylesheets(Theme.NORD_DARK));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, MatchScreen.class, "match.css"));
        session = Offscreen.of(1280, 720).stylesheets(sheets).session(panel);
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
