package io.github.digitalsmile.tavern.tools.atlas.catalog;

import io.github.digitalsmile.tavern.faces.atlas.AtlasKind;
import io.github.digitalsmile.tavern.faces.atlas.Layer;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpriteSpecTest {

    @Test
    void aFaceLayerIsInCardSpaceAndNeedsASource() {
        assertTrue(SpriteSpec.layer("border.gold", AtlasKind.FRAME, Layer.BORDER, Path.of("a.png")).cardSpace());
        assertThrows(IllegalArgumentException.class,
                () -> new SpriteSpec("x", AtlasKind.FRAME, Optional.of(Layer.BORDER), false, List.of(Path.of("a.png"))));
        assertThrows(IllegalArgumentException.class,
                () -> new SpriteSpec("x", AtlasKind.ICONS, Optional.empty(), false, List.of()));
    }
}
