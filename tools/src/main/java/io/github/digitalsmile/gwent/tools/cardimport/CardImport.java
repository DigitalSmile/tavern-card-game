package io.github.digitalsmile.gwent.tools.cardimport;

import io.github.digitalsmile.gwent.json.JsonArray;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.json.io.JsonWriter;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.tools.dump.Dump;
import io.github.digitalsmile.gwent.tools.dump.DumpCard;
import io.github.digitalsmile.gwent.tools.dump.DumpReader;
import io.github.digitalsmile.gwent.tools.dump.LocalizedText;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/// `card-import`: dump → `cards.json`, `strings/{locale}.json`, `keywords.json` (plan section 5).
///
/// Every imported card starts with `implemented = false`; the coverage gate is decided at runtime
/// by the card catalog from the registered ability scripts.
public final class CardImport {

    private static final LocalizedText NO_TEXT = new LocalizedText("", "", "", "", "", "");

    private final CardImportConfig config;
    private final PrintStream log;

    public CardImport(CardImportConfig config, PrintStream log) {
        this.config = config;
        this.log = log;
    }

    /// The pure part of the import, separated for tests.
    public record Result(String dumpVersion, List<ImportedCard> cards, Map<Integer, String> excluded) {
    }

    public int run() throws IOException {
        var dump = DumpReader.read(config.data());
        var premium = premiumFlags();
        var result = convert(dump, premium);
        write(dump, result);
        log.printf("Imported %d cards from dump %s into %s; excluded %d%n",
                result.cards().size(), result.dumpVersion(), config.out().toAbsolutePath(), result.excluded().size());
        var reasons = new TreeMap<String, Integer>();
        result.excluded().values().forEach(r -> reasons.merge(r, 1, Integer::sum));
        reasons.forEach((reason, count) -> log.printf("  excluded %4d  %s%n", count, reason));
        var histogram = histogram(result.cards()).get("total");
        log.println("Top keywords (cards per keyword, all in-scope factions):");
        histogram.entrySet().stream().limit(20)
                .forEach(e -> log.printf("  %-14s %d%n", e.getKey(), e.getValue()));
        return 0;
    }

    public static Result convert(Dump dump, Map<Integer, Boolean> premium) {
        var cards = new ArrayList<ImportedCard>();
        var excluded = new TreeMap<Integer, String>();
        for (var card : dump.cards()) {
            var reason = ExclusionRules.reason(card);
            if (reason.isPresent()) {
                excluded.put(card.cardId(), reason.get());
                continue;
            }
            cards.add(imported(card, premium.getOrDefault(card.cardId(), false)));
        }
        cards.sort(Comparator.comparingInt(c -> c.def().id()));
        return new Result(dump.gameVersion(), cards, excluded);
    }

    static ImportedCard imported(DumpCard card, boolean premium) {
        var a = card.attributes();
        var english = card.text("en").orElse(NO_TEXT);
        var def = new CardDef(
                card.cardId(),
                DumpMapping.faction(a.faction()).orElseThrow(),
                DumpMapping.type(a.type()),
                DumpMapping.color(a.color()),
                DumpMapping.rarity(a.rarity()),
                a.power(),
                a.armor(),
                a.provision(),
                DumpMapping.categories(english.category()),
                DumpMapping.keywords(english.abilityHtml()),
                card.artId(),
                premium,
                false);
        return new ImportedCard(def, a.set(), a.set().equals("NonOwnable"), !english.ability().isBlank(),
                card.audioId(), a.related());
    }

    /// Cards per keyword, overall and per faction, most frequent first.
    public static Map<String, Map<String, Integer>> histogram(List<ImportedCard> cards) {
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

    private void write(Dump dump, Result result) throws IOException {
        var out = config.out();
        var cards = new ArrayList<JsonValue>();
        result.cards().forEach(c -> cards.add(c.toJson()));
        var excluded = JsonObject.builder();
        result.excluded().forEach((id, reason) -> excluded.put(Integer.toString(id), reason));
        JsonWriter.writeFile(out.resolve("cards.json"), JsonObject.builder()
                .put("schema", 1)
                .put("dumpVersion", result.dumpVersion())
                .put("cards", new JsonArray(cards))
                .put("excluded", excluded.build())
                .build());

        var kept = Set.copyOf(result.cards().stream().map(c -> c.def().id()).toList());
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
        histogram(result.cards()).forEach((group, counts) -> {
            var counted = JsonObject.builder();
            counts.forEach((keyword, count) -> counted.put(keyword, count));
            keywords.put(group, counted.build());
        });
        JsonWriter.writeFile(out.resolve("keywords.json"), keywords.build());
    }

    /// Premium availability from a grabber run, when one is given.
    private Map<Integer, Boolean> premiumFlags() throws IOException {
        var flags = new HashMap<Integer, Boolean>();
        if (config.grabbed().isEmpty()) {
            return flags;
        }
        var index = config.grabbed().get().resolve("index.json");
        if (!Files.isRegularFile(index)) {
            log.printf("No grabber index at %s; premium flags stay false%n", index);
            return flags;
        }
        JsonReader.read(index).asObject().object("cards").members().forEach((id, entry) ->
                entry.asObject().find("premium")
                        .map(JsonValue::asObject)
                        .ifPresent(p -> flags.put(Integer.valueOf(id), p.bool("available", false))));
        return flags;
    }
}
