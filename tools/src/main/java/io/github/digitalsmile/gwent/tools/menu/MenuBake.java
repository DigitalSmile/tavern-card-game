package io.github.digitalsmile.gwent.tools.menu;

import io.github.digitalsmile.gwent.json.JsonArray;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonWriter;
import io.github.digitalsmile.gwent.render.menu.BackdropManifest;
import io.github.digitalsmile.gwent.tools.atlas.bake.PngFiles;
import io.github.digitalsmile.gwent.tools.cli.UsageException;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/// `gwent-tools menu` (ADR 0129): the owner's backdrops prepared for the menus, each copied under
/// its key with the extension its bytes call for, a [BackdropMask] beside it at a quarter of its
/// size, and [BackdropManifest#FILE] listing them.
public final class MenuBake {

    /// How much smaller the mask is than the picture, each way.
    static final int MASK_SCALE = 4;
    /// The downloads' names: `Main_menu_bg_A_-_Tavern at night.png`.
    private static final Pattern DOWNLOAD = Pattern.compile("^Main_menu_bg_[A-Za-z0-9]+_-_");

    private final MenuConfig config;
    private final PrintStream out;

    public MenuBake(MenuConfig config, PrintStream out) {
        this.config = config;
        this.out = out;
    }

    /// Prepares every backdrop; returns the exit status.
    public int run() throws IOException {
        if (!Files.isDirectory(config.source())) {
            throw new UsageException("no backdrops at " + config.source());
        }
        List<Path> sources;
        try (var files = Files.list(config.source())) {
            sources = files.filter(file -> file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png")
                            || file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jpg"))
                    .sorted().toList();
        }
        if (sources.isEmpty()) {
            throw new UsageException("no pictures in " + config.source());
        }
        var folder = config.art().resolve(BackdropManifest.FOLDER);
        Files.createDirectories(folder);
        var entries = new ArrayList<JsonValue>();
        for (var source : sources) {
            var name = name(source.getFileName().toString());
            var key = key(name);
            var bytes = Files.readAllBytes(source);
            var picture = key + (jpeg(bytes) ? ".jpg" : ".png");
            var part = folder.resolve(picture + ".part");
            Files.write(part, bytes);
            Files.move(part, folder.resolve(picture), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            var image = PngFiles.read(source);
            var mask = key + "-mask.png";
            PngFiles.write(mask(image, StillAreas.of(key)), folder.resolve(mask));
            entries.add(JsonObject.builder()
                    .put("key", key)
                    .put("name", name)
                    .put("source", config.source().relativize(source).toString())
                    .put("picture", picture)
                    .put("mask", mask)
                    .put("size", JsonArray.ofLongs(List.of(image.getWidth(), image.getHeight())))
                    .put("mask_size", JsonArray.ofLongs(List.of(image.getWidth() / MASK_SCALE,
                            image.getHeight() / MASK_SCALE)))
                    .build());
            out.printf("%-28s %d × %d, %s%n", key, image.getWidth(), image.getHeight(), picture);
        }
        var manifest = JsonObject.builder()
                .put("schema", BackdropManifest.SCHEMA)
                .put("made", LocalDate.now().toString())
                .put("note", "The menus' backdrops (ADR 0129), made by gwent-tools menu from assets-local/menu. Paths are "
                        + "relative to this folder. A mask is a quarter of its picture's size: red the flames, green "
                        + "the firelight, blue the big fires' share of it (ADR 0131).")
                .put("backdrops", new JsonArray(entries))
                .build();
        JsonWriter.writeFile(folder.resolve(BackdropManifest.FILE), manifest);
        out.printf("%d backdrops in %s%n", entries.size(), folder);
        return 0;
    }

    /// `Tavern at night` from `Main_menu_bg_A_-_Tavern at night.png`; `Traveller's camp at dawn`
    /// from `…Traveller_s_camp at dawn.png`.
    static String name(String file) {
        var stem = file.substring(0, file.lastIndexOf('.'));
        return DOWNLOAD.matcher(stem).replaceFirst("").replace("_s_", "'s_").replace('_', ' ').strip();
    }

    /// `travellers-camp-at-dawn`.
    static String key(String name) {
        return name.toLowerCase(Locale.ROOT).replace("'", "").replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }

    /// Whether `bytes` are a JPEG file (its start of image marker).
    static boolean jpeg(byte[] bytes) {
        return bytes.length > 2 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8;
    }

    /// The mask of `image`: its pixels averaged in [#MASK_SCALE] squares, then [BackdropMask], nothing
    /// moving in the areas `still`.
    static BufferedImage mask(BufferedImage image, List<StillAreas.Area> still) {
        int width = image.getWidth() / MASK_SCALE;
        int height = image.getHeight() / MASK_SCALE;
        var small = new int[width * height];
        var row = new int[image.getWidth() * MASK_SCALE];
        for (int y = 0; y < height; y++) {
            image.getRGB(0, y * MASK_SCALE, image.getWidth(), MASK_SCALE, row, 0, image.getWidth());
            for (int x = 0; x < width; x++) {
                int red = 0;
                int green = 0;
                int blue = 0;
                for (int dy = 0; dy < MASK_SCALE; dy++) {
                    for (int dx = 0; dx < MASK_SCALE; dx++) {
                        int argb = row[dy * image.getWidth() + x * MASK_SCALE + dx];
                        red += argb >>> 16 & 0xFF;
                        green += argb >>> 8 & 0xFF;
                        blue += argb & 0xFF;
                    }
                }
                int count = MASK_SCALE * MASK_SCALE;
                small[y * width + x] = 0xFF000000 | red / count << 16 | green / count << 8 | blue / count;
            }
        }
        var mask = BackdropMask.of(small, width, height, still);
        var out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, width, height, mask, 0, width);
        return out;
    }
}
