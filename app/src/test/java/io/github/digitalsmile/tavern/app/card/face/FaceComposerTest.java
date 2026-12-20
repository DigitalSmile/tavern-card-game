package io.github.digitalsmile.tavern.app.card.face;

import dev.goldberry.image.Image;
import dev.goldberry.render.PixelBuffer;
import io.github.digitalsmile.tavern.faces.atlas.AtlasKind;
import io.github.digitalsmile.tavern.faces.atlas.AtlasManifest;
import io.github.digitalsmile.tavern.faces.atlas.AtlasPage;
import io.github.digitalsmile.tavern.faces.atlas.BakedPiece;
import io.github.digitalsmile.tavern.faces.atlas.BakedSprite;
import io.github.digitalsmile.tavern.faces.atlas.Layer;
import io.github.digitalsmile.tavern.faces.geom.Rect;
import io.github.digitalsmile.tavern.render.face.FaceImage;
import io.github.digitalsmile.tavern.render.face.NumberSheet;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The composer on a synthetic dump (a red art, a green "border" over the face's top left quarter, a
/// blue faction back, white digits) and, where the real grab is there, on Ciri and the number sheet.
class FaceComposerTest {

    private static final int W = FaceImage.WIDTH;
    private static final int H = FaceImage.HEIGHT;
    /// The middle of the synthetic power and armor digits' boxes on a face.
    private static final int POWER_X = 180 * W / 992;
    private static final int POWER_Y = 180 * H / 1424;
    private static final int ARMOR_X = 820 * W / 992;
    private static final int ARMOR_Y = 160 * H / 1424;
    static final CardDef UNIT = new CardDef(5, Faction.NORTHERN_REALMS, CardType.UNIT, CardColor.BRONZE,
            Rarity.COMMON, 4, 0, 6, List.of(), Set.of(), 7, false, true);

    @Test
    void anArtworkFrontIsTheArtUnderItsFrameWithoutText(@TempDir Path dump) throws IOException {
        var composer = new FaceComposer(Optional.of(synthetic(dump)));
        assertTrue(composer.hasArtwork());
        var face = composer.compose(new FaceRequest.Front(UNIT, CardStyle.ARTWORK), W, H);
        assertColour(0xFF00FF00, argb(face, W / 8, H / 8), "the border sprite over the top left quarter");
        assertColour(0xFFFF0000, argb(face, W * 3 / 4, H / 2), "the art elsewhere");
        assertColour(0xFFFF0000, argb(face, W / 10, (int) (H * 0.85)), "no name ribbon: names show on hover");
        assertTrue(composer.sprites(UNIT).contains("border.bronze"));
        assertTrue(composer.sprites(UNIT).stream().noneMatch(key -> key.startsWith("power.") || key.startsWith("armor")),
                "the power and armor change in play: the number sheet draws them");
    }

    @Test
    void aPremiumOverlayIsTheFrameWithoutTheArt(@TempDir Path dump) throws IOException {
        var composer = new FaceComposer(Optional.of(synthetic(dump)));
        var overlay = composer.compose(new FaceRequest.Overlay(UNIT), W, H);
        assertColour(0xFF00FF00, argb(overlay, W / 8, H / 8), "the border sprite");
        assertEquals(0, argb(overlay, W * 3 / 4, H / 2) >>> 24, "transparent where the art was: the video shows");
    }

    @Test
    void aPortraitOverlayIsThePortraitWithoutTheArt(@TempDir Path dump) throws IOException {
        var composer = new FaceComposer(Optional.of(synthetic(dump)));
        var marks = new PortraitMarks(7, OptionalInt.empty(), 0);
        var portrait = composer.compose(new FaceRequest.Portrait(UNIT, marks), W, H);
        var overlay = composer.compose(new FaceRequest.PortraitOverlay(UNIT, marks), W, H);
        assertColour(0xFFFF0000, argb(portrait, W * 3 / 4, H / 2), "the portrait's art");
        assertEquals(0, argb(overlay, W * 3 / 4, H / 2) >>> 24, "the overlay is clear there: the stream shows");
        assertEquals(argb(portrait, POWER_X, POWER_Y), argb(overlay, POWER_X, POWER_Y), "the same power");
        assertColour(0xFF00FF00, argb(overlay, W / 3, H / 3), "the same frame");
    }

    @Test
    void aPlaceholderArtGivesWayToItsStill(@TempDir Path dump) throws IOException {
        var still = Files.write(dump.resolve("still.png"), solid(31, 44, 0xFF0000FF).encodePng());
        var composer = new FaceComposer(Optional.of(synthetic(dump)),
                id -> id == UNIT.id() ? Optional.of(still) : Optional.empty());
        var face = composer.compose(new FaceRequest.Front(UNIT, CardStyle.ARTWORK), W, H);
        assertColour(0xFF0000FF, argb(face, W * 3 / 4, H / 2), "the video's poster in place of the card back");
    }

    @Test
    void aSimpleFrontIsNotComposed() {
        var composer = new FaceComposer(Optional.empty());
        var face = composer.compose(new FaceRequest.Front(UNIT, CardStyle.SIMPLE), W, H);
        assertEquals(0, argb(face, W / 2, H / 2) >>> 24, "transparent: the procedural face shows");
        assertEquals(0, argb(face, W / 2, (int) (H * 0.9)) >>> 24, "no name on the banner");
    }

    @Test
    void anArtworkBackIsTheFactionsBackAndASimpleBackIsNothing(@TempDir Path dump) throws IOException {
        var composer = new FaceComposer(Optional.of(synthetic(dump)));
        var back = composer.compose(new FaceRequest.Back(Faction.NILFGAARD, CardStyle.ARTWORK), W, H);
        assertColour(0xFF0000FF, argb(back, W / 2, H / 2), "the back sprite over the whole card");
        var simple = composer.compose(new FaceRequest.Back(Faction.NILFGAARD, CardStyle.SIMPLE), W, H);
        assertEquals(0, argb(simple, W / 2, H / 2) >>> 24);
    }

    @Test
    void withoutArtAFrontIsDark() {
        var composer = new FaceComposer(Optional.empty());
        assertEquals(false, composer.hasArtwork());
        var face = composer.compose(new FaceRequest.Front(UNIT, CardStyle.ARTWORK), W, H);
        assertEquals(0xFF, argb(face, W / 2, H / 3) >>> 24, "opaque");
        assertTrue(composer.numberSheet().isEmpty());
    }

    @Test
    void theNumberSheetPutsEveryDigitInItsCell(@TempDir Path dump) throws IOException {
        var composer = new FaceComposer(Optional.of(synthetic(dump)));
        var sheet = composer.numberSheet().orElseThrow();
        assertEquals(new NumberSheet.Box(120 / 992f, 120 / 1424f, 240 / 992f, 240 / 1424f), sheet.power());
        assertEquals(4, sheet.columns(), "31 x 32-pixel cells: four to a row and six rows leave the widest gutter");
        assertEquals(14 / 368f, sheet.gutter().height(), 1e-6, "61-pixel rows, 14 pixels each side");
        assertEquals(16 / 256f, sheet.gutter().width(), 1e-6);
        var power = composer.compose(new FaceRequest.PowerDigits(), W, H);
        for (int number : new int[]{0, 7, 20}) {
            var cell = sheet.cellOf(number);
            int x = (int) ((cell.u0() + cell.u1()) / 2 * W);
            int y = (int) ((cell.v0() + cell.v1()) / 2 * H);
            assertEquals(0xFF, argb(power, x, y) >>> 24, "digit " + number + " in its cell");
        }
        assertEquals(0, argb(power, W - 2, H - 2) >>> 24, "nothing past the cells");
        var cell = sheet.cellOf(7);
        assertEquals(0, argb(power, (int) (cell.u0() * W) - 3, (int) (cell.v0() * H) - 3) >>> 24, "the gutter is clear");
        var icon = sheet.iconCell();
        var iconLayer = composer.compose(new FaceRequest.ArmorIcon(), W, H);
        assertColour(0xFF00FF00, argb(iconLayer, (int) ((icon.u0() + icon.u1()) / 2 * W),
                (int) ((icon.v0() + icon.v1()) / 2 * H)), "the shield icon alone on its layer");
    }

    @Test
    void aPortraitShowsThePowerAndTheArmorItHasNow(@TempDir Path dump) throws IOException {
        var composer = new FaceComposer(Optional.of(synthetic(dump)));
        var printed = composer.compose(new FaceRequest.Portrait(UNIT, PortraitMarks.PRINTED), W, H);
        assertColour(0xFF00FF00, argb(printed, POWER_X, POWER_Y), "no power: the border sprite");
        assertColour(0xFFFF0000, argb(printed, ARMOR_X, ARMOR_Y), "no armor: the art");
        var marked = composer.compose(new FaceRequest.Portrait(UNIT, new PortraitMarks(7, OptionalInt.empty(), 3)), W, H);
        assertColour(0xFFFFFFFF, argb(marked, POWER_X, POWER_Y), "the power's digit");
        assertColour(0xFFFFFFFF, argb(marked, ARMOR_X, ARMOR_Y), "the armor's digit over its icon");
        assertEquals(List.of("border.bronze", "armor_icon", "armor.3", "provision_icon", "provision_plate.northern_realms",
                "provision.6", "banner.northern_realms", "power.7", "rarity.common"),
                composer.sprites(UNIT, new PortraitMarks(7, OptionalInt.empty(), 3)), "in cards.example's layer order");
        var boosted = composer.compose(new FaceRequest.Portrait(UNIT, new PortraitMarks(9, OptionalInt.of(0xFF0000FF), 0)),
                W, H);
        assertColour(0xFF0000FF, argb(boosted, POWER_X, POWER_Y), "a tinted power takes its colour");
        assertColour(0xFFFF0000, argb(boosted, ARMOR_X, ARMOR_Y), "no armor");
        var special = new CardDef(6, Faction.NORTHERN_REALMS, CardType.SPECIAL, CardColor.BRONZE, Rarity.COMMON, 0, 0,
                5, List.of(), Set.of(), 7, false, true);
        assertTrue(composer.sprites(special, PortraitMarks.PRINTED).stream().noneMatch(key -> key.startsWith("power.")));
    }

    @Test
    void aPowerAboveTwentyIsWrittenInTheNumberFontInsideTheBadge(@TempDir Path dump) throws IOException {
        var composer = new FaceComposer(Optional.of(synthetic(dump)));
        var written = composer.compose(new FaceRequest.Portrait(UNIT, new PortraitMarks(35, OptionalInt.of(0xFF0000FF), 0)),
                W, H);
        var printed = composer.compose(new FaceRequest.Portrait(UNIT, PortraitMarks.PRINTED), W, H);
        int ink = 0;
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int argb = argb(written, x, y);
                if (argb != argb(printed, x, y) && (argb & 0xFF) > 0x80 && (argb >>> 16 & 0xFF) < 0x40) {
                    ink++;
                }
            }
        }
        assertTrue(ink > 0, "35 in its tint, where cards.example has no sprite (ADR 0120)");
    }

    @Test
    void theDigitSheetPutsEachDigitInItsOwnCellWithoutTheDump() {
        var composer = new FaceComposer(Optional.empty());
        assertTrue(!composer.hasNumberFont(), "Inter stands in for tavern's number font");
        var sheet = composer.digitSheet();
        assertEquals(FaceKey.scoreDigits().code(), sheet.key());
        var layer = composer.compose(new FaceRequest.ScoreDigits(), W, H);
        for (int digit = 0; digit <= 9; digit++) {
            var box = sheet.glyph(digit).box();
            assertTrue(box.u0() >= 0 && box.u1() <= 1 && box.v0() >= 0 && box.v1() <= 1, digit + " on the layer");
            int column = digit % FaceComposer.DIGIT_COLUMNS;
            int row = digit / FaceComposer.DIGIT_COLUMNS;
            assertTrue(box.u0() * FaceComposer.DIGIT_COLUMNS >= column && box.u1() * FaceComposer.DIGIT_COLUMNS <= column + 1,
                    digit + " inside its column");
            assertTrue(box.v0() * FaceComposer.DIGIT_ROWS >= row && box.v1() * FaceComposer.DIGIT_ROWS <= row + 1,
                    digit + " inside its row");
            assertEquals(box.width() * W / (box.height() * H), sheet.glyph(digit).aspect(), 1e-3);
            assertTrue(inkIn(layer, box), "the glyph of " + digit + " is drawn in its box");
        }
        assertEquals(0, argb(layer, 1, 1) >>> 24, "the gutters are clear");
        assertEquals(sheet.glyph(1).aspect() + sheet.glyph(9).aspect(), sheet.width(19), 1e-6);
    }

    @Test
    void theDigitsInkFillsItsBoxTopToBottom() {
        var composer = new FaceComposer(Optional.empty());
        var sheet = composer.digitSheet();
        var layer = composer.compose(new FaceRequest.ScoreDigits(), W, H);
        var box = sheet.glyph(8).box();
        int x = (int) ((box.u0() + box.u1()) / 2 * W);
        boolean top = false;
        boolean bottom = false;
        for (int dx = -6; dx <= 6; dx++) {
            top |= argb(layer, x + dx, (int) Math.ceil(box.v0() * H) + 1) >>> 24 > 0;
            bottom |= argb(layer, x + dx, (int) Math.floor(box.v1() * H) - 2) >>> 24 > 0;
        }
        assertTrue(top && bottom, "an 8 reaches the top and the bottom of its box");
    }

    @Test
    void theRealGrabComposesCiriAndTheNumberSheet() throws IOException {
        var assets = FaceAssets.locate();
        assumeTrue(assets.isPresent() && assets.get().art(1007).isPresent() && assets.get().atlas().isPresent(),
                "the grab and the bake are not here");
        var ciri = new CardDef(112101, Faction.NEUTRAL, CardType.UNIT, CardColor.GOLD, Rarity.LEGENDARY, 6, 0, 9,
                List.of(), Set.of(), 1007, true, true);
        var composer = new FaceComposer(assets);
        var face = composer.compose(new FaceRequest.Front(ciri, CardStyle.ARTWORK), 496, 712);
        assertEquals(0xFF, argb(face, 248, 356) >>> 24);
        var out = Path.of("build", "reports", "faces");
        Files.createDirectories(out);
        Files.write(out.resolve("ciri.png"), Image.of(face).encodePng());
        var portrait = composer.compose(new FaceRequest.Portrait(ciri, new PortraitMarks(8, OptionalInt.of(0xFF4FCB5A), 2)),
                CardFaces.PORTRAIT_WIDTH, CardFaces.PORTRAIT_HEIGHT);
        Files.write(out.resolve("ciri-portrait.png"), Image.of(portrait).encodePng());
        assertTrue(composer.numberSheet().isPresent(), "the bake has every digit");
        Files.write(out.resolve("power-digits.png"), Image.of(composer.compose(new FaceRequest.PowerDigits(), W, H)).encodePng());
        Files.write(out.resolve("armor-digits.png"), Image.of(composer.compose(new FaceRequest.ArmorDigits(), W, H)).encodePng());
        Files.write(out.resolve("armor-icon.png"), Image.of(composer.compose(new FaceRequest.ArmorIcon(), W, H)).encodePng());
        assertTrue(composer.hasNumberFont(), "tavern's number font from the grab");
        Files.write(out.resolve("score-digits.png"), Image.of(composer.compose(new FaceRequest.ScoreDigits(), W, H)).encodePng());
    }

    /// A dump with art 7 (red), a frame page whose `border.bronze` is green over the top left quarter
    /// and whose `armor_icon` is green too, a backs page whose `back.nilfgaard` is blue over the whole
    /// card, and a numbers page of white digits.
    static FaceAssets synthetic(Path dump) throws IOException {
        Files.createDirectories(dump.resolve("art/max"));
        Files.write(dump.resolve("art/max/7.png"), solid(62, 89, 0xFFFF0000).encodePng());
        var atlas = Files.createDirectories(dump.resolve("atlas"));
        Files.write(atlas.resolve("frame-0.png"), solid(64, 64, 0xFF00FF00).encodePng());
        Files.write(atlas.resolve("backs-0.png"), solid(64, 64, 0xFF0000FF).encodePng());
        Files.write(atlas.resolve("numbers-0.png"), solid(64, 64, 0xFFFFFFFF).encodePng());
        var sprites = new ArrayList<BakedSprite>(List.of(
                new BakedSprite("border.bronze", AtlasKind.FRAME, List.of(new BakedPiece(0, new Rect(8, 8, 48, 48),
                        Optional.of(new Rect(0, 0, 496, 712)))), Optional.of(Layer.BORDER), "border_bronze.png"),
                new BakedSprite("armor_icon", AtlasKind.FRAME, List.of(new BakedPiece(0, new Rect(8, 8, 48, 48),
                        Optional.of(new Rect(720, 40, 200, 240)))), Optional.of(Layer.ARMOR_ICON), "trinket_armor.png"),
                new BakedSprite("back.nilfgaard", AtlasKind.BACKS, List.of(new BakedPiece(0, new Rect(8, 8, 48, 48),
                        Optional.of(new Rect(0, 0, 992, 1424)))), Optional.empty(), "nilfgaard.png")));
        for (int number = 0; number <= NumberSheet.LARGEST; number++) {
            sprites.add(new BakedSprite("power." + number, AtlasKind.NUMBERS, List.of(new BakedPiece(0,
                    new Rect(8, 8, 16, 16), Optional.of(new Rect(120, 120, 120, 120)))), Optional.of(Layer.POWER), "p.png"));
            sprites.add(new BakedSprite("armor." + number, AtlasKind.NUMBERS, List.of(new BakedPiece(0,
                    new Rect(8, 8, 16, 16), Optional.of(new Rect(760, 100, 120, 120)))), Optional.of(Layer.ARMOR), "a.png"));
        }
        new AtlasManifest(2,
                List.of(new AtlasPage(AtlasKind.FRAME, 0, "frame-0.png", 64, 64),
                        new AtlasPage(AtlasKind.NUMBERS, 0, "numbers-0.png", 64, 64),
                        new AtlasPage(AtlasKind.BACKS, 0, "backs-0.png", 64, 64)),
                sprites, new TreeMap<>()).write(atlas.resolve("manifest.json"));
        return new FaceAssets(dump);
    }

    private static Image solid(int width, int height, int argb) {
        var pixels = new int[width * height];
        Arrays.fill(pixels, argb);
        return Image.ofArgb(width, height, pixels);
    }

    /// Whether any pixel inside `box` has ink.
    private static boolean inkIn(PixelBuffer layer, NumberSheet.Box box) {
        for (int y = (int) Math.ceil(box.v0() * H); y < (int) (box.v1() * H); y++) {
            for (int x = (int) Math.ceil(box.u0() * W); x < (int) (box.u1() * W); x++) {
                if (argb(layer, x, y) >>> 24 > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    /// The unpremultiplied `0xAARRGGBB` at `x, y`.
    static int argb(PixelBuffer buffer, int x, int y) {
        return Image.of(buffer).argb(x, y);
    }

    private static void assertColour(int expected, int actual, String what) {
        for (int shift = 0; shift < 32; shift += 8) {
            int e = expected >>> shift & 0xFF;
            int a = actual >>> shift & 0xFF;
            assertTrue(Math.abs(e - a) <= 24, what + ": " + Integer.toHexString(actual) + " is not near "
                    + Integer.toHexString(expected));
        }
    }
}
