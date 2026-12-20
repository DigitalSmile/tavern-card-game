package io.github.digitalsmile.tavern.tools.premium.check;

import io.github.digitalsmile.tavern.tools.premium.encode.StreamProfile;
import io.github.digitalsmile.tavern.tools.premium.manifest.BakedStream;
import io.github.digitalsmile.tavern.tools.probe.model.FrameRate;
import io.github.digitalsmile.tavern.tools.probe.model.MediaFacts;
import io.github.digitalsmile.tavern.tools.probe.model.MediaProber;
import io.github.digitalsmile.tavern.tools.probe.model.ProbeOutcome.Probed;
import io.github.digitalsmile.tavern.tools.probe.model.ProbeOutcome.Unreadable;
import io.github.digitalsmile.tavern.tools.probe.model.VideoFacts;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// Checks a baked stream with Goldberry's probe: it must open, carry the profile's codec and size,
/// be decodable by Goldberry's built-in codecs, have audio exactly when the profile and the source do, keep
/// the source's frame rate and last as long as the source. Frame counts can't be compared: WebM
/// doesn't record them, so the duration at the same rate stands in for them.
public final class StreamCheck {

    /// Allowed difference between the baked and the source duration (container rounding, the
    /// Opus pre-skip).
    public static final Duration DURATION_TOLERANCE = Duration.ofMillis(100);

    private final MediaProber prober;

    public StreamCheck(MediaProber prober) {
        this.prober = prober;
    }

    /// The facts of a source, for the comparison.
    public MediaFacts source(Path video) throws IOException {
        return facts(video);
    }

    /// The baked stream's record.
    ///
    /// @throws IOException listing every way the stream falls short
    public BakedStream verify(Path stream, StreamProfile profile, MediaFacts source) throws IOException {
        var facts = facts(stream);
        var problems = problems(facts, profile, source);
        if (!problems.isEmpty()) {
            throw new IOException(stream.getFileName() + ": " + String.join("; ", problems));
        }
        var video = facts.video().orElseThrow();
        return new BakedStream(profile, stream.getFileName().toString(), facts.bytes(), video.codec(),
                video.width(), video.height(), facts.duration().orElseThrow(), facts.audio().isPresent());
    }

    static List<String> problems(MediaFacts facts, StreamProfile profile, MediaFacts source) {
        var problems = new ArrayList<String>();
        var video = facts.video();
        if (video.isEmpty()) {
            problems.add("no video track");
        } else {
            var v = video.get();
            if (!v.codec().equals(profile.codec())) {
                problems.add("codec " + v.codec() + ", expected " + profile.codec());
            }
            if (v.width() != profile.width() || v.height() != profile.height()) {
                problems.add("size " + v.width() + "×" + v.height() + ", expected " + profile.width() + "×" + profile.height());
            }
            if (!v.builtInDecoder()) {
                problems.add("no built-in Goldberry decoder for " + v.codec());
            }
            var sourceRate = source.video().flatMap(VideoFacts::frameRate);
            if (sourceRate.isPresent() && v.frameRate().filter(sourceRate.get()::matches).isEmpty()) {
                problems.add(v.frameRate().map(FrameRate::label).orElse("unknown frame rate")
                        + ", the source " + sourceRate.get().label());
            }
        }
        boolean wantsAudio = profile.audio() && source.audio().isPresent();
        if (wantsAudio != facts.audio().isPresent()) {
            problems.add(wantsAudio ? "no audio track" : "an audio track the profile has none of");
        }
        facts.audio().filter(a -> !a.builtInDecoder()).ifPresent(a -> problems.add("no built-in Goldberry decoder for " + a.codec()));
        Optional<Duration> baked = facts.duration();
        Optional<Duration> original = source.duration();
        if (baked.isEmpty()) {
            problems.add("no duration");
        } else if (original.isPresent() && baked.get().minus(original.get()).abs().compareTo(DURATION_TOLERANCE) > 0) {
            problems.add("lasts " + baked.get().toMillis() + " ms, the source " + original.get().toMillis() + " ms");
        }
        return problems;
    }

    private MediaFacts facts(Path file) throws IOException {
        return switch (prober.probe(file)) {
            case Probed(var facts) -> facts;
            case Unreadable(var _, var reason) -> throw new IOException(file.getFileName() + ": " + reason);
        };
    }
}
