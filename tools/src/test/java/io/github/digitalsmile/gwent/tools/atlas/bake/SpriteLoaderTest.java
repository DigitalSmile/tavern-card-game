package io.github.digitalsmile.gwent.tools.atlas.bake;

import io.github.digitalsmile.gwent.tools.atlas.Pictures;
import io.github.digitalsmile.gwent.tools.atlas.bake.SpriteLoader.Blank;
import io.github.digitalsmile.gwent.tools.atlas.bake.SpriteLoader.Loaded;
import io.github.digitalsmile.gwent.tools.atlas.bake.SpriteLoader.Missing;
import io.github.digitalsmile.gwent.tools.atlas.catalog.AtlasKind;
import io.github.digitalsmile.gwent.tools.atlas.catalog.Layer;
import io.github.digitalsmile.gwent.tools.atlas.catalog.SpriteSpec;
import io.github.digitalsmile.gwent.tools.geom.Rect;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class SpriteLoaderTest {

    private static final Path MAX = Path.of("max.png");
    private static final Path HALF = Path.of("half.png");

    @Test
    void aWholeCardLayerIsTrimmedAndKeepsItsPlace(@TempDir Path dump) throws IOException {
        Pictures.write(Pictures.with(992, 1424, Pictures.RED, new Rect(57, 65, 56, 54)), dump.resolve(MAX));
        var sprite = loaded(dump, SpriteSpec.layer("rarity.epic", AtlasKind.FRAME, Layer.RARITY, MAX));
        assertEquals("max.png", sprite.source());
        var piece = sprite.pieces().getFirst();
        assertEquals(56, piece.pixels().width());
        assertEquals(54, piece.pixels().height());
        assertEquals(Optional.of(new Rect(57, 65, 56, 54)), piece.card());
    }

    @Test
    void aSmallerSourceIsPlacedInCardSpace(@TempDir Path dump) throws IOException {
        Pictures.write(Pictures.with(496, 712, Pictures.RED, new Rect(10, 20, 30, 40)), dump.resolve(HALF));
        var spec = SpriteSpec.layer("banner.leader.neutral", AtlasKind.FRAME, Layer.BANNER, MAX, HALF);
        var piece = loaded(dump, spec).pieces().getFirst();
        assertEquals(30, piece.pixels().width(), "the pixels stay at the source's size");
        assertEquals(Optional.of(new Rect(20, 40, 60, 80)), piece.card(), "the place is scaled to card space");
    }

    @Test
    void anIconHasNoPlace(@TempDir Path dump) throws IOException {
        Pictures.write(Pictures.with(115, 115, Pictures.RED, new Rect(5, 5, 100, 100)), dump.resolve(MAX));
        var piece = loaded(dump, SpriteSpec.icon("icon.set.starter", MAX)).pieces().getFirst();
        assertEquals(Optional.empty(), piece.card());
        assertEquals(100, piece.pixels().width());
    }

    @Test
    void aBorderIsCutAroundItsWindow(@TempDir Path dump) throws IOException {
        Pictures.write(Pictures.frame(992, 1424, 40, Pictures.RED), dump.resolve(MAX));
        var sprite = loaded(dump, SpriteSpec.layer("border.gold", AtlasKind.FRAME, Layer.BORDER, MAX));
        assertEquals(List.of(
                        Optional.of(new Rect(0, 0, 992, 40)),
                        Optional.of(new Rect(0, 1384, 992, 40)),
                        Optional.of(new Rect(0, 40, 40, 1344)),
                        Optional.of(new Rect(952, 40, 40, 1344))),
                sprite.pieces().stream().map(LoadedSprite.Piece::card).toList());
    }

    @Test
    void smallWindowsAreNotCut(@TempDir Path dump) throws IOException {
        Pictures.write(Pictures.frame(200, 200, 10, Pictures.RED), dump.resolve(MAX));
        var sprite = loaded(dump, SpriteSpec.layer("provision_icon", AtlasKind.FRAME, Layer.PROVISION_ICON, MAX));
        assertEquals(1, sprite.pieces().size());
    }

    @Test
    void missingAndBlankSources(@TempDir Path dump) throws IOException {
        var loader = new SpriteLoader(dump);
        assertInstanceOf(Missing.class, loader.load(SpriteSpec.icon("icon.leader", MAX)));
        Pictures.write(Pictures.with(10, 10, Pictures.RED), dump.resolve(MAX));
        assertEquals(new Blank("max.png"), loader.load(SpriteSpec.icon("icon.leader", MAX)));
    }

    @Test
    void cardSpaceEdgesAreRoundedSeparately() {
        assertEquals(new Rect(2, 3, 2, 3), SpriteLoader.toCard(new Rect(1, 1, 1, 1), 496, 475));
        assertEquals(new Rect(0, 0, 992, 1424), SpriteLoader.toCard(new Rect(0, 0, 1024, 1533), 1024, 1533));
    }

    private static LoadedSprite loaded(Path dump, SpriteSpec spec) throws IOException {
        return assertInstanceOf(Loaded.class, new SpriteLoader(dump).load(spec)).sprite();
    }
}
