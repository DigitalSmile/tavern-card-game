package io.github.digitalsmile.gwent.app.match.overlay;

import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Crown;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Label;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Oval;
import io.github.digitalsmile.gwent.app.match.overlay.Sign.Plate;
import io.github.digitalsmile.gwent.app.match.present.Cue;
import io.github.digitalsmile.gwent.app.match.view.PileView;
import io.github.digitalsmile.gwent.app.match.view.Scoreboard;
import io.github.digitalsmile.gwent.app.match.view.Seat;
import io.github.digitalsmile.gwent.app.match.view.SideBoard;
import io.github.digitalsmile.gwent.app.match.view.Tally;
import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignLayoutTest {

    private static final OverlayInks INKS = OverlayInks.of(ColorTokens.bundled());
    private static final double WIDTH = 1920;
    private static final double HEIGHT = 1080;
    private static final Function<Vec3, Vec3> PROJECT = point -> BoardLayout.camera().screen(point, WIDTH / HEIGHT);

    private static final Tally TALLY = new Tally(
            Map.of(Lane.OPPONENT_RANGED, 4, Lane.OPPONENT_MELEE, 9, Lane.PLAYER_MELEE, 14, Lane.PLAYER_RANGED, 6),
            Map.of(Lane.PLAYER_HAND, 7, Lane.OPPONENT_HAND, 8));
    private static final Scoreboard BOARD = new Scoreboard(2, Optional.of(Seat.PLAYER),
            new SideBoard(1, false, new PileView(12, PileView.EMPTY.top()), new PileView(5, PileView.EMPTY.top())),
            new SideBoard(0, true, new PileView(10, PileView.EMPTY.top()), new PileView(0, PileView.EMPTY.top())));

    private static List<Sign> signs(Scoreboard board, Moment moment) {
        return SignLayout.of(WIDTH, HEIGHT, PROJECT, board, TALLY, moment, INKS, "PASSED");
    }

    private static Label label(List<Sign> signs, String text) {
        return signs.stream().filter(s -> s instanceof Label l && l.text().equals(text)).map(Label.class::cast)
                .findFirst().orElseThrow(() -> new AssertionError("no label " + text + " in " + signs));
    }

    @Test
    void theTotalsSitInTheRightColumnAndTheLeaderIsGold() {
        var signs = signs(BOARD, Moment.QUIET);
        var mine = label(signs, "20");
        var theirs = label(signs, "13");
        assertEquals(WIDTH - (1920 - 1858), mine.x(), 1e-9);
        assertEquals(698, mine.y(), 1e-9);
        assertEquals(379, theirs.y(), 1e-9);
        assertEquals(INKS.leading(), mine.ink(), "the leading score in gold");
        assertEquals(INKS.trailing(), theirs.ink(), "the trailing one cool white");
    }

    @Test
    void eachRowsTotalIsPinnedToTheEndOfItsRow() {
        var signs = signs(BOARD, Moment.QUIET);
        for (var entry : Map.of(Lane.PLAYER_MELEE, "14", Lane.PLAYER_RANGED, "6", Lane.OPPONENT_MELEE, "9").entrySet()) {
            var at = PROJECT.apply(BoardLayout.rowTotal(entry.getKey()));
            var label = label(signs, entry.getValue());
            assertEquals(at.x() * WIDTH, label.x(), 1e-6, entry.getKey().toString());
            assertEquals(at.y() * HEIGHT, label.y(), 1e-6);
        }
    }

    @Test
    void crownsAreLitForRoundsWon() {
        var crowns = signs(BOARD, Moment.QUIET).stream().filter(Crown.class::isInstance).map(Crown.class::cast).toList();
        assertEquals(4, crowns.size(), "two each");
        assertEquals(1, crowns.stream().filter(c -> c.fill() == INKS.crown()).count(), "the player's one round");
        assertTrue(crowns.stream().filter(c -> c.fill() == INKS.crown()).allMatch(c -> c.y() == 628));
    }

    @Test
    void theCoinGlowsOnThePlayersTurnAndTurnsOver() {
        var signs = signs(BOARD, Moment.QUIET);
        var ovals = signs.stream().filter(Oval.class::isInstance).map(Oval.class::cast)
                .filter(o -> o.y() == 540).toList();
        assertEquals(2, ovals.size(), "the glow and the coin");
        assertEquals(INKS.turn(), ovals.get(0).rim());
        assertEquals(INKS.player(), ovals.get(1).fill());
        var theirs = signs(BOARD.withTurn(Optional.of(Seat.OPPONENT)), new Moment(Optional.empty(), Map.of(), 0.5, Map.of()));
        var coin = theirs.stream().filter(Oval.class::isInstance).map(Oval.class::cast).filter(o -> o.y() == 540).toList();
        assertEquals(1, coin.size(), "no glow on the opponent's turn");
        assertEquals(INKS.opponent(), coin.getFirst().fill());
        assertTrue(coin.getFirst().rx() < coin.getFirst().ry() * 0.2, "edge on, half way through its turn");
    }

    @Test
    void handsAndPilesAreCounted() {
        var signs = signs(BOARD, Moment.QUIET);
        assertEquals(1050, label(signs, "7/10").y(), 1e-9);
        assertEquals(30, label(signs, "8/10").y(), 1e-9);
        var deck = label(signs, "12");
        assertTrue(deck.x() > WIDTH / 2 && deck.y() > HEIGHT / 2, "the player's deck, bottom right");
        assertTrue(label(signs, "5").x() < WIDTH / 2, "the player's graveyard, left");
    }

    @Test
    void aPassedSideHasItsPlaqueStampedDown() {
        var plaques = signs(BOARD, Moment.QUIET).stream()
                .filter(s -> s instanceof Label l && l.text().equals("PASSED")).toList();
        assertEquals(1, plaques.size(), "only the opponent passed");
        assertEquals(73, plaques.getFirst().y(), 1e-9, "at the top centre");
        var stamping = signs(BOARD, new Moment(Optional.empty(), Map.of(Seat.OPPONENT, 0.0), 1, Map.of()));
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
    void theColumnKeepsToTheRightEdgeAndScalesWithTheHeight() {
        var signs = SignLayout.of(1280, 720, point -> BoardLayout.camera().screen(point, 1280 / 720.0), BOARD, TALLY,
                Moment.QUIET, INKS, "PASSED");
        var mine = label(signs, "20");
        assertEquals(1280 - 62 * 720 / 1080.0, mine.x(), 1e-9);
        assertEquals(698 * 720 / 1080.0, mine.y(), 1e-9);
        assertTrue(SignLayout.of(0, 0, PROJECT, BOARD, TALLY, Moment.QUIET, INKS, "PASSED").isEmpty());
    }
}
