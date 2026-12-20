package io.github.digitalsmile.tavern.tools.grabber.layout;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssetLayoutTest {

    private final AssetLayout layout = new AssetLayout(Path.of("/data/dump"));

    @Test
    void placesEveryKindInItsDirectory() {
        assertEquals("art/medium/1007.jpg", layout.relative(layout.art("medium", 1007, "jpg")));
        assertEquals("premium/112101.mp4", layout.relative(layout.premium(112101, "mp4")));
        assertEquals("audio/ru/CIRI_Q111_00536478.mp3", layout.relative(layout.audio("ru", "CIRI_Q111_00536478")));
        assertEquals("pages/en/112101.html", layout.relative(layout.page("en", 112101)));
        assertEquals("cards/112101.json", layout.relative(layout.card(112101)));
        assertEquals("cardbacks/skellige.png", layout.relative(layout.cardBack("skellige")));
        assertEquals("ui/img/assets/high/other/border_gold.png",
                layout.relative(layout.ui(URI.create("https://cards.example/img/assets/high/other/border_gold.png"))));
        assertEquals("ui/css/style-20230413.css",
                layout.relative(layout.stylesheet(URI.create("https://cards.example/resources/css/style-20230413.css"))));
    }

    @Test
    void neverEscapesTheOutputRoot() {
        var hostile = layout.ui(URI.create("https://cards.example/a/../../../etc/passwd"));
        var odd = layout.audio("../en", "../../x y");

        assertTrue(hostile.normalize().startsWith(layout.root()), hostile.toString());
        assertTrue(odd.normalize().startsWith(layout.root().resolve("audio")), odd.toString());
    }
}
