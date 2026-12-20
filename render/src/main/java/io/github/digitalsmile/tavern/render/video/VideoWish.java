package io.github.digitalsmile.tavern.render.video;

/// A face-up premium card on the table that could play its video this frame (ADR 0072), with what
/// a playback policy weighs: whether the player is looking at it and how near it is.
///
/// @param key      the video's key ([io.github.digitalsmile.tavern.render.card.CardPremium#video])
/// @param hovered  the pointer is on it
/// @param effect   an effect is playing on it (a card just played, a target hit)
/// @param distance from the eye, in world units: nearer cards are bigger on the screen
public record VideoWish(long key, boolean hovered, boolean effect, float distance) {

    public VideoWish {
        if (key == 0) {
            throw new IllegalArgumentException("a wish without a video");
        }
        if (!(distance >= 0)) {
            throw new IllegalArgumentException("distance " + distance);
        }
    }

    /// The more salient of two wishes for the same video.
    public VideoWish merge(VideoWish other) {
        if (other.key != key) {
            throw new IllegalArgumentException("two videos: " + key + ", " + other.key);
        }
        return new VideoWish(key, hovered || other.hovered, effect || other.effect, Math.min(distance, other.distance));
    }

    /// Whether the player is looking at it: hovered, or an effect plays on it.
    public boolean focused() {
        return hovered || effect;
    }
}
