package io.github.digitalsmile.gwent.app.loading;

import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.progressbar.Progress;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.font.GameFace;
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
        session = Offscreen.of(1280, 720).stylesheets(GwentStyle.stylesheets())
                .fonts(GameFace.sources()).session(new LoadingScreen(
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
        assertTrue(session.byId("loading-mark").isEmpty(), "no turning arc (ADR 0134)");
        assertTrue(session.byId(MENU).isEmpty());
        assertEquals(0, ((Progress) session.byId(LoadingScreen.BAR).orElseThrow().widget()).value(), 1e-9);
        faces.loads.getFirst().complete(null);
        session.advance(Duration.ofMillis(250));
        session.frame();
        assertTrue(session.byId(MENU).isEmpty(), "one still on its way");
        // ADR 0128: the toolkit's bar and the count follow the preload.
        assertEquals(0.5, ((Progress) session.byId(LoadingScreen.BAR).orElseThrow().widget()).value(), 1e-9);
        assertTrue(((Text) session.byId(LoadingScreen.COUNT).orElseThrow().widget()).content().contains("1"),
                "the count");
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
        // the limit runs on the JDK's delayer: frames until its answer arrives, at most 5 s (ADR 0208)
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (session.byId(MENU).isEmpty() && System.nanoTime() < deadline) {
            Thread.sleep(20);
            session.frame();
        }
        assertTrue(session.byId(MENU).isPresent(), "the limit passed: the menu");
    }
}
