package io.github.digitalsmile.gwent.app.deck;

import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.art.MenuArt;
import io.github.digitalsmile.gwent.app.control.ControlProbe;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.font.GameFace;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A faction's decks one at a time (ADR 0189).
class DeckCarouselTest {

    private final List<Integer> shown = new ArrayList<>();
    private Session session;

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
    }

    private static List<DeckCarousel.Slide> slides() {
        return List.of(
                new DeckCarousel.Slide("deck-a", "Alpha", 1, "Leader A", Optional.of("1500"), Optional.empty()),
                new DeckCarousel.Slide("deck-b", "Beta", 2, "Leader B", Optional.empty(), Optional.of("free play")));
    }

    @Test
    void onlyTheDeckShownIsBuiltWithItsNameAndStrength() {
        session = Offscreen.of(600, 260).stylesheets(GwentStyle.stylesheets()).fonts(GameFace.sources())
                .session(DeckCarousel.of("decks", slides(), 0, shown::add, MenuArt.NONE));
        session.frame();
        assertTrue(session.byId("deck-a").isPresent());
        assertFalse(session.byId("deck-b").isPresent(), "one deck at a time");
        assertEquals("Alpha", ((Text) session.byId("deck-a-name").orElseThrow().widget()).content());
        assertEquals("1500", ((Text) session.byId("deck-a-badge").orElseThrow().widget()).content());
        ControlProbe.show(session, "decks", 1);
        assertEquals(List.of(1), shown, "the dot asks for its deck");
        assertEquals(List.of(), session.overruns());
    }

    @Test
    void theIndexStaysOnTheSlides() {
        var carousel = DeckCarousel.of("decks", slides(), 7, shown::add, MenuArt.NONE);
        assertEquals(1, carousel.index());
        assertTrue(carousel.loop(), "the arrows go round");
        assertEquals(0, DeckCarousel.of("none", List.of(), 3, shown::add, MenuArt.NONE).index());
    }
}
