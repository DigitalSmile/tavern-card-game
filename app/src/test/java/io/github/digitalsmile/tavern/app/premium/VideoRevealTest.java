package io.github.digitalsmile.tavern.app.premium;

import dev.goldberry.image.Image;
import dev.goldberry.media.MediaPlayer;
import dev.goldberry.media.audio.SilentAudioSink;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VideoRevealTest {

    private static final Image OVERLAY = Image.ofArgb(2, 3, new int[6]);

    private final MediaPlayer player = MediaPlayer.builder().sink(SilentAudioSink::new).build();
    /// The notes that a video plays, kept until the test delivers them, as a player's UI-thread call would.
    private final List<Runnable> playingNotes = new ArrayList<>();
    private final AtomicInteger updates = new AtomicInteger();
    private final VideoReveal reveal = new VideoReveal();

    @AfterEach
    void closePlayer() {
        player.close();
    }

    @Test
    void theVideoShowsOnlyOnceItPlaysAndItsOverlayIsMade() {
        assertTrue(reveal.start(7, this::play, this::update));
        assertTrue(reveal.shows(7));
        assertEquals(OptionalInt.of(7), reveal.card());
        assertTrue(reveal.hasVideo());
        assertTrue(reveal.moving().isEmpty(), "neither plays nor has its frame");
        reveal.overlay(7, Optional.of(OVERLAY));
        assertTrue(reveal.moving().isEmpty(), "framed but not playing");
        playingNotes.forEach(Runnable::run);
        assertEquals(1, updates.get(), "the note reaches the screen's state");
        assertTrue(reveal.playing());
        var moving = reveal.moving().orElseThrow();
        assertSame(player, moving.player());
        assertSame(OVERLAY, moving.overlay());
        reveal.overlay(7, Optional.empty());
        assertTrue(reveal.moving().isEmpty(), "a new frame on its way hides the video again");
    }

    @Test
    void notesForACardNoLongerShownAreIgnored() {
        reveal.start(7, this::play, this::update);
        var stale = List.copyOf(playingNotes);
        reveal.end(() -> {
        });
        reveal.start(8, this::play, this::update);
        reveal.overlay(7, Optional.of(OVERLAY));
        stale.forEach(Runnable::run);
        assertFalse(reveal.playing(), "the first card's note");
        assertTrue(reveal.shows(8));
        reveal.overlay(8, Optional.of(OVERLAY));
        assertTrue(reveal.moving().isEmpty(), "the first card's overlay was not kept");
    }

    @Test
    void endingStopsOnlyAStartedVideo() {
        var stops = new AtomicInteger();
        assertFalse(reveal.start(5, _ -> Optional.empty(), this::update), "a card without a video");
        assertTrue(reveal.shows(5), "is still the card shown");
        assertFalse(reveal.hasVideo());
        reveal.end(stops::incrementAndGet);
        assertEquals(0, stops.get());
        assertTrue(reveal.card().isEmpty());
        reveal.start(7, this::play, this::update);
        playingNotes.forEach(Runnable::run);
        reveal.overlay(7, Optional.of(OVERLAY));
        reveal.end(stops::incrementAndGet);
        assertEquals(1, stops.get());
        assertFalse(reveal.playing());
        assertTrue(reveal.moving().isEmpty());
        assertFalse(reveal.shows(7));
    }

    private Optional<MediaPlayer> play(Runnable onPlaying) {
        playingNotes.add(onPlaying);
        return Optional.of(player);
    }

    private void update(Runnable change) {
        updates.incrementAndGet();
        change.run();
    }
}
