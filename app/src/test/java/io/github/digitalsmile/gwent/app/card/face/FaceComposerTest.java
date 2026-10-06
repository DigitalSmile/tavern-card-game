package io.github.digitalsmile.gwent.app.card.face;

import dev.goldberry.image.Image;
import dev.goldberry.render.PixelBuffer;
import io.github.digitalsmile.gwent.faces.atlas.AtlasKind;
import io.github.digitalsmile.gwent.faces.atlas.AtlasManifest;
import io.github.digitalsmile.gwent.faces.atlas.AtlasPage;
import io.github.digitalsmile.gwent.faces.atlas.BakedPiece;
import io.github.digitalsmile.gwent.faces.atlas.BakedSprite;
import io.github.digitalsmile.gwent.faces.atlas.Layer;
import io.github.digitalsmile.gwent.faces.geom.Rect;
import io.github.digitalsmile.gwent.render.face.FaceImage;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.card.Rarity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The composer on a synthetic dump (a red art, a green "border" over the face's top left quarter, a
/// blue faction back) and, where the real grab is there, on Ciri.
class FaceComposerTest {

    private static final int W = FaceImage.WIDTH;
    private static final int H = FaceImage.HEIGHT;
    private static final CardDef UNIT = new CardDef(5, Faction.NORTHERN_REALMS, CardType.UNIT, CardColor.BRONZE,
            Rarity.COMMON, 4, 0, 6, List.of(), Set.of(), 7, false, true);

    @Test
    void anArtworkFrontIsTheArtUnderItsFrameWithTheNameOnARibbon(@TempDir Path dump) throws IOException {
        var composer = new FaceComposer(Optional.of(synthetic(dump)));
        assertTrue(composer.hasArtwork());
        var face = composer.compose(new FaceRequest.Front(UNIT, "Kaedweni Knight", CardStyle.ARTWORK), W, H);
        assertColour(0xFF00FF00, argb(face, W / 8, H / 8), "the border sprite over the top left quarter");
        assertColour(0xFFFF0000, argb(face, W * 3 / 4, H / 2), "the art elsewhere");
        int ribbon = argb(face, (int) (W * 0.1), (int) (H * 0.80));
        assertTrue((ribbon & 0xFF) < 0x40 && (ribbon >>> 16 & 0xFF) < 0x40, "the dark ribbon: " + Integer.toHexString(ribbon));
        assertTrue(composer.sprites(UNIT).contains("border.bronze"));
        assertTrue(composer.sprites(UNIT).stream().noneMatch(key -> key.startsWith("power.")),
                "the power changes in play: the overlay paints it");
    }

    @Test
    void aSimpleFrontIsTheNameAloneOnTheBanner() {
        var composer = new FaceComposer(Optional.empty());
        var face = composer.compose(new FaceRequest.Front(UNIT, "Kaedweni Knight", CardStyle.SIMPLE), W, H);
        assertEquals(0, argb(face, W / 2, H / 2) >>> 24, "transparent: the procedural face shows");
        boolean inked = false;
        for (int y = (int) (H * 0.80); y < H && !inked; y++) {
            for (int x = 0; x < W && !inked; x++) {
                inked = argb(face, x, y) >>> 24 > 0x80;
            }
        }
        assertTrue(inked, "the name is written on the banner");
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
    void withoutArtAFrontIsDarkAndStillNamed() {
        var composer = new FaceComposer(Optional.empty());
        assertEquals(false, composer.hasArtwork());
        var face = composer.compose(new FaceRequest.Front(UNIT, "Knight", CardStyle.ARTWORK), W, H);
        assertEquals(0xFF, argb(face, W / 2, H / 3) >>> 24, "opaque");
    }

    @Test
    void theRealGrabComposesCiri() throws IOException {
        var assets = FaceAssets.locate();
        assumeTrue(assets.isPresent() && assets.get().art(1007).isPresent() && assets.get().atlas().isPresent(),
                "the grab and the bake are not here");
        var ciri = new CardDef(112101, Faction.NEUTRAL, CardType.UNIT, CardColor.GOLD, Rarity.LEGENDARY, 6, 0, 9,
                List.of(), Set.of(), 1007, true, true);
        var composer = new FaceComposer(assets);
        var face = composer.compose(new FaceRequest.Front(ciri, "Ciri", CardStyle.ARTWORK), 496, 712);
        assertEquals(0xFF, argb(face, 248, 356) >>> 24);
        var out = Path.of("build", "reports", "faces");
        Files.createDirectories(out);
        Files.write(out.resolve("ciri.png"), Image.of(face).encodePng());
        var stockpile = new CardDef(202148, Faction.NORTHERN_REALMS, CardType.LEADER_ABILITY, CardColor.LEADER,
                Rarity.LEGENDARY, 0, 0, 16, List.of(), Set.of(), 5176, false, true);
        var leader = composer.compose(new FaceRequest.Front(stockpile, "Stockpile", CardStyle.ARTWORK), 496, 712);
        Files.write(out.resolve("leader.png"), Image.of(leader).encodePng());
    }

    /// A dump with art 7 (red), a frame page whose `border.bronze` is green over the top left quarter,
    /// and a backs page whose `back.nilfgaard` is blue over the whole card.
    static FaceAssets synthetic(Path dump) throws IOException {
        Files.createDirectories(dump.resolve("art/max"));
        Files.write(dump.resolve("art/max/7.png"), solid(62, 89, 0xFFFF0000).encodePng());
        var atlas = Files.createDirectories(dump.resolve("atlas"));
        Files.write(atlas.resolve("frame-0.png"), solid(64, 64, 0xFF00FF00).encodePng());
        Files.write(atlas.resolve("backs-0.png"), solid(64, 64, 0xFF0000FF).encodePng());
        new AtlasManifest(2,
                List.of(new AtlasPage(AtlasKind.FRAME, 0, "frame-0.png", 64, 64),
                        new AtlasPage(AtlasKind.BACKS, 0, "backs-0.png", 64, 64)),
                List.of(new BakedSprite("border.bronze", AtlasKind.FRAME, List.of(new BakedPiece(0, new Rect(8, 8, 48, 48),
                                Optional.of(new Rect(0, 0, 496, 712)))), Optional.of(Layer.BORDER), "border_bronze.png"),
                        new BakedSprite("back.nilfgaard", AtlasKind.BACKS, List.of(new BakedPiece(0, new Rect(8, 8, 48, 48),
                                Optional.of(new Rect(0, 0, 992, 1424)))), Optional.empty(), "nilfgaard.png")),
                new TreeMap<>()).write(atlas.resolve("manifest.json"));
        return new FaceAssets(dump);
    }

    private static Image solid(int width, int height, int argb) {
        var pixels = new int[width * height];
        Arrays.fill(pixels, argb);
        return Image.ofArgb(width, height, pixels);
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
