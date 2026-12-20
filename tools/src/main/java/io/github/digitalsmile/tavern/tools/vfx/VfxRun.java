package io.github.digitalsmile.tavern.tools.vfx;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.render.vfx.card.CardEffects;
import io.github.digitalsmile.tavern.render.vfx.card.Coverage;
import io.github.digitalsmile.tavern.tools.vfx.coverage.MomentRow;
import io.github.digitalsmile.tavern.tools.vfx.coverage.VfxCoverage;

import java.io.IOException;
import java.io.PrintStream;
import java.util.List;
import java.util.stream.Collectors;

/// `tavern-tools vfx` (ADR 0070): the effect entries' coverage report.
public final class VfxRun {

    /// Exit status when an effect is over its budget, an entry names a moment its card lacks, or
    /// (with `--strict`) the pool has a todo.
    public static final int ERRORS_EXIT = 1;

    private final VfxConfig config;
    private final PrintStream log;

    public VfxRun(VfxConfig config, PrintStream log) {
        this.config = config;
        this.log = log;
    }

    public int run() throws IOException {
        var registry = ScriptRegistry.standard();
        var data = CardData.load(config.data(), registry, List.of("en"));
        var cards = config.pool().cards(data, registry);
        var effects = config.entries().isPresent() ? CardEffects.read(config.entries().get()) : CardEffects.bundled();
        var coverage = VfxCoverage.of(cards, registry::find, data::name, effects);
        report(coverage, effects, cards.size());
        boolean errors = !coverage.overBudget().isEmpty() || !coverage.unneeded().isEmpty()
                || (config.strict() && !coverage.of(Coverage.TODO).isEmpty());
        log.println(errors ? "Errors found." : "No errors.");
        return errors ? ERRORS_EXIT : 0;
    }

    private void report(VfxCoverage coverage, CardEffects effects, int cards) {
        log.printf("Entries %s: %d cards%n", config.entries().map(Object::toString).orElse("(bundled)"),
                effects.entries().size());
        log.printf("Pool %s: %d cards, %d moments: own %d, class %d, todo %d%n", config.pool().word(),
                cards, coverage.rows().size(), coverage.of(Coverage.OWN).size(), coverage.of(Coverage.CLASS).size(),
                coverage.of(Coverage.TODO).size());
        var own = coverage.count(Coverage.OWN);
        var plain = coverage.count(Coverage.CLASS);
        var todo = coverage.count(Coverage.TODO);
        for (var faction : coverage.factions()) {
            log.printf("  %-16s own %d, class %d, todo %d%n", faction, own.getOrDefault(faction, 0),
                    plain.getOrDefault(faction, 0), todo.getOrDefault(faction, 0));
        }
        list("Todo", coverage.of(Coverage.TODO).stream().map(VfxRun::moment).toList());
        for (var row : coverage.overBudget()) {
            log.printf("  over budget: %s: %s%n", moment(row), String.join("; ", row.problems()));
        }
        list("Entries' moments their card lacks", coverage.unneeded());
    }

    private static String moment(MomentRow row) {
        return row.card() + " " + row.name() + ": " + row.moment().key();
    }

    private void list(String title, List<String> lines) {
        if (lines.isEmpty()) {
            return;
        }
        log.printf("%s (%d):%n%s%n", title, lines.size(),
                lines.stream().map(line -> "  " + line).collect(Collectors.joining("\n")));
    }
}
