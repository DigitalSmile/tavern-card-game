package io.github.digitalsmile.tavern.app.theme.kit;

import dev.goldberry.css.parse.ParseMode;
import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.image.ImageAddress;
import dev.goldberry.css.image.StyleImages;
import io.github.digitalsmile.tavern.app.theme.kit.KitSprite.Insets;
import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonNull;
import io.github.digitalsmile.tavern.json.JsonNumber;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.render.board.art.BoardArtManifest;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/// The owner's UI kit (ADR 0127): the sprites the art set's manifest lists under `ui`, each a
/// picture with the density it was drawn at and where it is cut in nine. The game's look over the
/// toolkit's controls is written in `kit.css` with two placeholders that this expands into CSS:
///
/// - `kit(KEY)`: the sprite's picture, `url("…")`, for `border-image-source` and `background-image`;
/// - `kit-border(KEY F)`: the whole `border-image` of a sprite cut in nine: its picture, its insets
///   with `fill`, and each side drawn at its inset's layout size times `F`.
///
/// Without the art set the game keeps `tavern.css`'s leather and gold, drawn from colours.
///
/// @param sprites the sprites by key
public record UiKit(Map<String, KitSprite> sprites) {

    /// The manifest's section and the template beside this class.
    static final String SECTION = "ui";
    static final String TEMPLATE = "kit.css";

    private static final Pattern BORDER = Pattern.compile("kit-border\\(\\s*([a-z0-9-]+)\\s+([0-9.]+)\\s*\\)");
    private static final Pattern PICTURE = Pattern.compile("kit\\(\\s*([a-z0-9-]+)\\s*\\)");

    public UiKit {
        sprites = Map.copyOf(sprites);
    }

    /// The kit of the art set the game finds (`-Dtavern.art`, `TAVERN_ART`, `./assets-local/game`), if it
    /// has one whose pictures are all there.
    ///
    /// @throws UncheckedIOException when the manifest is there and cannot be read
    public static Optional<UiKit> locate() {
        try {
            var root = BoardArtManifest.locateRoot();
            return root.isPresent() ? read(root.get()) : Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /// The kit in the art set at `root`; empty when its manifest has no `ui` section or a sprite's
    /// picture is missing (a partial kit would mix the two looks).
    ///
    /// @throws IOException when the manifest cannot be read
    public static Optional<UiKit> read(Path root) throws IOException {
        var manifest = JsonReader.read(root.resolve(BoardArtManifest.FILE)).asObject();
        var section = manifest.find(SECTION);
        if (section.isEmpty()) {
            return Optional.empty();
        }
        var sprites = new LinkedHashMap<String, KitSprite>();
        for (var value : section.get().asObject().array("sprites").values()) {
            var object = value.asObject();
            var file = root.resolve(object.string("file")).normalize();
            if (!Files.isRegularFile(file)) {
                return Optional.empty();
            }
            var slice = object.find("slice").filter(found -> !(found instanceof JsonNull))
                    .map(found -> insets(found.asArray()));
            var key = object.string("key");
            sprites.put(key, new KitSprite(key, file, object.integer("width"), object.integer("height"),
                    ((JsonNumber) object.get("scale")).doubleValue(), slice));
        }
        return Optional.of(new UiKit(sprites));
    }

    private static Insets insets(JsonArray values) {
        return new Insets(values.get(0).asInt(), values.get(1).asInt(), values.get(2).asInt(), values.get(3).asInt());
    }

    /// The sprite named `key`.
    ///
    /// @throws IllegalArgumentException when the kit has none of that name
    public KitSprite sprite(String key) {
        var sprite = sprites.get(key);
        if (sprite == null) {
            throw new IllegalArgumentException("the UI kit has no sprite " + key);
        }
        return sprite;
    }

    /// The sprites' picture files, each once, in the manifest's order: what the loading screen reads
    /// ahead (ADR 0134).
    public List<Path> pictures() {
        return sprites.values().stream().map(KitSprite::file).distinct().sorted().toList();
    }

    /// Starts reading `file` into the toolkit's picture cache, under the address [#url] writes for it,
    /// so the stylesheet finds it decoded; done when it is read or could not be (ADR 0134).
    public static CompletableFuture<?> preload(Path file) {
        return StyleImages.provider().load(ImageAddress.parse(address(file)));
    }

    /// `template` with every placeholder expanded.
    ///
    /// @throws IllegalArgumentException when it names a sprite the kit lacks, or asks for the border
    ///                                  of one that is drawn whole
    public String expand(String template) {
        var borders = BORDER.matcher(template);
        var bordered = borders.replaceAll(match -> Matcher.quoteReplacement(
                border(sprite(match.group(1)), Double.parseDouble(match.group(2)))));
        return PICTURE.matcher(bordered).replaceAll(match -> Matcher.quoteReplacement(url(sprite(match.group(1)))));
    }

    /// The game's look from the kit: `kit.css` expanded, in the application layer.
    public Stylesheet stylesheet() {
        return Stylesheet.parse(CascadeLayer.APPLICATION, expand(template()), ParseMode.LENIENT, TEMPLATE);
    }

    static String template() {
        try (InputStream in = UiKit.class.getResourceAsStream(TEMPLATE)) {
            if (in == null) {
                throw new IllegalStateException("no " + TEMPLATE + " beside " + UiKit.class.getName());
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /// `url("…")` of `sprite`'s picture, with forward slashes on every system (a backslash begins an
    /// escape inside a CSS string).
    static String url(KitSprite sprite) {
        return "url(\"" + address(sprite.file()) + "\")";
    }

    /// The address of `file` in a stylesheet: absolute, with forward slashes.
    static String address(Path file) {
        return file.toAbsolutePath().toString().replace('\\', '/');
    }

    /// The `border-image` of `sprite` cut in nine, each side drawn `factor` times its layout size:
    /// `url("…") top right bottom left fill / top right bottom left`.
    static String border(KitSprite sprite, double factor) {
        var insets = sprite.slice().orElseThrow(() -> new IllegalArgumentException(sprite.key() + " is drawn whole"));
        double size = factor / sprite.scale();
        return "%s %d %d %d %d fill / %s %s %s %s".formatted(url(sprite), insets.top(), insets.right(), insets.bottom(),
                insets.left(), px(insets.top() * size), px(insets.right() * size), px(insets.bottom() * size),
                px(insets.left() * size));
    }

    private static String px(double value) {
        return String.format(Locale.ROOT, "%.1fpx", value);
    }
}
