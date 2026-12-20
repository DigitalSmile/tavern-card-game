package io.github.digitalsmile.tavern.render.video;

import dev.goldberry.media.picture.Picture;

import java.util.List;
import java.util.Map;

/// Where premium cards' pictures come from (ADR 0072). Each frame, on the UI thread, the renderer
/// names the videos the table could play and how many it can show; the provider decides which
/// play (its policy and decoder cap) and hands over the picture each shows now. It must never block.
@FunctionalInterface
public interface VideoProvider {

    /// No videos: every premium card shows its still.
    VideoProvider NONE = (_, _, _) -> Map.of();

    /// The pictures to show now, by video key: at most `slots` of `wishes`' keys. An entry is the
    /// same [Picture] instance for as long as it is shown, since a slot uploads a picture it has not
    /// seen before (Goldberry's `PictureRenderer` tells pictures apart by identity).
    ///
    /// @param wishes  the face-up premium cards, one per video, in no particular order
    /// @param slots   how many videos the renderer can show at once
    /// @param seconds the canvas's clock
    Map<Long, Picture> pictures(List<VideoWish> wishes, int slots, double seconds);
}
