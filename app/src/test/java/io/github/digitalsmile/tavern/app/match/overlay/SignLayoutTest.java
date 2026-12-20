package io.github.digitalsmile.tavern.app.match.overlay;

import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.overlay.Sign.Label;
import io.github.digitalsmile.tavern.app.match.overlay.Sign.Plate;
import io.github.digitalsmile.tavern.app.match.present.Cue;
import io.github.digitalsmile.tavern.app.match.view.PileView;
import io.github.digitalsmile.tavern.app.match.view.Scoreboard;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.app.match.view.SideBoard;
import io.github.digitalsmile.tavern.render.token.ColorTokens;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignLayoutTest {

    private static final OverlayInks INKS = OverlayInks.of(ColorTokens.bundled());
    private static final double WIDTH = 1920;
    private static final double HEIGHT = 1080;

    private static final Scoreboard BOARD = new Scoreboard(2, Optional.of(TableSide.PLAYER),
            new SideBoard(1, false, new PileView(12, PileView.EMPTY.top()), new PileView(5, PileView.EMPTY.top())),
            new SideBoard(0, true, new PileView(10, PileView.EMPTY.top()), new PileView(0, PileView.EMPTY.top())));

    private static List<Sign> signs(Scoreboard board, Moment moment) {
        return SignLayout.of(WIDTH, HEIGHT, board, moment, INKS, "PASSED");
    }

    private static Label label(List<Sign> signs, String text) {
        return signs.stream().filter(s -> s instanceof Label l && l.text().equals(text)).map(Label.class::cast)
                .findFirst().orElseThrow(() -> new AssertionError("no label " + text + " in " + signs));
    }

    @Test
    void noHandIsCountedAndTheScoresAreLeftToTheScene() {
        var signs = signs(BOARD, Moment.QUIET);
        assertTrue(signs.stream().noneMatch(s -> s instanceof Label l && l.text().contains("/")),
                "no n/10 count (ADR 0161)");
        assertEquals(2, signs.size(), "the opponent's plaque alone: no totals, crowns, coin, row totals or pile "
                + "counts, which are props");
    }

    @Test
    void aPassedSideHasItsPlaqueStampedDown() {
        var plaques = signs(BOARD, Moment.QUIET).stream()
                .filter(s -> s instanceof Label l && l.text().equals("PASSED")).toList();
        assertEquals(1, plaques.size(), "only the opponent passed");
        assertEquals(73, plaques.getFirst().y(), 1e-9, "at the top centre");
        var stamping = signs(BOARD, new Moment(Optional.empty(), Map.of(TableSide.OPPONENT, 0.0), 1, Map.of()));
        var plate = stamping.stream().filter(s -> s instanceof Plate p && p.y() == 73).map(Plate.class::cast)
                .findFirst().orElseThrow();
        assertEquals(157 * 1.6, plate.width(), 1e-9, "it starts large");
        assertEquals(0, plate.fill() >>> 24, "and transparent");
    }

    @Test
    void aBannerGoesOverEverythingInUpperCase() {
        var banner = Banner.of(new Cue.RoundStart(2), Texts.english()).orElseThrow();
        var signs = signs(BOARD, new Moment(Optional.of(new Moment.Shown(banner, 0.5)), Map.of(), 1, Map.of()));
        var title = (Label) signs.getLast();
        assertEquals("ROUND 2", title.text());
        assertEquals(WIDTH / 2, title.x(), 1e-9);
        assertEquals(0x80, title.ink() >>> 24, "half faded in");
    }

    @Test
    void thePlaqueScalesWithTheHeight() {
        var signs = SignLayout.of(1280, 720, BOARD, Moment.QUIET, INKS, "PASSED");
        var plaque = label(signs, "PASSED");
        assertEquals(640, plaque.x(), 1e-9);
        assertEquals(73 * 720 / 1080.0, plaque.y(), 1e-9);
        assertTrue(SignLayout.of(0, 0, BOARD, Moment.QUIET, INKS, "PASSED").isEmpty());
    }
}
