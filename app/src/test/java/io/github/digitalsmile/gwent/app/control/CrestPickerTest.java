package io.github.digitalsmile.gwent.app.control;

import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.art.MenuArt;
import io.github.digitalsmile.gwent.app.control.CrestPicker.Crest;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.font.GameFace;
import io.github.digitalsmile.gwent.rules.card.Faction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The factions chosen by their crests (ADR 0189).
class CrestPickerTest {

    private final List<Object> chosen = new ArrayList<>();
    private Session session;

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
    }

    private <T> void open(List<Crest<T>> crests, T current, Consumer<T> choose, boolean named) {
        session = Offscreen.of(700, 120).stylesheets(GwentStyle.stylesheets()).fonts(GameFace.sources())
                .session(new Column(List.of(CrestPicker.of(crests, current, choose, named)), Attributes.NONE.id("root")));
        session.frame();
    }

    @Test
    void theChosenCrestIsLitAndNamedAndAPressedOneHandsItsValueOver() {
        var crests = FactionCrests.of(List.of(Faction.NORTHERN_REALMS, Faction.NILFGAARD), f -> "crest-" + f.ordinal(),
                Faction::name, MenuArt.NONE);
        open(crests, Faction.NILFGAARD, chosen::add, true);
        assertTrue(ControlProbe.chosen(session, "crest-1"));
        assertFalse(ControlProbe.chosen(session, "crest-0"));
        var names = new ArrayList<String>();
        collect(session.byId("root").orElseThrow(), names);
        assertEquals(List.of("N", "N", "NILFGAARD"), names, "the crests' letters, the chosen one's name beside them");
        session.click(session.byId("crest-0").orElseThrow());
        session.frame();
        assertEquals(List.of(Faction.NORTHERN_REALMS), chosen);
    }

    @Test
    void withoutTheFrameSetACrestShowsItsNamesFirstLetter() {
        var crests = FactionCrests.of(List.of(Faction.SKELLIGE), f -> "only", f -> "skellige", MenuArt.NONE);
        open(crests, Faction.SKELLIGE, chosen::add, false);
        var letters = new ArrayList<String>();
        collect(session.byId("only").orElseThrow(), letters);
        assertEquals(List.of("S"), letters, "no name beside the row either");
    }

    @Test
    void anyComesFirstUnderTheNeutralEmblem() {
        var crests = FactionCrests.withAny("Any", List.of(Faction.MONSTERS), f -> f.map(Faction::name).orElse("any"),
                Faction::name, MenuArt.NONE);
        assertEquals(List.of("any", "MONSTERS"), crests.stream().map(Crest::id).toList());
        assertEquals(Optional.empty(), crests.getFirst().value());
        open(crests, Optional.empty(), chosen::add, true);
        assertTrue(ControlProbe.chosen(session, "any"));
    }

    private static void collect(Element element, List<String> texts) {
        if (element.widget() instanceof Text text) {
            texts.add(text.content());
        }
        element.children().forEach(child -> collect(child, texts));
    }
}
