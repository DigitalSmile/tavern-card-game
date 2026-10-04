package io.github.digitalsmile.gwent.tools.probe.analysis;

import io.github.digitalsmile.gwent.tools.probe.model.MediaFacts;
import io.github.digitalsmile.gwent.tools.probe.model.ProbeOutcome;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/// Everything the probe found about a set of files.
///
/// @param outcomes   one per file, in path order
/// @param reference  what the set has in common
/// @param findings   deviations from the reference, in path order
/// @param durations  container durations in milliseconds
/// @param bytes      file sizes
/// @param transcode  files with a track Goldberry's bundled FFmpeg does not decode
/// @param videoFormats files per video format, most common first
/// @param frameRates   files per video frame rate (`60/1`), most common first
/// @param audioFormats files per audio format, most common first
public record Analysis(
        List<ProbeOutcome> outcomes,
        Reference reference,
        List<Finding> findings,
        Optional<Stats> durations,
        Optional<Stats> bytes,
        List<Path> transcode,
        Map<String, Integer> videoFormats,
        Map<String, Integer> frameRates,
        Map<String, Integer> audioFormats) {

    public Analysis {
        outcomes = List.copyOf(outcomes);
        findings = List.copyOf(findings);
        transcode = List.copyOf(transcode);
    }

    public List<MediaFacts> probed() {
        return outcomes.stream()
                .<MediaFacts>mapMulti((outcome, sink) -> {
                    if (outcome instanceof ProbeOutcome.Probed(var facts)) {
                        sink.accept(facts);
                    }
                })
                .toList();
    }

    public long unreadable() {
        return outcomes.stream().filter(ProbeOutcome.Unreadable.class::isInstance).count();
    }

    /// Findings grouped by file, in path order.
    public Map<Path, List<Finding>> findingsByFile() {
        var byFile = new TreeMap<Path, List<Finding>>();
        findings.forEach(f -> byFile.computeIfAbsent(f.file(), _ -> new ArrayList<>()).add(f));
        return byFile;
    }
}
