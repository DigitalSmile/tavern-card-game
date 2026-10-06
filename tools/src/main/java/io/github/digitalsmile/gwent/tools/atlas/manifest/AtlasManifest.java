package io.github.digitalsmile.gwent.tools.atlas.manifest;

import io.github.digitalsmile.gwent.json.JsonArray;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.json.io.JsonWriter;
import io.github.digitalsmile.gwent.tools.atlas.catalog.AtlasKind;
import io.github.digitalsmile.gwent.tools.atlas.catalog.FrameCatalog;
import io.github.digitalsmile.gwent.tools.atlas.catalog.Layer;
import io.github.digitalsmile.gwent.tools.geom.Rect;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;

/// `manifest.json` of a frame-set bake (ADR 0040): the pages of each atlas, every sprite's pieces
/// with their page and card-space rectangles, the face layers bottom to top, and the catalogue
/// entries the dump lacks.
///
/// @param gutter  pixels of repeated edge around every piece on its page
/// @param missing catalogue keys without a source, with the files tried
public record AtlasManifest(int gutter, List<AtlasPage> pages, List<BakedSprite> sprites,
                            SortedMap<String, List<String>> missing) {

    public static final int SCHEMA = 1;

    public AtlasManifest {
        pages = List.copyOf(pages);
        sprites = List.copyOf(sprites);
        missing = Collections.unmodifiableSortedMap(new TreeMap<>(missing));
    }

    /// The sprite with `key`.
    public Optional<BakedSprite> sprite(String key) {
        return sprites.stream().filter(s -> s.key().equals(key)).findFirst();
    }

    /// The pages of one atlas, by index.
    public List<AtlasPage> pages(AtlasKind atlas) {
        return pages.stream().filter(p -> p.atlas() == atlas).toList();
    }

    public JsonObject json() {
        var atlases = JsonObject.builder();
        for (var atlas : AtlasKind.values()) {
            var pageList = new ArrayList<JsonValue>();
            for (var page : pages(atlas)) {
                pageList.add(JsonObject.builder()
                        .put("file", page.file())
                        .put("width", page.width())
                        .put("height", page.height())
                        .build());
            }
            var spriteMap = JsonObject.builder();
            sprites.stream().filter(s -> s.atlas() == atlas).forEach(s -> spriteMap.put(s.key(), json(s)));
            atlases.put(atlas.key(), JsonObject.builder()
                    .put("pages", new JsonArray(pageList))
                    .put("sprites", spriteMap.build())
                    .build());
        }
        var missingJson = JsonObject.builder();
        missing.forEach((key, tried) -> missingJson.put(key, JsonArray.ofStrings(tried)));
        return JsonObject.builder()
                .put("schema", SCHEMA)
                .put("card", JsonObject.builder()
                        .put("width", FrameCatalog.CARD_WIDTH)
                        .put("height", FrameCatalog.CARD_HEIGHT)
                        .build())
                .put("gutter", gutter)
                .put("layers", JsonArray.ofStrings(Arrays.stream(Layer.values()).map(Layer::key).toList()))
                .put("atlases", atlases.build())
                .put("missing", missingJson.build())
                .build();
    }

    public void write(Path file) throws IOException {
        JsonWriter.writeFile(file, json());
    }

    public static AtlasManifest read(Path file) throws IOException {
        var root = JsonReader.read(file).asObject();
        var pages = new ArrayList<AtlasPage>();
        var sprites = new ArrayList<BakedSprite>();
        var atlases = root.object("atlases");
        for (var atlas : AtlasKind.values()) {
            if (!atlases.has(atlas.key())) {
                continue;
            }
            var json = atlases.object(atlas.key());
            var pageList = json.array("pages");
            for (int i = 0; i < pageList.size(); i++) {
                var page = pageList.get(i).asObject();
                pages.add(new AtlasPage(atlas, i, page.string("file"), page.integer("width"), page.integer("height")));
            }
            json.object("sprites").members().forEach((key, value) -> sprites.add(sprite(key, atlas, value.asObject())));
        }
        var missing = new TreeMap<String, List<String>>();
        root.object("missing").members().forEach((key, tried) -> missing.put(key, tried.asArray().map(JsonValue::asText)));
        return new AtlasManifest(root.integer("gutter"), pages, sprites, missing);
    }

    private static JsonObject json(BakedSprite sprite) {
        var pieces = new ArrayList<JsonValue>();
        for (var piece : sprite.pieces()) {
            var json = JsonObject.builder()
                    .put("page", piece.page())
                    .put("x", piece.rect().x())
                    .put("y", piece.rect().y())
                    .put("width", piece.rect().width())
                    .put("height", piece.rect().height());
            piece.card().ifPresent(card -> json.put("card", rect(card)));
            pieces.add(json.build());
        }
        var json = JsonObject.builder();
        sprite.layer().ifPresent(layer -> json.put("layer", layer.key()));
        return json.put("source", sprite.source())
                .put("pieces", new JsonArray(pieces))
                .build();
    }

    private static BakedSprite sprite(String key, AtlasKind atlas, JsonObject json) {
        var pieces = json.array("pieces").map(value -> {
            var piece = value.asObject();
            return new BakedPiece(piece.integer("page"), rect(piece), piece.find("card").map(c -> rect(c.asObject())));
        });
        var layer = json.find("layer").map(l -> Layer.valueOf(l.asText().toUpperCase(Locale.ROOT)));
        return new BakedSprite(key, atlas, pieces, layer, json.string("source"));
    }

    private static JsonObject rect(Rect rect) {
        return JsonObject.builder()
                .put("x", rect.x())
                .put("y", rect.y())
                .put("width", rect.width())
                .put("height", rect.height())
                .build();
    }

    private static Rect rect(JsonObject json) {
        return new Rect(json.integer("x"), json.integer("y"), json.integer("width"), json.integer("height"));
    }
}
