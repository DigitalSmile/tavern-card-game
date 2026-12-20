package io.github.digitalsmile.tavern.tools.menu;

import io.github.digitalsmile.tavern.render.menu.BackdropManifest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// `tavern-tools menu` (ADR 0129): the downloads named and keyed, copied under the extension their
/// bytes call for, masked, listed.
class MenuBakeTest {

    @TempDir
    Path root;

    @Test
    void theDownloadsAreNamedAndKeyed() {
        assertEquals("Tavern at night", MenuBake.name("Main_menu_bg_A_-_Tavern at night.png"));
        assertEquals("Traveller's camp at dawn", MenuBake.name("Main_menu_bg_C_-_Traveller_s_camp at dawn.png"));
        assertEquals("travellers-camp-at-dawn", MenuBake.key("Traveller's camp at dawn"));
        assertEquals("Garden", MenuBake.name("Garden.jpg"));
        assertTrue(MenuBake.jpeg(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}));
        assertTrue(!MenuBake.jpeg(new byte[]{(byte) 0x89, 'P', 'N', 'G'}));
    }

    @Test
    void theBakerPrefersPrivateDefaultsAndAcceptsLegacyOrExplicitPaths() throws IOException {
        var local = new MenuConfig(root.resolve("assets-local/menu"), root.resolve("assets-local/game"));
        assertEquals(local, MenuConfig.fromArgs(List.of(), root));
        var legacy = new MenuConfig(Files.createDirectories(root.resolve("assets/menu")),
                Files.createDirectories(root.resolve("assets/game")));
        assertEquals(legacy, MenuConfig.fromArgs(List.of(), root));

        Files.createDirectories(local.source());
        Files.createDirectories(local.art());
        assertEquals(local, MenuConfig.fromArgs(List.of(), root));
        assertEquals(legacy, MenuConfig.fromArgs(List.of("--source", legacy.source().toString(),
                "--art", legacy.art().toString()), root));
    }

    @Test
    void eachBackdropIsCopiedMaskedAndListedInTheOrderOfItsName() throws IOException {
        var source = Files.createDirectories(root.resolve("menu-source"));
        picture(source.resolve("Main_menu_bg_B_-_War camp at dusk.png"), "jpeg");
        picture(source.resolve("Main_menu_bg_A_-_Tavern at night.png"), "png");
        var art = root.resolve("game");
        var log = new ByteArrayOutputStream();
        assertEquals(0, new MenuBake(new MenuConfig(source, art), new PrintStream(log)).run());
        var folder = art.resolve(BackdropManifest.FOLDER);
        assertTrue(Files.isRegularFile(folder.resolve("war-camp-at-dusk.jpg")), "JPEG bytes under a .jpg name");
        assertTrue(Files.isRegularFile(folder.resolve("tavern-at-night.png")));
        var mask = ImageIO.read(folder.resolve("tavern-at-night-mask.png").toFile());
        assertEquals(List.of(16, 8), List.of(mask.getWidth(), mask.getHeight()), "a quarter of the picture");
        assertTrue((mask.getRGB(10, 4) >>> 16 & 0xFF) > 200, "the flame in it");
        var manifest = BackdropManifest.read(art).orElseThrow();
        assertEquals(List.of("tavern-at-night", "war-camp-at-dusk"),
                manifest.backdrops().stream().map(backdrop -> backdrop.key()).toList());
        assertEquals("Tavern at night", manifest.backdrops().getFirst().name());
    }

    /// A 64 × 32 night with a flame in its right half, written as `format`.
    private static void picture(Path file, String format) throws IOException {
        var image = new BufferedImage(64, 32, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) {
                image.setRGB(x, y, x >= 36 && x < 48 && y >= 12 && y < 24 ? 0xFFD070 : 0x141018);
            }
        }
        ImageIO.write(image, format, file.toFile());
    }
}
