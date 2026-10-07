package io.github.digitalsmile.gwent.app.premium;

import dev.goldberry.gpu.video.VideoImage;
import dev.goldberry.media.MediaPlayer;
import io.github.digitalsmile.gwent.render.video.VideoProvider;
import io.github.digitalsmile.gwent.render.video.VideoWish;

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
        public Map<Long, VideoImage> pictures(List<VideoWish> wishes, int slots, double seconds) {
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
}
