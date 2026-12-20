package io.github.digitalsmile.tavern.tools.premium.coverage;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.faces.premium.PremiumCatalog;

import java.io.IOException;
import java.io.PrintStream;
import java.util.List;
import java.util.stream.Collectors;

/// `tavern-tools premium-coverage` (ADR 0146): which cards of a pool play their premium video, and
/// which still need the grabber or the baker.
public final class CoverageRun {

    /// Exit status of a strict run with a card still to grab or bake.
    public static final int TODO_EXIT = 1;

    private final CoverageConfig config;
    private final PrintStream log;

    public CoverageRun(CoverageConfig config, PrintStream log) {
        this.config = config;
        this.log = log;
    }

    public int run() throws IOException {
        var index = PremiumIndex.read(config.dump());
        var catalog = PremiumCatalog.read(config.bake().resolve(PremiumCatalog.MANIFEST));
        var registry = ScriptRegistry.standard();
        var data = CardData.load(config.data(), registry, List.of("en"));
        var coverage = PremiumCoverage.of(config.pool().cards(data, registry), data::name, index, catalog, config.bake());
        report(coverage, catalog);
        boolean errors = config.strict() && !coverage.todo().isEmpty();
        log.println(errors ? "Errors found." : "No errors.");
        return errors ? TODO_EXIT : 0;
    }

    private void report(PremiumCoverage coverage, PremiumCatalog catalog) {
        log.printf("Bake %s: %d cards%n", config.bake(), catalog.size());
        log.printf("Pool %s: %d cards: baked %d (still from the video %d), no video %d, todo %d%n",
                config.pool().word(), coverage.rows().size(), coverage.of(PremiumState.BAKED).size(),
                coverage.placeholders().size(), coverage.of(PremiumState.NO_VIDEO).size(), coverage.todo().size());
        var baked = coverage.count(PremiumState.BAKED);
        var none = coverage.count(PremiumState.NO_VIDEO);
        for (var entry : coverage.count().entrySet()) {
            var faction = entry.getKey();
            long todo = entry.getValue() - baked.getOrDefault(faction, 0L) - none.getOrDefault(faction, 0L);
            log.printf("  %-16s %d cards: baked %d, no video %d, todo %d%n", faction, entry.getValue(),
                    baked.getOrDefault(faction, 0L), none.getOrDefault(faction, 0L), todo);
        }
        list("No video", coverage.of(PremiumState.NO_VIDEO).stream().map(CardPremium::line).toList());
        list("Still from the video", coverage.placeholders().stream().map(CardPremium::line).toList());
        list("Todo", coverage.todo().stream().map(CoverageRun::todo).toList());
    }

    private static String todo(CardPremium row) {
        return row.line() + ": " + row.state().words()
                + (row.missing().isEmpty() ? "" : " (" + String.join(", ", row.missing()) + ")");
    }

    private void list(String title, List<String> lines) {
        if (lines.isEmpty()) {
            return;
        }
        log.printf("%s (%d):%n%s%n", title, lines.size(),
                lines.stream().map(line -> "  " + line).collect(Collectors.joining("\n")));
    }
}
