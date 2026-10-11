package io.github.digitalsmile.gwent.tools.probe.goldberry;

import dev.goldberry.media.MediaCapabilities;
import dev.goldberry.media.MediaException;
import dev.goldberry.media.MediaInfo;
import dev.goldberry.media.MediaProbe;
import dev.goldberry.media.Track;
import dev.goldberry.media.codec.MediaType;
import dev.goldberry.media.codec.TrackParams.Audio;
import dev.goldberry.media.codec.TrackParams.Video;
import dev.goldberry.media.io.Source;
import io.github.digitalsmile.gwent.tools.probe.model.AudioFacts;
import io.github.digitalsmile.gwent.tools.probe.model.FrameRate;
import io.github.digitalsmile.gwent.tools.probe.model.MediaFacts;
import io.github.digitalsmile.gwent.tools.probe.model.MediaProber;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome.Probed;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome.Unreadable;
import io.github.digitalsmile.gwent.tools.probe.model.VideoFacts;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/// [MediaProber] over Goldberry's `MediaProbe` (FFmpeg through FFM): reads container headers
/// only, decodes nothing.
public final class GoldberryProber implements MediaProber {

    private final MediaCapabilities capabilities;

    /// @throws MediaException when FFmpeg's libraries cannot be loaded
    public GoldberryProber() {
        this(MediaCapabilities.current());
    }

    public GoldberryProber(MediaCapabilities capabilities) {
        this.capabilities = capabilities;
    }

    /// The decoder providers found besides the bundled FFmpeg, for the report.
    public MediaCapabilities capabilities() {
        return capabilities;
    }

    @Override
    public ProbeOutcome probe(Path file) {
        try {
            var bytes = Files.size(file);
            return new Probed(facts(file, bytes, MediaProbe.probe(Source.of(file))));
        } catch (MediaException e) {
            return new Unreadable(file, e.error().message());
        } catch (IOException e) {
            return new Unreadable(file, "could not read the file: " + e.getMessage());
        }
    }

    /// Maps Goldberry's probe result onto the tool's facts.
    public MediaFacts facts(Path file, long bytes, MediaInfo info) {
        return new MediaFacts(file, bytes, info.duration(),
                info.defaultTrack(MediaType.VIDEO).flatMap(this::video),
                info.defaultTrack(MediaType.AUDIO).flatMap(this::audio));
    }

    private Optional<VideoFacts> video(Track track) {
        if (track.params() instanceof Video(var width, var height, var pixelFormat, _, _, var bitRate, var rate, _)) {
            return Optional.of(new VideoFacts(track.codecName(), capabilities.canDecode(track.codec()),
                    width, height, pixelFormat, bitRate, track.duration(),
                    rate.map(r -> new FrameRate(r.num(), r.den())), track.frameCount()));
        }
        return Optional.empty();
    }

    private Optional<AudioFacts> audio(Track track) {
        if (track.params() instanceof Audio(var sampleRate, var channels, _, _, var bitRate)) {
            return Optional.of(new AudioFacts(
                    track.codecName(), capabilities.canDecode(track.codec()), sampleRate, channels, bitRate));
        }
        return Optional.empty();
    }
}
