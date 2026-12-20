package io.github.digitalsmile.tavern.app.premium;

import dev.goldberry.media.MediaPlayer;
import dev.goldberry.media.PlaybackState;
import dev.goldberry.media.io.Source;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/// The inspect view's video (ADR 0073): one player for the inspect stream (AV1 at 558 × 800 with its
/// sound, ADR 0016), looping, opened when a premium card is shown whole and paused when it is not.
/// The view shows it once it plays, so the still stays until the first picture is there. Confined to
/// the UI thread; the player reports on its own threads, and `ui` brings that back.
public final class InspectVideo implements AutoCloseable {

    /// The sound's volume: under the game's own sounds to come.
    public static final float VOLUME = 0.6f;

    private final IntFunction<Optional<Path>> streams;
    private final Supplier<MediaPlayer> players;
    private final Executor ui;
    private final float volume;
    private MediaPlayer player;
    private AutoCloseable listening;
    /// Which showing the player serves: a later one, or a stop, makes an earlier one's news stale.
    private long showing;
    /// Whether this showing has been announced as playing.
    private boolean announced;

    /// @param streams each card's inspect stream, empty for one not baked
    /// @param players makes the player, once
    /// @param ui      runs on the UI thread
    public InspectVideo(IntFunction<Optional<Path>> streams, Supplier<MediaPlayer> players, Executor ui) {
        this(streams, players, ui, VOLUME);
    }

    /// A player at `volume`, 0 for a silent one: the deck builder's preview (ADR 0191).
    public InspectVideo(IntFunction<Optional<Path>> streams, Supplier<MediaPlayer> players, Executor ui,
                        float volume) {
        this.streams = Objects.requireNonNull(streams, "streams");
        this.players = Objects.requireNonNull(players, "players");
        this.ui = Objects.requireNonNull(ui, "ui");
        if (!(volume >= 0 && volume <= 1)) {
            throw new IllegalArgumentException("a volume of " + volume);
        }
        this.volume = volume;
    }

    /// Plays `cardId`'s inspect stream from its start, in place of what played; `onPlaying` runs on
    /// the UI thread once it plays. Empty, and nothing plays, for a card without one.
    public Optional<MediaPlayer> play(int cardId, Runnable onPlaying) {
        stop();
        var stream = streams.apply(cardId);
        if (stream.isEmpty()) {
            return Optional.empty();
        }
        if (player == null) {
            player = players.get();
            player.setLooping(true);
            player.setVolume(volume);
        }
        long current = ++showing;
        announced = false;
        listening = player.onStatus(status -> {
            if (status.state() == PlaybackState.PLAYING) {
                ui.execute(() -> {
                    if (showing == current && !announced) {
                        announced = true;
                        onPlaying.run();
                    }
                });
            }
        });
        player.open(Source.of(stream.get()));
        return Optional.of(player);
    }

    /// Pauses what plays: the card is no longer shown whole.
    public void stop() {
        showing++;
        closeListener();
        if (player != null) {
            player.pause();
        }
    }

    @Override
    public void close() {
        stop();
        if (player != null) {
            player.close();
            player = null;
        }
    }

    private void closeListener() {
        if (listening != null) {
            try {
                listening.close();
            } catch (Exception e) {
                // A listener that cannot be removed only hears a showing that is over; it is ignored.
            }
            listening = null;
        }
    }
}
