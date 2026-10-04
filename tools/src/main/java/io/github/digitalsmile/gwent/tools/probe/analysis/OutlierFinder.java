package io.github.digitalsmile.gwent.tools.probe.analysis;

import io.github.digitalsmile.gwent.tools.probe.model.AudioFacts;
import io.github.digitalsmile.gwent.tools.probe.model.FrameRate;
import io.github.digitalsmile.gwent.tools.probe.model.MediaFacts;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome.Probed;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome.Unreadable;
import io.github.digitalsmile.gwent.tools.probe.model.VideoFacts;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/// Finds the files that differ from what the rest of the set has in common (Spike C: codec and
/// loop length outliers among the premium videos).
///
/// The reference is the most common video format, frame rate and audio format and the median
/// duration, so a set
/// of 400 identical loops with three odd ones names exactly those three.
public final class OutlierFinder {

    private final Duration tolerance;

    /// @param tolerance how far a duration may be from the median before it is an outlier
    public OutlierFinder(Duration tolerance) {
        if (tolerance.isNegative()) {
            throw new IllegalArgumentException("negative tolerance " + tolerance);
        }
        this.tolerance = tolerance;
    }

    public Analysis analyse(Collection<ProbeOutcome> outcomes) {
        var sorted = outcomes.stream().sorted(Comparator.comparing(ProbeOutcome::file)).toList();
        var probed = sorted.stream()
                .<MediaFacts>mapMulti((outcome, sink) -> {
                    if (outcome instanceof Probed(var facts)) {
                        sink.accept(facts);
                    }
                })
                .toList();
        var videoFormats = countByFormat(probed.stream().flatMap(f -> f.video().stream()).map(VideoFacts::format).toList());
        var rates = probed.stream().flatMap(f -> f.video().stream()).flatMap(v -> v.frameRate().stream()).toList();
        var frameRates = countByFormat(rates.stream().map(FrameRate::toString).toList());
        var audioFormats = countByFormat(probed.stream().flatMap(f -> f.audio().stream()).map(AudioFacts::format).toList());
        var withAudio = probed.stream().filter(f -> f.audio().isPresent()).count();
        var durations = Stats.of(probed.stream().flatMap(f -> f.duration().stream()).map(Duration::toMillis).toList());
        var reference = new Reference(
                videoFormats.keySet().stream().findFirst(),
                frameRates.keySet().stream().findFirst().flatMap(name -> rates.stream().filter(r -> r.toString().equals(name)).findFirst()),
                withAudio * 2 > probed.size() ? audioFormats.keySet().stream().findFirst() : Optional.empty(),
                durations.map(s -> Duration.ofMillis(s.median())));

        var findings = new ArrayList<Finding>();
        for (var outcome : sorted) {
            switch (outcome) {
                case Unreadable(var file, var reason) -> findings.add(new Finding(file, Deviation.UNREADABLE, reason));
                case Probed(var facts) -> findings.addAll(deviations(facts, reference));
            }
        }
        return new Analysis(sorted, reference, findings, durations,
                Stats.of(probed.stream().map(MediaFacts::bytes).toList()),
                probed.stream().filter(f -> !f.playableAsIs()).map(MediaFacts::file).toList(),
                videoFormats, frameRates, audioFormats);
    }

    private List<Finding> deviations(MediaFacts facts, Reference reference) {
        var file = facts.file();
        var found = new ArrayList<Finding>();
        facts.video().ifPresentOrElse(
                v -> {
                    if (!reference.videoFormat().orElseThrow().equals(v.format())) {
                        found.add(new Finding(file, Deviation.VIDEO_FORMAT, v.format()));
                    }
                    reference.frameRate().filter(expected -> !v.frameRate().equals(Optional.of(expected)))
                            .ifPresent(expected -> found.add(new Finding(file, Deviation.FRAME_RATE,
                                    v.frameRate().map(FrameRate::label).orElse("unknown") + " (most " + expected.label() + ")")));
                },
                () -> found.add(new Finding(file, Deviation.NO_VIDEO, "no video track")));
        if (reference.audioFormat().isPresent()) {
            var expected = reference.audioFormat().get();
            facts.audio().ifPresentOrElse(
                    a -> {
                        if (!a.format().equals(expected)) {
                            found.add(new Finding(file, Deviation.AUDIO_FORMAT, a.format()));
                        }
                    },
                    () -> found.add(new Finding(file, Deviation.NO_AUDIO, "no audio track")));
        }
        facts.duration().ifPresentOrElse(
                d -> reference.medianDuration().ifPresent(median -> {
                    if (d.minus(median).abs().compareTo(tolerance) > 0) {
                        found.add(new Finding(file, Deviation.DURATION,
                                "%d ms (median %d ms)".formatted(d.toMillis(), median.toMillis())));
                    }
                }),
                () -> found.add(new Finding(file, Deviation.NO_DURATION, "container gives no duration")));
        return found;
    }

    /// Files per format, most common first; ties in name order so the output is stable.
    private static Map<String, Integer> countByFormat(List<String> formats) {
        var counts = new HashMap<String, Integer>();
        formats.forEach(f -> counts.merge(f, 1, Integer::sum));
        var ordered = new LinkedHashMap<String, Integer>();
        counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .forEach(e -> ordered.put(e.getKey(), e.getValue()));
        return ordered;
    }
}
