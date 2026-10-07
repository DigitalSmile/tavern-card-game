package io.github.digitalsmile.gwent.app.premium;

import dev.goldberry.gpu.video.VideoImage;
import io.github.digitalsmile.gwent.render.video.VideoProvider;
import io.github.digitalsmile.gwent.render.video.VideoWish;

import java.util.List;
import java.util.Map;

/// The premium cards as the match screen sees them (ADR 0072): which cards have a video, the
/// pictures the renderer asks for, and the policy the menu sets.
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

    /// Stops every video (the screen is left).
    void stop();
}
