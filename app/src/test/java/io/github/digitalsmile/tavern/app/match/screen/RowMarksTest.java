package io.github.digitalsmile.tavern.app.match.screen;

import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.camera.Camera;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.sign.SignArrangement;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The rows a row question accepts, outlined where the board draws them, and the coin's caption under
/// the coin (ADR 0125).
class RowMarksTest {

    private static final Camera CAMERA = BoardLayout.camera();
    private static final double ASPECT = 16 / 9.0;

    @Test
    void eachAcceptedRowIsOutlinedAroundItsAreaAndTheHoveredOneIsSaidSo() {
        var marks = new RowMarks(() -> CAMERA, () -> Set.of(Lane.PLAYER_RANGED, Lane.OPPONENT_MELEE),
                () -> Optional.of(Lane.PLAYER_RANGED), 0xFFFFE9A8);
        var outlines = marks.outlines(ASPECT);
        assertEquals(List.of(Lane.OPPONENT_MELEE, Lane.PLAYER_RANGED), outlines.stream().map(RowMarks.Outline::lane).toList());
        assertFalse(outlines.getFirst().hovered());
        assertTrue(outlines.getLast().hovered());
        var ranged = outlines.getLast().corners();
        var middle = CAMERA.screen(new Vec3(0, 0, BoardLayout.laneZ(Lane.PLAYER_RANGED)), ASPECT);
        double left = ranged.stream().mapToDouble(Vec3::x).min().orElseThrow();
        double right = ranged.stream().mapToDouble(Vec3::x).max().orElseThrow();
        double top = ranged.stream().mapToDouble(Vec3::y).min().orElseThrow();
        double bottom = ranged.stream().mapToDouble(Vec3::y).max().orElseThrow();
        assertTrue(left < middle.x() && middle.x() < right && top < middle.y() && middle.y() < bottom,
                "the row's middle lies inside its outline");
        assertTrue(outlines.getFirst().corners().getFirst().y() < top, "the enemy's row is further up the screen");
    }

    @Test
    void noRowsNoOutlines() {
        assertTrue(new RowMarks(() -> CAMERA, Set::of, Optional::empty, 0xFFFFFFFF).outlines(ASPECT).isEmpty());
    }

    @Test
    void theCoinsCaptionStandsJustRightOfTheCoinOnlyWhileItHasLines() {
        var lines = new ArrayList<String>();
        var caption = new CoinCaption(() -> CAMERA, () -> lines, () -> false, CoinCaption.Inks.DEFAULT);
        assertTrue(caption.anchor(ASPECT).isEmpty(), "nothing to say");
        lines.add("End turn");
        var at = caption.anchor(ASPECT).orElseThrow();
        var coin = CAMERA.screen(SignArrangement.coinAt(), ASPECT);
        assertEquals(coin.y(), at.y(), 0.01, "level with the coin");
        assertTrue(at.x() > coin.x(), "right of it");
        assertTrue(at.x() - coin.x() < 0.05, "just right of it");
    }
}
