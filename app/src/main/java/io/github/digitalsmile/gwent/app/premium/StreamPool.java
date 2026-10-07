package io.github.digitalsmile.gwent.app.premium;

import dev.goldberry.gpu.video.VideoImage;
import dev.goldberry.media.picture.Picture;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/// The decoder pool (ADR 0072; plan section 8): a decoder per video playing, at most [#cap()] of
/// them. A video no longer asked for pauses its decoder and parks it for the next one; parked decoders
/// beyond the cap are closed. Each picture becomes one [VideoImage], kept while it is shown, since a
/// video slot uploads an image it has not seen, by identity. Confined to the UI thread.
public final class StreamPool implements AutoCloseable {

    private final Supplier<VideoDecoder> decoders;
    private final Function<Picture, VideoImage> images;
    private final int cap;
    private final Map<Long, Playing> playing = new HashMap<>();
    private final ArrayDeque<VideoDecoder> parked = new ArrayDeque<>();
    private int opened;

    /// @param decoders makes a decoder when none is parked
    /// @param images   turns a picture into the GPU's image
    /// @param cap      the most decoders at once
    public StreamPool(Supplier<VideoDecoder> decoders, Function<Picture, VideoImage> images, int cap) {
        this.decoders = Objects.requireNonNull(decoders, "decoders");
        this.images = Objects.requireNonNull(images, "images");
        if (cap < 0) {
            throw new IllegalArgumentException("a cap of " + cap);
        }
        this.cap = cap;
    }

    /// A pool of Goldberry players.
    public static StreamPool players(int cap) {
        return new StreamPool(PlayerDecoder::new, Pictures::image, cap);
    }

    public int cap() {
        return cap;
    }

    /// Plays `wanted` (video key → stream), the first [#cap()] of them, and stops the rest; the
    /// pictures each shows now, for those that have decoded one.
    public Map<Long, VideoImage> play(Map<Long, Path> wanted) {
        var chosen = new LinkedHashMap<Long, Path>();
        for (var entry : wanted.entrySet()) {
            if (chosen.size() == cap) {
                break;
            }
            chosen.put(entry.getKey(), entry.getValue());
        }
        var stopped = playing.keySet().stream().filter(key -> !chosen.containsKey(key)).toList();
        for (var key : stopped) {
            var decoder = playing.remove(key).decoder();
            decoder.pause();
            parked.push(decoder);
        }
        while (parked.size() + playing.size() > cap && !parked.isEmpty()) {
            parked.removeLast().close();
        }
        var shown = new LinkedHashMap<Long, VideoImage>();
        for (var entry : chosen.entrySet()) {
            var current = playing.get(entry.getKey());
            if (current == null) {
                var decoder = parked.isEmpty() ? newDecoder() : parked.pop();
                decoder.open(entry.getValue());
                current = new Playing(decoder);
                playing.put(entry.getKey(), current);
            }
            current.image().ifPresent(image -> shown.put(entry.getKey(), image));
        }
        return shown;
    }

    /// The videos playing now.
    public int playing() {
        return playing.size();
    }

    /// The decoders made so far.
    public int opened() {
        return opened;
    }

    /// Stops every video, keeping the decoders parked.
    public void stop() {
        play(Map.of());
    }

    @Override
    public void close() {
        playing.values().forEach(current -> current.decoder().close());
        playing.clear();
        parked.forEach(VideoDecoder::close);
        parked.clear();
    }

    private VideoDecoder newDecoder() {
        opened++;
        return decoders.get();
    }

    /// A decoder at work, with the image of the picture it showed last.
    private final class Playing {

        private final VideoDecoder decoder;
        private Picture picture;
        private VideoImage image;

        Playing(VideoDecoder decoder) {
            this.decoder = decoder;
        }

        VideoDecoder decoder() {
            return decoder;
        }

        Optional<VideoImage> image() {
            var shown = decoder.shown();
            if (shown.isEmpty()) {
                return Optional.empty();
            }
            if (shown.get() != picture) {
                picture = shown.get();
                image = images.apply(picture);
            }
            return Optional.of(image);
        }
    }
}
