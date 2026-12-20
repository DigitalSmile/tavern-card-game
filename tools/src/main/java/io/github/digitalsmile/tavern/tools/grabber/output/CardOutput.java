package io.github.digitalsmile.tavern.tools.grabber.output;

import io.github.digitalsmile.tavern.json.JsonArray;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.cards.dump.DumpCard;
import io.github.digitalsmile.tavern.tools.grabber.AssetKind;
import io.github.digitalsmile.tavern.tools.grabber.GrabberConfig;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult;
import io.github.digitalsmile.tavern.tools.grabber.http.FetchResult.Missing;
import io.github.digitalsmile.tavern.tools.grabber.layout.AssetLayout;
import io.github.digitalsmile.tavern.tools.grabber.page.CardPage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.TreeMap;

/// Builds the per-card records (`cards/{id}.json`) and the card index (`index.json`) from the
/// dump, the parsed pages and the fetch results.
///
/// The index is the "card → lines table" of the plan (section 8, Audio): voice files are keyed by
/// line id and locale, and variants of a character share lines.
public final class CardOutput {

    private final GrabberConfig config;
    private final AssetLayout layout;
    private final Map<Path, FetchResult> results;

    /// @param results fetch result per target path, from this run
    public CardOutput(GrabberConfig config, AssetLayout layout, Map<Path, FetchResult> results) {
        this.config = config;
        this.layout = layout;
        this.results = results;
    }

    /// Index entry of one card: available files and the voice line table.
    public JsonObject indexEntry(DumpCard card, Map<String, CardPage> pages) {
        var entry = JsonObject.builder()
                .put("artId", card.artId())
                .put("audioId", card.audioId());
        if (config.wants(AssetKind.ART)) {
            entry.put("art", art(card));
        }
        if (config.wants(AssetKind.PREMIUM)) {
            premium(card).ifPresent(p -> entry.put("premium", p));
        }
        if (!pages.isEmpty()) {
            entry.put("voiceLines", voiceLines(pages));
        }
        return entry.build();
    }

    /// Full per-card record: the dump record verbatim plus what the pages add.
    public JsonObject cardRecord(DumpCard card, Map<String, CardPage> pages, JsonObject indexEntry) {
        var site = JsonObject.builder();
        pages.values().stream().map(CardPage::gameVersion).filter(v -> !v.isEmpty()).findFirst()
                .ifPresent(v -> site.put("gameVersion", v));
        pages.values().stream().findFirst().ifPresent(page -> {
            var attributes = JsonObject.builder();
            page.attributes().forEach(attributes::put);
            site.put("attributes", attributes.build());
        });
        var locales = JsonObject.builder();
        for (var locale : config.locales()) {
            var page = pages.get(locale);
            if (page != null) {
                locales.put(locale, JsonObject.builder()
                        .put("name", page.name())
                        .put("category", page.category())
                        .put("ability", page.ability())
                        .put("abilityHtml", page.abilityHtml())
                        .put("keywords", JsonArray.ofStrings(page.keywords()))
                        .put("flavor", page.flavor())
                        .build());
            }
        }
        site.put("locales", locales.build());
        return JsonObject.builder()
                .put("id", card.cardId())
                .put("dump", card.raw())
                .put("site", site.build())
                .put("assets", indexEntry)
                .build();
    }

    public void writeCard(DumpCard card, JsonObject record) throws IOException {
        JsonWriter.writeFile(layout.card(card.cardId()), record);
    }

    /// Card backs of `slugs` that are on disk after this run: slug → relative path.
    public Map<String, String> cardBacks(Collection<String> slugs) {
        var backs = new TreeMap<String, String>();
        for (var slug : slugs) {
            var file = layout.cardBack(slug);
            if (available(file)) {
                backs.put(slug, layout.relative(file));
            }
        }
        return backs;
    }

    /// Writes `index.json`, merged into the previous one: cards and card backs outside this run are
    /// kept, and a card's entry keeps the members (art, premium, voice lines) this run's kinds did
    /// not produce. `--force` does not change that; it only re-downloads.
    public void writeIndex(String dumpVersion, String siteVersion, Map<Integer, JsonObject> entries,
                           Map<String, String> cardBacks) throws IOException {
        var previous = previousIndex();
        var cards = new TreeMap<Integer, JsonValue>();
        previous.find("cards").map(JsonValue::asObject)
                .ifPresent(o -> o.members().forEach((id, entry) -> cards.put(Integer.valueOf(id), entry)));
        entries.forEach((id, entry) -> cards.merge(id, entry, CardOutput::mergeEntries));
        var backs = new TreeMap<String, JsonValue>();
        previous.find("cardBacks").map(JsonValue::asObject).ifPresent(o -> backs.putAll(o.members()));
        cardBacks.forEach((slug, path) -> backs.put(slug, JsonValue.of(path)));

        var cardMembers = JsonObject.builder();
        cards.forEach((id, entry) -> cardMembers.put(Integer.toString(id), entry));
        var backMembers = JsonObject.builder();
        backs.forEach(backMembers::put);
        JsonWriter.writeFile(layout.index(), JsonObject.builder()
                .put("schema", 1)
                .put("dumpVersion", dumpVersion)
                .put("siteVersion", siteVersion)
                .put("cardBacks", backMembers.build())
                .put("cards", cardMembers.build())
                .build());
    }

    private static JsonValue mergeEntries(JsonValue previous, JsonValue current) {
        if (!(previous instanceof JsonObject old)) {
            return current;
        }
        var merged = JsonObject.builder();
        old.members().forEach(merged::put);
        current.asObject().members().forEach(merged::put);
        return merged.build();
    }

    private JsonObject previousIndex() {
        var empty = JsonObject.builder().build();
        if (!Files.isRegularFile(layout.index())) {
            return empty;
        }
        try {
            return JsonReader.read(layout.index()).asObject();
        } catch (IOException | RuntimeException _) {
            // A damaged index is rebuilt from this run alone.
            return empty;
        }
    }

    private JsonObject art(DumpCard card) {
        var sizes = JsonObject.builder();
        for (var size : GrabberConfig.ART_SIZES) {
            var formats = JsonObject.builder();
            var any = false;
            for (var format : config.artFormats()) {
                var file = layout.art(size, card.artId(), format);
                if (available(file)) {
                    formats.put(format, layout.relative(file));
                    any = true;
                }
            }
            if (any) {
                sizes.put(size, formats.build());
            }
        }
        return sizes.build();
    }

    /// `{"available": true, "files": {"mp4": "premium/…"}}`. A card has no premium only when every
    /// format answered 404; after failures or a dry run the state is unknown and left out.
    private Optional<JsonObject> premium(DumpCard card) {
        var files = JsonObject.builder();
        var available = false;
        var known = true;
        for (var format : config.premiumFormats()) {
            var file = layout.premium(card.cardId(), format);
            switch (results.get(file)) {
                case null -> known = false;
                case FetchResult result when result.available() -> {
                    files.put(format, layout.relative(file));
                    available = true;
                }
                case Missing _ -> {
                }
                default -> known = false;
            }
        }
        if (!available && !known) {
            return Optional.empty();
        }
        return Optional.of(JsonObject.builder().put("available", available).put("files", files.build()).build());
    }

    private JsonArray voiceLines(Map<String, CardPage> pages) {
        // Line ids are identical across locales; keep the order of the first locale that has them.
        SequencedMap<String, SequencedMap<String, String>> captions = new LinkedHashMap<>();
        for (var locale : config.locales()) {
            var page = pages.get(locale);
            if (page == null) {
                continue;
            }
            for (var line : page.voiceLines()) {
                captions.computeIfAbsent(line.lineId(), _ -> new LinkedHashMap<>()).put(line.locale(), line.caption());
            }
        }
        var lines = new ArrayList<JsonValue>();
        captions.forEach((lineId, byLocale) -> {
            var files = JsonObject.builder();
            var text = JsonObject.builder();
            byLocale.forEach((locale, caption) -> {
                text.put(locale, caption);
                var file = layout.audio(locale, lineId);
                if (available(file)) {
                    files.put(locale, layout.relative(file));
                }
            });
            lines.add(JsonObject.builder()
                    .put("lineId", lineId)
                    .put("captions", text.build())
                    .put("files", files.build())
                    .build());
        });
        return new JsonArray(lines);
    }

    private boolean available(Path file) {
        var result = results.get(file);
        return result != null && result.available();
    }
}
