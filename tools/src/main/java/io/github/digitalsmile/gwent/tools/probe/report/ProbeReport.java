package io.github.digitalsmile.gwent.tools.probe.report;

import io.github.digitalsmile.gwent.json.JsonArray;
import io.github.digitalsmile.gwent.json.JsonNull;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.tools.probe.analysis.Analysis;
import io.github.digitalsmile.gwent.tools.probe.analysis.Finding;
import io.github.digitalsmile.gwent.tools.probe.analysis.Stats;
import io.github.digitalsmile.gwent.tools.probe.model.AudioFacts;
import io.github.digitalsmile.gwent.tools.probe.model.FrameRate;
import io.github.digitalsmile.gwent.tools.probe.model.MediaFacts;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome.Probed;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome.Unreadable;
import io.github.digitalsmile.gwent.tools.probe.model.VideoFacts;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;

/// Renders an [Analysis] as `probe.json` (every file, the reference and the findings) and as a
/// short console summary. Paths are relative to the probed directory.
public final class ProbeReport {

    private final Path root;
    private final Analysis analysis;

    public ProbeReport(Path root, Analysis analysis) {
        this.root = root;
        this.analysis = analysis;
    }

    /// @param decoderProviders Goldberry decoder providers found besides the bundled FFmpeg
    public JsonObject json(List<String> decoderProviders) {
        var reference = analysis.reference();
        var files = new ArrayList<JsonValue>();
        for (var outcome : analysis.outcomes()) {
            files.add(switch (outcome) {
                case Probed(var facts) -> file(facts);
                case Unreadable(var file, var reason) ->
                        JsonObject.builder().put("file", relative(file)).put("error", reason).build();
            });
        }
        var findings = new ArrayList<JsonValue>();
        for (var finding : analysis.findings()) {
            findings.add(JsonObject.builder()
                    .put("file", relative(finding.file()))
                    .put("deviation", finding.deviation().name())
                    .put("detail", finding.detail())
                    .build());
        }
        return JsonObject.builder()
                .put("schema", 1)
                .put("root", root.toString())
                .put("files", analysis.outcomes().size())
                .put("unreadable", analysis.unreadable())
                .put("reference", JsonObject.builder()
                        .put("video", reference.videoFormat().orElse(null))
                        .put("frameRate", reference.frameRate().map(FrameRate::toString).orElse(null))
                        .put("audio", reference.audioFormat().orElse(null))
                        .put("medianDurationMs", millis(reference.medianDuration()))
                        .build())
                .put("durationMs", stats(analysis.durations()))
                .put("bytes", stats(analysis.bytes()))
                .put("videoFormats", counts(analysis.videoFormats()))
                .put("frameRates", counts(analysis.frameRates()))
                .put("audioFormats", counts(analysis.audioFormats()))
                .put("needsTranscode", JsonArray.ofStrings(analysis.transcode().stream().map(this::relative).toList()))
                .put("decoderProviders", JsonArray.ofStrings(decoderProviders))
                .put("findings", new JsonArray(findings))
                .put("probed", new JsonArray(files))
                .build();
    }

    /// Console summary: counts, reference, ranges and one line per flagged file.
    public String text() {
        var out = new StringBuilder();
        var reference = analysis.reference();
        out.append("Probed %d files in %s (%d unreadable)%n".formatted(
                analysis.outcomes().size(), root, analysis.unreadable()));
        out.append("  video     %s%n".formatted(formats(analysis.videoFormats())));
        out.append("  frames    %s%n".formatted(formats(analysis.frameRates())));
        out.append("  audio     %s%n".formatted(formats(analysis.audioFormats())));
        analysis.durations().ifPresent(s -> out.append("  duration  %d–%d ms, median %d ms%n"
                .formatted(s.min(), s.max(), s.median())));
        analysis.bytes().ifPresent(s -> out.append("  size      %s–%s, median %s, total %s%n"
                .formatted(size(s.min()), size(s.max()), size(s.median()), size(s.sum()))));
        out.append("  transcode %d of %d files have a track Goldberry's bundled FFmpeg does not decode%n"
                .formatted(analysis.transcode().size(), analysis.probed().size()));
        out.append("  reference %s | %s | %s%n".formatted(
                reference.videoFormat().orElse("no video")
                        + reference.frameRate().map(r -> " " + r.label()).orElse(""),
                reference.audioFormat().orElse("no audio"),
                reference.medianDuration().map(d -> d.toMillis() + " ms").orElse("no duration")));
        var byFile = analysis.findingsByFile();
        if (byFile.isEmpty()) {
            out.append("No outliers.%n".formatted());
        } else {
            out.append("Outliers (%d files):%n".formatted(byFile.size()));
            byFile.forEach((file, list) -> out.append("  %-24s %s%n".formatted(relative(file), describe(list))));
        }
        return out.toString();
    }

    private JsonObject file(MediaFacts facts) {
        return JsonObject.builder()
                .put("file", relative(facts.file()))
                .put("bytes", facts.bytes())
                .put("durationMs", millis(facts.duration()))
                .put("video", facts.video().<JsonValue>map(ProbeReport::video).orElse(JsonNull.INSTANCE))
                .put("audio", facts.audio().<JsonValue>map(ProbeReport::audio).orElse(JsonNull.INSTANCE))
                .build();
    }

    private static JsonObject video(VideoFacts v) {
        return JsonObject.builder()
                .put("codec", v.codec())
                .put("builtInDecoder", v.builtInDecoder())
                .put("width", v.width())
                .put("height", v.height())
                .put("pixelFormat", v.pixelFormat().orElse(null))
                .put("bitRate", number(v.bitRate()))
                .put("durationMs", millis(v.duration()))
                .put("frameRate", v.frameRate().map(FrameRate::toString).orElse(null))
                .put("frameCount", number(v.frameCount()))
                .build();
    }

    private static JsonObject audio(AudioFacts a) {
        return JsonObject.builder()
                .put("codec", a.codec())
                .put("builtInDecoder", a.builtInDecoder())
                .put("sampleRate", a.sampleRate())
                .put("channels", a.channels())
                .put("bitRate", number(a.bitRate()))
                .build();
    }

    private static JsonValue stats(Optional<Stats> stats) {
        return stats.<JsonValue>map(s -> JsonObject.builder()
                        .put("count", s.count())
                        .put("min", s.min())
                        .put("median", s.median())
                        .put("max", s.max())
                        .put("sum", s.sum())
                        .build())
                .orElse(JsonNull.INSTANCE);
    }

    private static JsonObject counts(Map<String, Integer> counts) {
        var object = JsonObject.builder();
        counts.forEach((format, count) -> object.put(format, count));
        return object.build();
    }

    private static JsonValue millis(Optional<Duration> duration) {
        return duration.<JsonValue>map(d -> JsonValue.of(d.toMillis())).orElse(JsonNull.INSTANCE);
    }

    private static JsonValue number(OptionalLong value) {
        return value.isPresent() ? JsonValue.of(value.getAsLong()) : JsonNull.INSTANCE;
    }

    private static String formats(Map<String, Integer> counts) {
        if (counts.isEmpty()) {
            return "none";
        }
        var parts = new ArrayList<String>();
        counts.forEach((format, count) -> parts.add(format + " ×" + count));
        return String.join(", ", parts);
    }

    private static String describe(List<Finding> findings) {
        return String.join("; ", findings.stream().map(f -> f.deviation() + ": " + f.detail()).toList());
    }

    static String size(long bytes) {
        if (bytes < 1024 * 1024) {
            return "%.1f KiB".formatted(bytes / 1024.0);
        }
        if (bytes < 1024L * 1024 * 1024) {
            return "%.1f MiB".formatted(bytes / (1024.0 * 1024));
        }
        return "%.2f GiB".formatted(bytes / (1024.0 * 1024 * 1024));
    }

    private String relative(Path file) {
        return file.startsWith(root) ? root.relativize(file).toString().replace('\\', '/') : file.toString();
    }
}
