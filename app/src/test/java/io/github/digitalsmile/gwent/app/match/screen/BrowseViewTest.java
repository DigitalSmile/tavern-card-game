package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.Theme;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.widgets.Controls;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.browse.Browse;
import io.github.digitalsmile.gwent.app.match.browse.CardFilter;
import io.github.digitalsmile.gwent.app.match.history.HistoryCard;
import io.github.digitalsmile.gwent.app.match.inspect.CardDetails;
import io.github.digitalsmile.gwent.app.match.pick.PickCard;
import io.github.digitalsmile.gwent.app.match.view.Seat;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The graveyard browser and the history strip in a Goldberry offscreen session: filters, a press
/// inspecting, Close, the empty text; the strip's thumbnails and nothing before the first play.
class BrowseViewTest {

    private static final LabelInks INKS = LabelInks.of(ColorTokens.bundled());
    private static final CardDetails.Stats STATS = new CardDetails.Stats(true, 5, 4, 0, 6, false);

    private static Offscreen screen() {
        var sheets = new ArrayList<Stylesheet>(Controls.stylesheets(Theme.NORD_DARK));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, MatchScreen.class, "match.css"));
        return Offscreen.of(1600, 900).stylesheets(sheets);
    }

    private static List<PickCard> cards(int count) {
        var out = new ArrayList<PickCard>();
        for (int i = 0; i < count; i++) {
            out.add(new PickCard(40 + i, 100 + i, "Card " + i, STATS, Optional.empty()));
        }
        return out;
    }

    @Test
    void theFiltersAPressAndCloseDoWhatTheySay() throws IOException {
        var filters = new ArrayList<CardFilter>();
        var inspected = new ArrayList<Integer>();
        var closed = new AtomicBoolean();
        var browse = new Browse(Seat.PLAYER, "Your graveyard (14)", List.of("All (14)", "Units (10)", "Specials (4)",
                "Artifacts (0)"), CardFilter.ALL, cards(14));
        try (var session = screen().session(BrowseView.of(browse, _ -> Optional.empty(), Texts.english(), INKS,
                filters::add, inspected::add, () -> closed.set(true)))) {
            session.frame();
            assertTrue(session.byId(BrowseView.cardId(13)).isPresent(), "every card");
            session.click(session.byId(BrowseView.filterId(CardFilter.UNITS)).orElseThrow());
            assertEquals(List.of(CardFilter.UNITS), filters);
            session.click(session.byId(BrowseView.cardId(2)).orElseThrow());
            assertEquals(List.of(42), inspected, "a press shows the card whole");
            var out = Path.of("build", "reports", "browse-view.png");
            Files.createDirectories(out.getParent());
            Files.write(out, session.frame().encodePng());
            session.click(session.byId(BrowseView.CLOSE).orElseThrow());
            assertTrue(closed.get());
        }
    }

    @Test
    void anEmptyFilterSaysSo() {
        var browse = new Browse(Seat.OPPONENT, "Enemy graveyard (0)", List.of("All (0)", "Units (0)", "Specials (0)",
                "Artifacts (0)"), CardFilter.ALL, List.of());
        try (var session = screen().session(BrowseView.of(browse, _ -> Optional.empty(), Texts.english(), INKS, _ -> {
        }, _ -> {
        }, () -> {
        }))) {
            session.frame();
            assertTrue(session.byId(BrowseView.cardId(0)).isEmpty());
            assertTrue(session.byId(BrowseView.CLOSE).isPresent());
        }
    }

    @Test
    void theHistoryStripShowsThePlayedCardsAndAPressInspects() {
        assertTrue(HistoryView.of(List.of(), _ -> Optional.empty(), Texts.english(), INKS, _ -> {
        }).isEmpty(), "nothing before the first play");
        var inspected = new ArrayList<Integer>();
        var history = cards(6).stream().map(card -> new HistoryCard(card, card.instance() % 2 == 0 ? Seat.PLAYER : Seat.OPPONENT))
                .toList();
        var strip = HistoryView.of(history, _ -> Optional.empty(), Texts.english(), INKS, inspected::add).orElseThrow();
        try (var session = screen().session(strip)) {
            session.frame();
            assertTrue(session.byId(HistoryView.ID).isPresent());
            assertTrue(session.byId(HistoryView.cardId(5)).isPresent());
            session.click(session.byId(HistoryView.cardId(1)).orElseThrow());
            assertEquals(List.of(41), inspected);
        }
    }
}
