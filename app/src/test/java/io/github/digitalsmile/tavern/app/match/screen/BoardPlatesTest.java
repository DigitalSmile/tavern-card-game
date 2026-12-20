package io.github.digitalsmile.tavern.app.match.screen;

import io.github.digitalsmile.tavern.app.theme.TavernStyle;
import io.github.digitalsmile.tavern.app.theme.kit.KitPlate;
import io.github.digitalsmile.tavern.app.theme.kit.KitSprite;
import io.github.digitalsmile.tavern.app.theme.kit.KitSprite.Insets;
import io.github.digitalsmile.tavern.app.theme.kit.UiKit;
import io.github.digitalsmile.tavern.render.scene.BoardScene;
import io.github.digitalsmile.tavern.render.token.ColorTokens;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The kit's plates painted over the board (ADR 0164, GB-032).
class BoardPlatesTest {

    private static KitSprite sprite(String key, int width, int height, double scale, Insets slice) {
        return new KitSprite(key, Path.of(key + ".png"), width, height, scale, Optional.of(slice));
    }

    private static final KitSprite NAME = sprite(BoardPlates.NAME, 995, 113, 2, new Insets(64, 22, 64, 22));
    private static final KitSprite PANEL = sprite(BoardPlates.ABILITY, 197, 186, 1, new Insets(22, 22, 22, 22));
    private static final KitSprite PLAQUE = sprite(BoardPlates.CAPTION, 284, 206, 2, new Insets(44, 44, 44, 44));

    @Test
    void eachPlateWearsItsSpriteOfTheKit() {
        var kit = new UiKit(Map.of(NAME.key(), NAME, PANEL.key(), PANEL, PLAQUE.key(), PLAQUE));
        var plates = BoardPlates.of(Optional.of(kit));
        assertEquals(NAME, plates.name().orElseThrow().sprite());
        assertEquals(PANEL, plates.ability().orElseThrow().sprite());
        assertEquals(PLAQUE, plates.caption().orElseThrow().sprite());
        assertEquals(BoardPlates.NONE, BoardPlates.of(Optional.empty()), "no kit: plates drawn from colours");
        assertThrows(IllegalArgumentException.class, () -> BoardPlates.of(new UiKit(Map.of(NAME.key(), NAME))));
    }

    @Test
    void theNamePlateIsDrawnAtTheSpritesProportionsAsTallAsThePlate() {
        var plate = new KitPlate(NAME, Optional::empty);
        double factor = BoardPlates.fitted(plate, 28.25);
        assertEquals(0.5, factor, 1e-9, "113 pixels at 2× are 56.5 layout pixels");
        var sides = plate.sides(factor);
        assertEquals(5.5, sides.top(), 1e-9, "its rims at half their layout size");
        assertEquals(16, sides.left(), 1e-9, "the pointed ends keep their length for that height");
    }

    @Test
    void aBoxsFrameStandsInsideThePaddingRoundItsText() {
        var panel = new KitPlate(PANEL, Optional::empty);
        var sides = panel.sides(BoardPlates.framing(panel, 10));
        assertEquals(10 * BoardPlates.FRAME, sides.left(), 1e-9);
        var plaque = new KitPlate(PLAQUE, Optional::empty);
        assertEquals(10 * BoardPlates.FRAME, plaque.sides(BoardPlates.framing(plaque, 10)).top(), 1e-9,
                "the 2× plaque too");
    }

    @Test
    void theNamesPaddingLeavesRoomForThePointedEnds() {
        var labels = new CardLabels(BoardScene::board, Map::of, LabelInks.of(ColorTokens.bundled()));
        var plain = new CardTags(labels);
        assertEquals(9, plain.namePad(15, 22.5), 1e-9, "drawn from colours: 0.6 of the font");
        var kit = new CardTags(labels, _ -> "", new BoardPlates(Optional.of(new KitPlate(NAME, Optional::empty)),
                Optional.empty(), Optional.empty()));
        double ends = new KitPlate(NAME, Optional::empty).sides(BoardPlates.fitted(new KitPlate(NAME, Optional::empty),
                22.5)).left();
        assertEquals(ends + 15 * 0.25, kit.namePad(15, 22.5), 1e-9);
        assertTrue(kit.namePad(15, 22.5) > ends, "the name clears the ends");
    }

    @Test
    void theArtSetsKitHasThePlates() {
        var kit = TavernStyle.kit();
        assumeTrue(kit.isPresent(), "no art set");
        var plates = BoardPlates.of(kit);
        assertTrue(plates.name().isPresent() && plates.ability().isPresent() && plates.caption().isPresent());
    }
}
