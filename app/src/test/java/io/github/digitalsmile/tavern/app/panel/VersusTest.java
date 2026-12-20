package io.github.digitalsmile.tavern.app.panel;

import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

/// The two sides before a game (ADR 0137).
class VersusTest {

    private static String text(Object widget) {
        return assertInstanceOf(Text.class, widget).content();
    }

    @Test
    void eachSideHasItsHeadingItsColoursAndItsLines() {
        var line = new Text("Your deck");
        var yours = assertInstanceOf(Column.class, Versus.side(Versus.Side.YOURS, "a", Texts.english(), List.of(line)));
        assertEquals("a", yours.id());
        assertEquals(Set.of(Versus.SIDE, "home-side-yours"), yours.classes());
        assertEquals("You", text(yours.children().getFirst()));
        assertSame(line, yours.children().get(1));
        var theirs = assertInstanceOf(Column.class,
                Versus.side(Versus.Side.THEIRS, "b", Texts.of(Language.RUSSIAN), List.of()));
        assertEquals(Set.of(Versus.SIDE, "home-side-theirs"), theirs.classes());
        assertEquals("Противник", text(theirs.children().getFirst()));
    }

    @Test
    void thePlayerStandsLeftOfTheOpponentWithVsBetween() {
        var yours = Versus.side(Versus.Side.YOURS, "a", Texts.english(), List.of());
        var theirs = Versus.side(Versus.Side.THEIRS, "b", Texts.english(), List.of());
        var row = assertInstanceOf(Row.class, Versus.of(yours, theirs, Texts.english()));
        assertEquals(Set.of(Versus.CLASS), row.classes());
        assertSame(yours, row.children().getFirst());
        assertEquals("VS", text(row.children().get(1)));
        assertSame(theirs, row.children().getLast());
    }
}
