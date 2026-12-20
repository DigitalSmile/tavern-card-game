package io.github.digitalsmile.tavern.app.premium;

import dev.goldberry.media.MediaPlayer;
import dev.goldberry.media.picture.Picture;
import io.github.digitalsmile.tavern.render.video.VideoProvider;
import io.github.digitalsmile.tavern.render.video.VideoWish;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/// The premium cards as the match screen sees them (ADR 0072): which cards have a video, the
/// pictures the renderer asks for, the policy the menu sets, and the inspect view's video with its
/// sound (ADR 0073).
public interface PremiumCards extends VideoProvider {

    /// No bake: no card has a video.
    PremiumCards NONE = new PremiumCards() {
        @Override
        public Map<Long, Picture> pictures(List<VideoWish> wishes, int slots, double seconds) {
            return Map.of();
        }

        @Override
        public boolean baked() {
            return false;
        }

        @Override
        public boolean has(int cardId) {
            return false;
        }

        @Override
        public void policy(PremiumPolicy value) {
        }

        @Override
        public void stop() {
        }
    };

    /// Whether any card has a video: the menu says when none has.
    boolean baked();

    /// Whether `cardId` has a board video.
    boolean has(int cardId);

    /// Plays by `value` from the next frame, as the quality allows it.
    void policy(PremiumPolicy value);

    /// Stops the table's videos (a panel covers the board, or the screen is left).
    void stop();

    /// Plays `cardId`'s inspect stream for the inspect view, in place of any other, whatever the
    /// policy (ADR 0074); `onPlaying` runs on the UI thread once it plays. Empty for none.
    default Optional<MediaPlayer> inspect(int cardId, Runnable onPlaying) {
        return Optional.empty();
    }

    /// Pauses the inspect view's video: the card is no longer shown whole.
    default void endInspect() {
    }

    /// Plays `cardId`'s board stream, silent, for a preview of the card under the pointer in the deck
    /// builder (ADR 0191), in place of any other preview; `onPlaying` runs on the UI thread once it
    /// plays. Empty for a card without one.
    default Optional<MediaPlayer> preview(int cardId, Runnable onPlaying) {
        return Optional.empty();
    }

    /// Pauses the preview: the pointer left the card.
    default void endPreview() {
    }
}
