package io.github.digitalsmile.tavern.tools.atlas.preview;

import io.github.digitalsmile.tavern.faces.atlas.AtlasKind;
import io.github.digitalsmile.tavern.faces.atlas.AtlasManifest;
import io.github.digitalsmile.tavern.faces.atlas.AtlasPage;
import io.github.digitalsmile.tavern.faces.atlas.BakedPiece;
import io.github.digitalsmile.tavern.faces.atlas.BakedSprite;
import io.github.digitalsmile.tavern.faces.atlas.Layer;
import io.github.digitalsmile.tavern.faces.geom.Rect;
import io.github.digitalsmile.tavern.faces.layout.FaceSample;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.tools.atlas.Pictures;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FacePreviewTest {

    @Test
    void drawsEachPieceOverItsCardRectangleAndListsWhatIsLacking() {
        // A 4 × 2 page: red on the left half, green on the right.
        var page = Pictures.with(4, 2, Pictures.RED, new Rect(0, 0, 2, 2));
        for (int y = 0; y < 2; y++) {
            page.set(2, y, Pictures.GREEN);
            page.set(3, y, Pictures.GREEN);
        }
        var border = new BakedSprite("border.bronze", AtlasKind.FRAME, List.of(
                new BakedPiece(0, new Rect(0, 0, 2, 2), Optional.of(new Rect(0, 0, 100, 100))),
                new BakedPiece(0, new Rect(2, 0, 2, 2), Optional.of(new Rect(892, 1324, 100, 100)))),
                Optional.of(Layer.BORDER), "border.png");
        var manifest = new AtlasManifest(0, List.of(new AtlasPage(AtlasKind.FRAME, 0, "frame-0.png", 4, 2)),
                List.of(border), new TreeMap<>());
        var image = page.toImage();
        var preview = new FacePreview(manifest, (atlas, index) -> image);

        var unit = new FaceSample(Faction.NEUTRAL, CardType.UNIT, CardColor.BRONZE, Rarity.COMMON, 1, 0, 4, Optional.empty());
        var face = preview.draw(unit, Optional.empty(), 0.5);

        assertEquals(496, face.image().getWidth());
        assertEquals(712, face.image().getHeight());
        assertEquals(Pictures.RED, face.image().getRGB(20, 20));
        assertEquals(Pictures.GREEN, face.image().getRGB(480, 700));
        assertTrue(face.missing().contains("power.1"));
        assertFalse(face.missing().contains("border.bronze"));
    }
}
