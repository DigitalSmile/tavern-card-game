package io.github.digitalsmile.tavern.cards.coverage;

import io.github.digitalsmile.tavern.cards.pool.CardPool;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SequencedMap;

/// How much of the card pool is playable, and which keywords block the most cards
/// (plan section 5: "a coverage report lists remaining cards by missing primitive").
///
/// @param implemented     implemented, non-token cards per faction
/// @param total           non-token cards per faction
/// @param blockingKeywords keyword → number of unimplemented cards using it, most frequent first
public record CoverageReport(Map<Faction, Integer> implemented, Map<Faction, Integer> total,
                             SequencedMap<String, Integer> blockingKeywords) {

    public static CoverageReport of(CardPool pool) {
        var implemented = new EnumMap<Faction, Integer>(Faction.class);
        var total = new EnumMap<Faction, Integer>(Faction.class);
        var blocking = new HashMap<String, Integer>();
        pool.entries().filter(e -> !e.token()).forEach(entry -> {
            var faction = entry.def().faction();
            total.merge(faction, 1, Integer::sum);
            if (entry.def().implemented()) {
                implemented.merge(faction, 1, Integer::sum);
            } else {
                entry.def().keywords().forEach(k -> blocking.merge(k, 1, Integer::sum));
            }
        });
        var sorted = new LinkedHashMap<String, Integer>();
        blocking.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .forEach(e -> sorted.put(e.getKey(), e.getValue()));
        return new CoverageReport(Map.copyOf(implemented), Map.copyOf(total), sorted);
    }

    public String render() {
        var sb = new StringBuilder("Coverage (implemented / collectible pool):\n");
        for (var faction : Faction.values()) {
            sb.append("  %-16s %4d / %4d%n".formatted(faction, implemented.getOrDefault(faction, 0), total.getOrDefault(faction, 0)));
        }
        sb.append("Keywords blocking the most cards:\n");
        blockingKeywords.entrySet().stream().limit(15)
                .forEach(e -> sb.append("  %-14s %d%n".formatted(e.getKey(), e.getValue())));
        return sb.toString();
    }
}
