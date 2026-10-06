package io.github.digitalsmile.gwent.tools.atlas.manifest;

import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.tools.atlas.catalog.AtlasKind;
import io.github.digitalsmile.gwent.tools.atlas.catalog.Layer;
import io.github.digitalsmile.gwent.tools.geom.Rect;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AtlasManifestTest {

    private static final AtlasManifest MANIFEST = new AtlasManifest(2,
            List.of(new AtlasPage(AtlasKind.FRAME, 0, "frame-0.png", 4096, 2048),
                    new AtlasPage(AtlasKind.ICONS, 0, "icons-0.png", 512, 512)),
            List.of(new BakedSprite("border.gold", AtlasKind.FRAME, List.of(
                            new BakedPiece(0, new Rect(2, 2, 992, 160), Optional.of(new Rect(0, 0, 992, 160))),
                            new BakedPiece(0, new Rect(2, 166, 147, 981), Optional.of(new Rect(0, 160, 147, 981)))),
                            Optional.of(Layer.BORDER), "ui/img/assets/max/other/border_gold.png"),
                    new BakedSprite("icon.mulligan", AtlasKind.ICONS, List.of(
                            new BakedPiece(0, new Rect(2, 2, 167, 180), Optional.empty())),
                            Optional.empty(), "ui/image/card/uber/assets/trinket-mulligan.png")),
            new TreeMap<>(Map.of("provision.0", List.of("ui/img/assets/max/number/provision_00.png"))));

    @Test
    void readsBackWhatItWrote(@TempDir Path dir) throws IOException {
        var file = dir.resolve("manifest.json");
        MANIFEST.write(file);
        assertEquals(MANIFEST, AtlasManifest.read(file));
    }

    @Test
    void recordsCardSpaceAndTheLayerOrder(@TempDir Path dir) throws IOException {
        var file = dir.resolve("manifest.json");
        MANIFEST.write(file);
        var json = JsonReader.read(file).asObject();
        assertEquals(AtlasManifest.SCHEMA, json.integer("schema"));
        assertEquals(992, json.object("card").integer("width"));
        assertEquals(1424, json.object("card").integer("height"));
        assertEquals("art", json.array("layers").get(0).asText());
        assertEquals("rarity", json.array("layers").get(Layer.values().length - 1).asText());
        var gold = json.object("atlases").object("frame").object("sprites").object("border.gold");
        assertEquals("border", gold.string("layer"));
        assertEquals(2, gold.array("pieces").size());
        var mulligan = json.object("atlases").object("icons").object("sprites").object("icon.mulligan");
        assertEquals(false, mulligan.has("layer"));
        assertEquals(false, mulligan.array("pieces").get(0).asObject().has("card"));
    }

    @Test
    void findsSpritesAndPages() {
        assertEquals(Optional.of("border.gold"), MANIFEST.sprite("border.gold").map(BakedSprite::key));
        assertEquals(Optional.empty(), MANIFEST.sprite("border.silver"));
        assertEquals(List.of("icons-0.png"), MANIFEST.pages(AtlasKind.ICONS).stream().map(AtlasPage::file).toList());
        assertEquals(List.of(), MANIFEST.pages(AtlasKind.BACKS));
    }
}
