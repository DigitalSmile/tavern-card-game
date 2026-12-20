package io.github.digitalsmile.tavern.app.premium;

import dev.goldberry.media.picture.Picture;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/// The decoder pool (ADR 0072; plan section 8): a decoder per video playing, at most [#cap()] of
/// them. A video no longer asked for pauses its decoder and parks it for the next one; parked decoders
/// beyond the cap are closed. A picture is handed out as the player gave it, the same instance while
/// it is shown, since a video slot uploads a picture it has not seen, by identity (ADR 0108). Confined
/// to the UI thread.
public final class StreamPool implements AutoCloseable {

    private final Supplier<VideoDecoder> decoders;
    private final int cap;
    private final Map<Long, Playing> playing = new HashMap<>();
    private final ArrayDeque<VideoDecoder> parked = new ArrayDeque<>();
    private int opened;

    /// @param decoders makes a decoder when none is parked
    /// @param cap      the most decoders at once
    public StreamPool(Supplier<VideoDecoder> decoders, int cap) {
        this.decoders = Objects.requireNonNull(decoders, "decoders");
        if (cap < 0) {
            throw new IllegalArgumentException("a cap of " + cap);
        }
        this.cap = cap;
    }

    /// A pool of Goldberry players.
    public static StreamPool players(int cap) {
        return new StreamPool(PlayerDecoder::new, cap);
    }

    public int cap() {
        return cap;
    }

    /// Plays `wanted` (video key → stream), the first [#cap()] of them, and stops the rest; the
    /// pictures each shows now, for those that have decoded one.
    public Map<Long, Picture> play(Map<Long, Path> wanted) {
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
        var shown = new LinkedHashMap<Long, Picture>();
        for (var entry : chosen.entrySet()) {
            var current = playing.get(entry.getKey());
            if (current == null) {
                var decoder = parked.isEmpty() ? newDecoder() : parked.pop();
                decoder.open(entry.getValue());
                current = new Playing(decoder);
                playing.put(entry.getKey(), current);
            }
            current.picture().ifPresent(picture -> shown.put(entry.getKey(), picture));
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

    /// A decoder at work.
    private record Playing(VideoDecoder decoder) {

        /// The picture the decoder shows now, if it has decoded one.
        Optional<Picture> picture() {
            return decoder.shown();
        }
    }
}
