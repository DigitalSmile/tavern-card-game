package io.github.digitalsmile.gwent.app.loading;

import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoadingScreenTest {

    private static final String MENU = "the-menu";

    private final PreloadTest.Waiting faces = new PreloadTest.Waiting();
    private final AtomicInteger menus = new AtomicInteger();
    private Session session;

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
    }

    private void open(PreloadPlan plan, Duration limit) {
        session = Offscreen.of(1280, 720).stylesheets(GwentStyle.stylesheets()).session(new LoadingScreen(
                () -> Preload.start(faces, plan), () -> {
            menus.incrementAndGet();
            return new Text("menu", Attributes.NONE.id(MENU));
        }, Texts.of(Language.ENGLISH), limit, Runnable::run));
        session.frame();
    }

    @Test
    void theMenuShowsOnceTheCardsAreMade() {
        open(new PreloadPlan(List.of(1L, 2L), List.of()), Duration.ofSeconds(20));
        assertTrue(session.byId(LoadingScreen.ROOT).isPresent(), "loading");
        assertTrue(session.byId(LoadingScreen.MARK).isPresent(), "the turning arc and the bar");
        assertTrue(session.byId(MENU).isEmpty());
        faces.loads.getFirst().complete(null);
        session.advance(Duration.ofMillis(100));
        session.frame();
        assertTrue(session.byId(MENU).isEmpty(), "one still on its way");
        faces.loads.get(1).complete(null);
        session.frame();
        assertTrue(session.byId(MENU).isPresent(), "all made: the menu");
        assertTrue(session.byId(LoadingScreen.ROOT).isEmpty());
        session.frame();
        assertEquals(1, menus.get(), "made once");
    }

    @Test
    void nothingToMakeGoesStraightToTheMenu() {
        open(PreloadPlan.NOTHING, Duration.ofSeconds(20));
        assertTrue(session.byId(MENU).isPresent());
    }

    @Test
    void aPreloadPastTheLimitIsLeftToGoOnBehindTheMenu() throws InterruptedException {
        open(new PreloadPlan(List.of(1L), List.of()), Duration.ofMillis(50));
        assertTrue(session.byId(MENU).isEmpty());
        Thread.sleep(300);
        session.frame();
        assertTrue(session.byId(MENU).isPresent(), "the limit passed: the menu");
    }
}
