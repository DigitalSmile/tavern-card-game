package io.github.digitalsmile.gwent.tools.probe;

import io.github.digitalsmile.gwent.tools.probe.model.AudioFacts;
import io.github.digitalsmile.gwent.tools.probe.model.FrameRate;
import io.github.digitalsmile.gwent.tools.probe.model.MediaFacts;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome.Probed;
import io.github.digitalsmile.gwent.tools.probe.model.VideoFacts;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.OptionalLong;

/// Synthetic probe results shaped like the premium loops (H.264 568×820, 60 fps, AAC, 20 s).
public final class Samples {

    public static final Path ROOT = Path.of("premium");

    private Samples() {
    }

    public static VideoFacts h264() {
        return video("h264", false, 568, 820);
    }

    public static final FrameRate SIXTY = new FrameRate(60, 1);

    public static VideoFacts video(String codec, boolean builtIn, int width, int height) {
        return video(codec, builtIn, width, height, SIXTY);
    }

    public static VideoFacts video(String codec, boolean builtIn, int width, int height, FrameRate rate) {
        return new VideoFacts(codec, builtIn, width, height, Optional.of("yuv420p"), OptionalLong.of(6_000_000),
                Optional.of(Duration.ofSeconds(20)), Optional.of(rate), OptionalLong.of(1_200));
    }

    public static AudioFacts aac() {
        return new AudioFacts("aac", false, 44_100, 2, OptionalLong.of(128_000));
    }

    public static MediaFacts loop(String name, long millis) {
        return facts(name, Optional.of(Duration.ofMillis(millis)), Optional.of(h264()), Optional.of(aac()));
    }

    public static MediaFacts facts(String name, Optional<Duration> duration, Optional<VideoFacts> video,
                                   Optional<AudioFacts> audio) {
        return new MediaFacts(ROOT.resolve(name), 15_000_000, duration, video, audio);
    }

    public static ProbeOutcome probed(MediaFacts facts) {
        return new Probed(facts);
    }
}
