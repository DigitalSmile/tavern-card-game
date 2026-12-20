package io.github.digitalsmile.tavern.app.card.face;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FaceAssetsTest {

    @Test
    void thePropertyWinsOverTheEnvironment(@TempDir Path property, @TempDir Path environment) {
        var found = FaceAssets.locate(Map.of(FaceAssets.PROPERTY, property.toString())::get,
                Map.of(FaceAssets.ENVIRONMENT, environment.toString())::get);
        assertEquals(Optional.of(new FaceAssets(property)), found);
        assertEquals(Optional.of(new FaceAssets(environment)),
                FaceAssets.locate(_ -> null, Map.of(FaceAssets.ENVIRONMENT, environment.toString())::get));
    }

    @Test
    void aNamedDumpThatIsNotThereIsNone(@TempDir Path dir) {
        assertTrue(FaceAssets.locate(Map.of(FaceAssets.PROPERTY, dir.resolve("missing").toString())::get, _ -> null)
                .isEmpty());
    }

    @Test
    void artAndTheFrameSetAreFoundWhereTheGrabberPutsThem(@TempDir Path dir) throws IOException {
        var assets = new FaceAssets(dir);
        assertTrue(assets.art(7).isEmpty());
        assertTrue(assets.atlas().isEmpty());
        Files.createDirectories(dir.resolve("art/max"));
        Files.writeString(dir.resolve("art/max/7.png"), "x");
        Files.createDirectories(dir.resolve("atlas"));
        Files.writeString(dir.resolve("atlas/manifest.json"), "{}");
        assertEquals(Optional.of(dir.resolve("art/max/7.png")), assets.art(7));
        assertEquals(Optional.of(dir.resolve("atlas")), assets.atlas());
        assertTrue(assets.frameAtlas().isEmpty(), "a manifest that does not read is no frame set");
    }
}
