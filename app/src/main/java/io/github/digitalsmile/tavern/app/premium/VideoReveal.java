package io.github.digitalsmile.tavern.app.premium;

import dev.goldberry.image.Image;
import dev.goldberry.media.MediaPlayer;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.function.Function;

/// The video of the premium card a screen shows (ADR 0073: the inspect view; ADR 0191: the deck builder's
/// preview): the card, its player, whether the video plays yet, and the portrait without the art to lay
/// over it. The card shows [#moving] only once the video plays and the overlay is made; until then its
/// still portrait stays, so the video never shows black or without its frame.
///
/// A screen keeps one per video it plays and calls it on the UI thread.
public final class VideoReveal {

    /// A premium card's moving face: its stream's player, and the portrait without the art to lay over
    /// it.
    public record Moving(MediaPlayer player, Image overlay) {

        public Moving {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(overlay, "overlay");
        }
    }

    private OptionalInt card = OptionalInt.empty();
    private Optional<MediaPlayer> player = Optional.empty();
    private boolean playing;
    private Optional<Image> overlay = Optional.empty();

    /// Plays the video of `cardId` through `play`, a [PremiumCards] player (it runs its argument once
    /// the video plays and is empty for a card without one). The note that the video plays reaches this
    /// through `update`, the screen's way to change its state (a `setState` while it is mounted), and
    /// counts only while this still shows `cardId`. What showed before is forgotten, not stopped: the
    /// screen [#end]s it first.
    ///
    /// @return whether the card has a video, so its overlay is worth asking for
    public boolean start(int cardId, Function<Runnable, Optional<MediaPlayer>> play, Consumer<Runnable> update) {
        forget();
        card = OptionalInt.of(cardId);
        player = Objects.requireNonNull(play.apply(() -> update.accept(() -> {
            if (shows(cardId)) {
                playing = true;
            }
        })), "player");
        return player.isPresent();
    }

    /// Whether this shows `cardId`: its video plays or is on its way, or the card has none.
    public boolean shows(int cardId) {
        return card.equals(OptionalInt.of(cardId));
    }

    /// The card shown, if one is.
    public OptionalInt card() {
        return card;
    }

    /// Whether the card shown has a video.
    public boolean hasVideo() {
        return player.isPresent();
    }

    /// Whether the card's video plays.
    public boolean playing() {
        return playing;
    }

    /// `image` as the overlay of `cardId`'s video, while this still shows that card; empty while a new
    /// one is being made.
    public void overlay(int cardId, Optional<Image> image) {
        if (shows(cardId)) {
            overlay = Objects.requireNonNull(image, "image");
        }
    }

    /// The card's moving face, once its video plays and its overlay is made.
    public Optional<Moving> moving() {
        return playing && overlay.isPresent() && player.isPresent()
                ? Optional.of(new Moving(player.get(), overlay.get())) : Optional.empty();
    }

    /// Lets go of the card: `stop` runs when its video was started.
    public void end(Runnable stop) {
        if (player.isPresent()) {
            stop.run();
        }
        forget();
    }

    private void forget() {
        card = OptionalInt.empty();
        player = Optional.empty();
        playing = false;
        overlay = Optional.empty();
    }
}
