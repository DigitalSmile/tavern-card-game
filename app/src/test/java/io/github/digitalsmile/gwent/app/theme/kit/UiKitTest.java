package io.github.digitalsmile.gwent.app.theme.kit;

import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.css.parse.ParseMode;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.kit.KitSprite.Insets;
import io.github.digitalsmile.gwent.render.board.art.BoardArtManifest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The owner's UI kit (ADR 0127): read from the art set's manifest, its placeholders expanded into
/// `border-image`s, and `kit.css` over the repository's art set.
class UiKitTest {

    @TempDir
    Path root;

    @Test
    void spritesAreReadWithTheirDensityAndInsets() throws IOException {
        manifest();
        var kit = UiKit.read(root).orElseThrow();
        var button = kit.sprite("button-normal");
        assertEquals(root.resolve("ui/button_normal.png"), button.file());
        assertEquals(2, button.scale());
        assertEquals(Optional.of(new Insets(40, 34, 40, 30)), button.slice());
        assertEquals(Optional.empty(), kit.sprite("close-normal").slice(), "drawn whole");
        assertThrows(IllegalArgumentException.class, () -> kit.sprite("nothing"));
    }

    @Test
    void thePicturesAreEachFileOnceAndTheirAddressIsTheStylesheetsOwn() throws IOException {
        manifest();
        var kit = UiKit.read(root).orElseThrow();
        assertEquals(List.of(root.resolve("ui/button_normal.png"), root.resolve("ui/close_normal.png")),
                kit.pictures());
        var file = kit.sprite("close-normal").file();
        assertEquals("url(\"" + UiKit.address(file) + "\")", UiKit.url(kit.sprite("close-normal")));
        assertFalse(UiKit.address(file).contains("\\"), "forward slashes");
    }

    @Test
    void aBorderIsItsPictureItsInsetsAndItsSidesAtTheirLayoutSize() throws IOException {
        manifest();
        var kit = UiKit.read(root).orElseThrow();
        var url = "url(\"" + root.resolve("ui/button_normal.png").toAbsolutePath().toString().replace('\\', '/') + "\")";
        assertEquals("a { border-image: " + url + " 34 40 30 40 fill / 8.5px 10.0px 7.5px 10.0px; }",
                kit.expand("a { border-image: kit-border(button-normal 0.5); }"), "top, right, bottom, left; density 2");
        assertEquals("a { border-image-source: " + url + "; }", kit.expand("a { border-image-source: kit(button-normal); }"));
        assertThrows(IllegalArgumentException.class, () -> kit.expand("a { border-image: kit-border(close-normal 1); }"),
                "a piece drawn whole has no border");
        assertThrows(IllegalArgumentException.class, () -> kit.expand("a { border-image-source: kit(nothing); }"));
    }

    @Test
    void aKitWithAMissingPictureOrNoSectionIsNone() throws IOException {
        manifest();
        Files.delete(root.resolve("ui/close_normal.png"));
        assertTrue(UiKit.read(root).isEmpty(), "half a kit would mix the two looks");
        Files.writeString(root.resolve(BoardArtManifest.FILE), "{\"schema\": 1, \"boards\": []}");
        assertTrue(UiKit.read(root).isEmpty());
    }

    @Test
    void theRepositorysKitDressesTheGameAndEverySpriteItNamesIsThere() throws IOException {
        var art = Path.of(System.getProperty(BoardArtManifest.PROPERTY, "../assets-local/game"));
        assumeTrue(Files.isRegularFile(art.resolve(BoardArtManifest.FILE)), "no art set at " + art);
        var kit = UiKit.read(art).orElseThrow();
        assertEquals(88, kit.sprites().size(), "the art set's 87 and the speech bubble (ADR 0158)");
        var css = kit.expand(UiKit.template());
        assertFalse(Pattern.compile("kit(-border)?\\(\\s*[a-z0-9-]+[\\s)]").matcher(css).find(), "every placeholder expanded");
        // Strict: a rule this toolkit cannot read would be a control drawn wrong.
        Stylesheet.parse(CascadeLayer.APPLICATION, css, ParseMode.STRICT, UiKit.TEMPLATE);
        assertEquals(GwentStyle.base().size() + 1, GwentStyle.stylesheets().size(), "the kit's sheet comes last");
    }

    private void manifest() throws IOException {
        Files.createDirectories(root.resolve("ui"));
        for (var name : new String[]{"button_normal.png", "close_normal.png"}) {
            Files.write(root.resolve("ui").resolve(name), new byte[]{1});
        }
        Files.writeString(root.resolve(BoardArtManifest.FILE), """
                {"schema": 1, "boards": [], "ui": {"kit": "test", "sprites": [
                  {"key": "button-normal", "file": "ui/button_normal.png", "width": 447, "height": 176, "scale": 2,
                   "slice": [40, 34, 40, 30]},
                  {"key": "close-normal", "file": "ui/close_normal.png", "width": 95, "height": 95, "scale": 1,
                   "slice": null}]}}""");
    }
}
