package io.github.digitalsmile.gwent.app.match.overlay;

import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.present.Cue;
import io.github.digitalsmile.gwent.app.match.view.Seat;
import io.github.digitalsmile.gwent.render.motion.MotionTokens;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnnouncementsTest {

    private final Announcements announcements = new Announcements(MotionTokens.bundled());

    @Test
    void nothingFiredIsQuiet() {
        assertEquals(Moment.QUIET, announcements.at(5));
    }

    @Test
    void aNewerBannerReplacesTheOneUpAndGoesAwayAfterItsTime() {
        announcements.fire(List.of(new Cue.Coin(Seat.PLAYER)), 10, Texts.english());
        assertEquals("You go first", announcements.at(10.5).banner().orElseThrow().banner().title());
        announcements.fire(List.of(new Cue.RoundStart(1)), 11, Texts.english());
        assertEquals("Round 1", announcements.at(11.1).banner().orElseThrow().banner().title());
        assertEquals(1, announcements.at(11.5).banner().orElseThrow().alpha());
        assertEquals(Optional.empty(), announcements.at(12).banner(), "0.2 + 0.6 + 0.2 seconds");
    }

    @Test
    void passesStampTheCoinTurnsAndTheWinnersCrownLights() {
        announcements.fire(List.of(new Cue.Pass(Seat.OPPONENT), new Cue.Turn(Seat.PLAYER)), 2, Texts.english());
        var moment = announcements.at(2.15);
        assertEquals(0.5, moment.stamp(Seat.OPPONENT), 1e-9, "half way through 300 ms");
        assertEquals(1, moment.stamp(Seat.PLAYER), "the player did not pass");
        assertEquals(0.375, moment.coin(), 1e-9, "turning for 400 ms");
        announcements.fire(List.of(new Cue.ScoreCompare(Optional.of(Seat.PLAYER))), 3, Texts.english());
        assertEquals(0.5, announcements.at(3.3).compare(Seat.PLAYER), 1e-9, "the winner's medallion, 600 ms");
        assertEquals(1, announcements.at(3.3).compare(Seat.OPPONENT));
        announcements.fire(List.of(new Cue.RoundOver(1, 5, 3, Optional.of(Seat.PLAYER), 1, 0)), 3.6, Texts.english());
        assertEquals(1, announcements.at(3.95).ignite(Seat.PLAYER), "the banner lights no crown");
        announcements.fire(List.of(new Cue.Crowns(List.of(Seat.PLAYER), 1, 0)), 5.1, Texts.english());
        assertEquals(0.5, announcements.at(5.45).ignite(Seat.PLAYER), 1e-9);
        assertEquals(1, announcements.at(5.45).ignite(Seat.OPPONENT));
        assertEquals(1, announcements.at(9).stamp(Seat.OPPONENT));
    }

    @Test
    void theSpeedSettingShortensEveryClip() {
        var fast = new Announcements(MotionTokens.bundled().withSpeed(2));
        fast.fire(List.of(new Cue.Turn(Seat.OPPONENT)), 0, Texts.english());
        assertEquals(1, fast.at(0.2).coin());
        assertTrue(fast.at(0.46).banner().isEmpty(), "0.9 s at ×2");
    }

    @Test
    void clearingForgetsEverything() {
        announcements.fire(List.of(new Cue.Pass(Seat.PLAYER), new Cue.Turn(Seat.PLAYER)), 1, Texts.english());
        announcements.clear();
        assertEquals(Moment.QUIET, announcements.at(1.1));
    }
}
