package io.github.digitalsmile.tavern.tools.cues;

import io.github.digitalsmile.tavern.audio.cue.CueMap;
import io.github.digitalsmile.tavern.cards.dump.DumpReader;
import io.github.digitalsmile.tavern.cards.pool.CardPool;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.tools.cues.catalog.CueCatalog;
import io.github.digitalsmile.tavern.tools.cues.check.CueCheck;
import io.github.digitalsmile.tavern.tools.cues.check.CueReport;
import io.github.digitalsmile.tavern.tools.cues.voice.VoiceCoverage;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/// `tavern-tools cues` (ADR 0041): checks the cue map and reports the voice line coverage.
public final class CuesRun {

    /// Exit status when the map disagrees with the game or names files the pack lacks.
    public static final int ERRORS_EXIT = 1;
    /// How many ids a list in the summary shows before "…".
    static final int SHOWN = 12;

    private final CuesConfig config;
    private final PrintStream log;

    public CuesRun(CuesConfig config, PrintStream log) {
        this.config = config;
        this.log = log;
    }

    public int run() throws IOException {
        var map = config.map().isPresent() ? CueMap.read(config.map().get()) : CueMap.bundled();
        var report = CueCheck.check(map, CueCatalog.expected(), config.pack());
        summary(map, report);
        voice(map);
        return report.hasErrors() ? ERRORS_EXIT : 0;
    }

    private void summary(CueMap map, CueReport report) {
        int mapped = map.slots().size() - report.unmapped().size();
        log.printf("Cue map %s: %d cues, %d with files, %d without%n",
                config.map().map(Object::toString).orElse("(bundled)"), map.slots().size(), mapped, report.unmapped().size());
        log.printf("Audio pack %s%s%n", config.pack().toAbsolutePath(), report.packFound() ? "" : " not found");
        list("Cues the game plays that the map lacks", report.absent());
        list("Cues in the map the game never plays", report.unknown());
        report.wrongBus().forEach((id, bus) -> log.printf("  wrong bus: %s on %s%n", id, bus.key()));
        report.missingFiles().forEach((id, files) -> log.printf("  %s: missing %s%n", id, String.join(", ", files)));
        list("Without files", report.unmapped());
        report.fewVariants().forEach((id, count) -> log.printf("  %s: %d of %d variants%n", id, count,
                map.slot(id).orElseThrow().variants()));
        list("Unused pack files", report.unusedFiles());
        log.println(report.hasErrors() ? "Errors found." : "No errors.");
    }

    private void voice(CueMap map) throws IOException {
        if (!Files.isRegularFile(config.dump().resolve("index.json"))) {
            log.printf("Voice lines: no grabber index under %s%n", config.dump().toAbsolutePath());
            return;
        }
        Optional<Set<Integer>> scope = Optional.empty();
        if (config.data().isPresent() && Files.isRegularFile(config.data().get())) {
            var pool = CardPool.from(DumpReader.read(config.data().get()), ScriptRegistry.standard());
            scope = Optional.of(pool.collectible().map(e -> e.def().id()).collect(Collectors.toSet()));
        }
        var coverage = VoiceCoverage.read(config.dump(), map.voiceLocales(), scope);
        log.printf("Voice lines (%s): %d cards, %d without a line, %d distinct lines%n",
                scope.isPresent() ? "collectible pool" : "every grabbed card", coverage.cards(), coverage.silent().size(),
                coverage.lines());
        for (var locale : map.voiceLocales()) {
            log.printf("  %s: %d files, %d missing%n", locale, coverage.filesByLocale().get(locale),
                    coverage.missingByLocale().get(locale));
        }
        list("Cards without a voice line", coverage.silent().stream().map(String::valueOf).toList());
    }

    private void list(String title, List<String> ids) {
        if (ids.isEmpty()) {
            return;
        }
        var shown = ids.stream().limit(SHOWN).collect(Collectors.joining(", "));
        log.printf("%s (%d): %s%s%n", title, ids.size(), shown, ids.size() > SHOWN ? ", …" : "");
    }
}
