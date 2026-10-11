package io.github.digitalsmile.gwent.app.deck;

import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Column;
import io.github.digitalsmile.gwent.app.art.MenuArt;
import io.github.digitalsmile.gwent.app.control.ControlProbe;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.font.GameFace;
import io.github.digitalsmile.gwent.rules.card.Faction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The deck library's tiles (ADR 0190).
class DeckLibraryViewTest {

    private static final Texts ENGLISH = Texts.of(Language.ENGLISH);

    private final List<String> done = new ArrayList<>();
    private Session session;

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
    }

    private void open(Optional<Faction> filter) {
        var tiles = List.of(
                new DeckLibraryView.Tile(0, "Siege", Optional.of(Faction.NORTHERN_REALMS), 1, "Ready to play", true, true,
                        "25 cards"),
                new DeckLibraryView.Tile(1, "Lost", Optional.empty(), 2, "Its leader is no longer playable", false, false,
                        ""));
        var actions = new DeckLibraryView.Actions(faction -> done.add("filter " + faction), () -> done.add("new"),
                index -> done.add("edit " + index), index -> done.add("delete " + index));
        session = Offscreen.of(1400, 800).stylesheets(GwentStyle.stylesheets()).fonts(GameFace.sources())
                .session(new Column(DeckLibraryView.of(tiles, filter, List.of(Faction.NORTHERN_REALMS, Faction.NILFGAARD),
                        ENGLISH, Faction::name, MenuArt.NONE, actions), Attributes.NONE.id("home")));
        session.frame();
    }

    @Test
    void aTilePressedOpensItsDeckAndOneWhoseLeaderIsGoneCannotBe() {
        open(Optional.empty());
        session.click(session.byId(DeckLibraryView.tileId(0, "edit")).orElseThrow());
        session.click(session.byId(DeckLibraryView.tileId(1, "delete")).orElseThrow());
        session.click(session.byId(DeckLibraryView.NEW).orElseThrow());
        session.frame();
        assertEquals(List.of("edit 0", "delete 1", "new"), done);
        assertTrue(ControlProbe.unavailable(session, DeckLibraryView.tileId(1, "edit")));
        assertFalse(ControlProbe.unavailable(session, DeckLibraryView.tileId(0, "edit")));
        assertTrue(session.byId(DeckLibraryView.EMPTY).isEmpty(), "decks are kept");
    }

    @Test
    void aFactionsCrestShowsItsDecksAlone() {
        open(Optional.of(Faction.NILFGAARD));
        assertTrue(ControlProbe.chosen(session, DeckLibraryView.filterId(Optional.of(Faction.NILFGAARD))));
        assertTrue(session.byId(DeckLibraryView.tileId(0, "row")).isEmpty());
        assertTrue(session.byId(DeckLibraryView.NEW).isPresent());
        session.click(session.byId(DeckLibraryView.filterId(Optional.empty())).orElseThrow());
        session.frame();
        assertEquals(List.of("filter Optional.empty"), done);
        assertEquals("decks-faction-northern-realms", DeckLibraryView.filterId(Optional.of(Faction.NORTHERN_REALMS)));
    }
}
