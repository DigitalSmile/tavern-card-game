package io.github.digitalsmile.gwent.tools.cardimport;

import io.github.digitalsmile.gwent.json.JsonArray;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.json.io.JsonWriter;
import io.github.digitalsmile.gwent.cards.coverage.CoverageReport;
import io.github.digitalsmile.gwent.cards.dump.Dump;
import io.github.digitalsmile.gwent.cards.dump.DumpReader;
import io.github.digitalsmile.gwent.cards.pool.CardPool;
import io.github.digitalsmile.gwent.cards.pool.PoolEntry;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/// `card-import`: dump → `cards.json`, `strings/{locale}.json`, `keywords.json` (plan section 5).
///
/// The game doesn't read these files: it builds the same pool from `data.json` at runtime
/// (ADR 0017). card-import is the report on top of it: what a dump contains, what the faction
/// filter drops, which keywords size the scripting work and how much of the pool is scripted.
public final class CardImport {

    private final CardImportConfig config;
    private final PrintStream log;

    public CardImport(CardImportConfig config, PrintStream log) {
        this.config = config;
        this.log = log;
    }

    public int run() throws IOException {
        var dump = DumpReader.read(config.data());
        var pool = CardPool.from(dump, ScriptRegistry.standard(), premiumCards());
        write(dump, pool);
        log.printf("Imported %d cards from dump %s into %s; excluded %d%n",
                pool.size(), pool.dumpVersion(), config.out().toAbsolutePath(), pool.excluded().size());
        var reasons = new TreeMap<String, Integer>();
        pool.excluded().values().forEach(r -> reasons.merge(r, 1, Integer::sum));
        reasons.forEach((reason, count) -> log.printf("  excluded %4d  %s%n", count, reason));
        var histogram = histogram(pool.entries().toList()).get("total");
        log.println("Top keywords (cards per keyword, all in-scope factions):");
        histogram.entrySet().stream().limit(20)
                .forEach(e -> log.printf("  %-14s %d%n", e.getKey(), e.getValue()));
        log.print(CoverageReport.of(pool).render());
        return 0;
    }

    /// Cards per keyword, overall and per faction, most frequent first.
    public static Map<String, Map<String, Integer>> histogram(List<PoolEntry> cards) {
        var total = new HashMap<String, Integer>();
        var byFaction = new EnumMap<Faction, Map<String, Integer>>(Faction.class);
        for (var card : cards) {
            for (var keyword : card.def().keywords()) {
                total.merge(keyword, 1, Integer::sum);
                byFaction.computeIfAbsent(card.def().faction(), _ -> new HashMap<>()).merge(keyword, 1, Integer::sum);
            }
        }
        var result = new LinkedHashMap<String, Map<String, Integer>>();
        result.put("total", sorted(total));
        byFaction.forEach((faction, counts) -> result.put(faction.name(), sorted(counts)));
        return result;
    }

    private static Map<String, Integer> sorted(Map<String, Integer> counts) {
        var sorted = new LinkedHashMap<String, Integer>();
        counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .forEach(e -> sorted.put(e.getKey(), e.getValue()));
        return sorted;
    }

    private void write(Dump dump, CardPool pool) throws IOException {
        var out = config.out();
        var cards = new ArrayList<JsonValue>();
        pool.entries().forEach(e -> cards.add(json(e)));
        var excluded = JsonObject.builder();
        pool.excluded().forEach((id, reason) -> excluded.put(Integer.toString(id), reason));
        JsonWriter.writeFile(out.resolve("cards.json"), JsonObject.builder()
                .put("schema", 2)
                .put("dumpVersion", pool.dumpVersion())
                .put("cards", new JsonArray(cards))
                .put("excluded", excluded.build())
                .build());

        var kept = pool.entries().map(e -> e.def().id()).collect(Collectors.toUnmodifiableSet());
        for (var locale : config.locales()) {
            var table = JsonObject.builder();
            for (var card : dump.cards()) {
                if (!kept.contains(card.cardId())) {
                    continue;
                }
                card.text(locale).ifPresent(t -> table.put(Integer.toString(card.cardId()), JsonObject.builder()
                        .put("name", t.name())
                        .put("category", t.category())
                        .put("ability", t.ability())
                        .put("abilityHtml", t.abilityHtml())
                        .put("keywordHtml", t.keywordHtml())
                        .put("flavor", t.flavor())
                        .build()));
            }
            JsonWriter.writeFile(out.resolve("strings").resolve(locale + ".json"), table.build());
        }

        var keywords = JsonObject.builder();
        histogram(pool.entries().toList()).forEach((group, counts) -> {
            var counted = JsonObject.builder();
            counts.forEach((keyword, count) -> counted.put(keyword, count));
            keywords.put(group, counted.build());
        });
        JsonWriter.writeFile(out.resolve("keywords.json"), keywords.build());
    }

    /// One pool entry as `cards.json` lists it.
    static JsonObject json(PoolEntry entry) {
        var def = entry.def();
        return JsonObject.builder()
                .put("id", def.id())
                .put("faction", def.faction().name())
                .put("type", def.type().name())
                .put("color", def.color().name())
                .put("rarity", def.rarity().name())
                .put("power", def.power())
                .put("armor", def.armor())
                .put("provision", def.provision())
                .put("categories", JsonArray.ofStrings(def.categories()))
                .put("keywords", JsonArray.ofStrings(def.keywords().stream().sorted().toList()))
                .put("artId", def.artId())
                .put("audioId", entry.audioId())
                .put("premium", def.premium())
                .put("implemented", def.implemented())
                .put("set", entry.set())
                .put("token", entry.token())
                .put("hasAbility", entry.hasAbility())
                .put("related", JsonArray.ofLongs(entry.related()))
                .build();
    }

    /// Cards with a premium video according to a grabber run, when one is given.
    private Set<Integer> premiumCards() throws IOException {
        var cards = new HashSet<Integer>();
        if (config.grabbed().isEmpty()) {
            return cards;
        }
        var index = config.grabbed().get().resolve("index.json");
        if (!Files.isRegularFile(index)) {
            log.printf("No grabber index at %s; premium flags stay false%n", index);
            return cards;
        }
        JsonReader.read(index).asObject().object("cards").members().forEach((id, entry) ->
                entry.asObject().find("premium")
                        .map(JsonValue::asObject)
                        .filter(p -> p.bool("available", false))
                        .ifPresent(_ -> cards.add(Integer.valueOf(id))));
        return cards;
    }
}
