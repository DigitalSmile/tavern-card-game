package io.github.digitalsmile.gwent.tools.atlas.bake;

import io.github.digitalsmile.gwent.tools.atlas.Pictures;
import io.github.digitalsmile.gwent.tools.atlas.catalog.AtlasKind;
import io.github.digitalsmile.gwent.tools.atlas.catalog.Layer;
import io.github.digitalsmile.gwent.tools.atlas.catalog.SpriteSpec;
import io.github.digitalsmile.gwent.tools.atlas.manifest.BakedSprite;
import io.github.digitalsmile.gwent.tools.geom.Rect;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AtlasPackerTest {

    @Test
    void piecesKeepTheirOrderAndPixels() {
        var border = sprite("border.gold", 2, Pictures.RED, Pictures.GREEN);
        var gem = sprite("rarity.rare", 1, Pictures.BLUE);
        var packed = new AtlasPacker(256, 2).pack(AtlasKind.FRAME, List.of(gem, border));

        assertEquals(List.of("border.gold", "rarity.rare"), packed.sprites().stream().map(BakedSprite::key).toList());
        var pieces = packed.sprites().getFirst().pieces();
        assertEquals(Optional.of(new Rect(0, 0, 1, 1)), pieces.get(0).card());
        assertEquals(Optional.of(new Rect(1, 1, 1, 1)), pieces.get(1).card());
        var page = packed.images().getFirst();
        assertEquals(Pictures.RED, page.get(pieces.get(0).rect().x(), pieces.get(0).rect().y()));
        assertEquals(Pictures.GREEN, page.get(pieces.get(1).rect().x(), pieces.get(1).rect().y()));
        assertEquals(Pictures.GREEN, page.get(pieces.get(1).rect().x() - 2, pieces.get(1).rect().y() - 2), "gutter");
        assertEquals(Optional.of(Layer.RARITY), packed.sprites().get(1).layer());
    }

    @Test
    void anAtlasThatFitsGoesOnTheSmallestPage() {
        var sprites = List.of(icon("a", 60, 30), icon("b", 60, 30));
        var packed = new AtlasPacker(4096, 2).pack(AtlasKind.ICONS, sprites);
        assertEquals(1, packed.pages().size());
        var page = packed.pages().getFirst();
        assertEquals(128, page.width());
        assertEquals(64, page.height(), "two 64 × 34 slots side by side; of equal areas the wider page comes first");
        assertEquals("icons-0.png", page.file());
    }

    @Test
    void anAtlasLargerThanAPageFillsSeveral() {
        var sprites = List.of(icon("a", 100, 100), icon("b", 100, 100), icon("c", 100, 100));
        var packed = new AtlasPacker(128, 0).pack(AtlasKind.BACKS, sprites);
        assertEquals(3, packed.pages().size());
        packed.pages().forEach(p -> assertTrue(p.width() == 128 && p.height() == 128, p.toString()));
    }

    @Test
    void powersOfTwo() {
        assertEquals(1, AtlasPacker.powerOfTwo(0));
        assertEquals(1, AtlasPacker.powerOfTwo(1));
        assertEquals(64, AtlasPacker.powerOfTwo(64));
        assertEquals(128, AtlasPacker.powerOfTwo(65));
    }

    /// A sprite of `count` one-pixel pieces in the given colours, piece `i` at card (i, i).
    private static LoadedSprite sprite(String key, int count, int... colours) {
        var pieces = new ArrayList<LoadedSprite.Piece>();
        for (int i = 0; i < count; i++) {
            pieces.add(new LoadedSprite.Piece(Pictures.with(1, 1, colours[i], new Rect(0, 0, 1, 1)),
                    Optional.of(new Rect(i, i, 1, 1))));
        }
        return new LoadedSprite(SpriteSpec.layer(key, AtlasKind.FRAME, key.startsWith("rarity") ? Layer.RARITY : Layer.BORDER,
                Path.of(key + ".png")), pieces, key + ".png");
    }

    /// An icon of one red `width` × `height` piece.
    private static LoadedSprite icon(String key, int width, int height) {
        var piece = new LoadedSprite.Piece(Pictures.with(width, height, Pictures.RED, new Rect(0, 0, width, height)),
                Optional.empty());
        return new LoadedSprite(SpriteSpec.icon(key, Path.of(key + ".png")), List.of(piece), key + ".png");
    }
}
