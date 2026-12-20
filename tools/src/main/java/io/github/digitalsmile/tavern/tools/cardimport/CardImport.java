package io.github.digitalsmile.tavern.tools.cardimport;

import io.github.digitalsmile.tavern.cards.coverage.CoverageReport;
import io.github.digitalsmile.tavern.cards.dump.DumpReader;
import io.github.digitalsmile.tavern.cards.pool.CardPool;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;

import java.io.IOException;
import java.io.PrintStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/// `card-import`: a report on a dump (plan section 5). The game builds its pool from `data.json`
/// at runtime (ADR 0017); this prints what the dump contains, what the faction filter drops, which
/// keywords size the scripting work and how much of the pool is scripted. It writes no files.
public final class CardImport {

    private final CardImportConfig config;
    private final PrintStream log;

    public CardImport(CardImportConfig config, PrintStream log) {
        this.config = config;
        this.log = log;
    }

    public int run() throws IOException {
        var pool = CardPool.from(DumpReader.read(config.data()), ScriptRegistry.standard());
        log.printf("Read %d cards from dump %s; excluded %d%n", pool.size(), pool.dumpVersion(), pool.excluded().size());
        var reasons = new TreeMap<String, Integer>();
        pool.excluded().values().forEach(r -> reasons.merge(r, 1, Integer::sum));
        reasons.forEach((reason, count) -> log.printf("  excluded %4d  %s%n", count, reason));
        log.println("Top keywords (cards per keyword, all in-scope factions):");
        keywords(pool.entries().toList()).entrySet().stream().limit(20)
                .forEach(e -> log.printf("  %-14s %d%n", e.getKey(), e.getValue()));
        log.print(CoverageReport.of(pool).render());
        return 0;
    }

    /// Cards per keyword, most frequent first, ties by keyword.
    static Map<String, Integer> keywords(List<PoolEntry> cards) {
        var counts = new HashMap<String, Integer>();
        for (var card : cards) {
            for (var keyword : card.def().keywords()) {
                counts.merge(keyword, 1, Integer::sum);
            }
        }
        var sorted = new LinkedHashMap<String, Integer>();
        counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .forEach(e -> sorted.put(e.getKey(), e.getValue()));
        return sorted;
    }
}
