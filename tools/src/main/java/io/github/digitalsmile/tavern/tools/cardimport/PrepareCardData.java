package io.github.digitalsmile.tavern.tools.cardimport;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.data.DataFile;
import io.github.digitalsmile.tavern.cards.dump.DumpReader;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.tools.grabber.http.Downloader;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/// Gradle's prepareCardData. The full language=all request can time out, so fetch only the game's locales.
final class PrepareCardData {

    private static final String VERSION = "14.4.0";
    private static final String API = "https://api.gwent.one/?key=data&response=json&version=" + VERSION + "&language=";

    static void main(String[] args) throws IOException, InterruptedException {
        prepare(DataFile.named().orElse(DataFile.DEFAULT), List.of(args).contains("--offline"));
    }

    static void prepare(Path target, boolean offline) throws IOException, InterruptedException {
        var existing = Files.exists(target, LinkOption.NOFOLLOW_LINKS);
        if (!existing && offline) {
            throw new IOException("No card data at " + target + ". Run prepareCardData without --offline.");
        }
        var document = existing ? JsonReader.read(target) : download();
        var dump = DumpReader.parse(document);
        if (!VERSION.equals(dump.gameVersion())) {
            throw new IOException("Expected card data " + VERSION + ", got " + dump.gameVersion());
        }
        var scripts = ScriptRegistry.standard();
        var data = CardData.from(dump, scripts, CardData.LOCALES);
        for (var id : scripts.byCardId().keySet()) {
            data.pool().require(id);
            for (var locale : CardData.LOCALES) {
                if (data.strings(locale).find(id).filter(text -> !text.name().isBlank()).isEmpty()) {
                    throw new IOException("Missing " + locale + " name for card " + id);
                }
            }
        }
        if (!existing) {
            JsonWriter.writeFile(target, document);
        }
        IO.println("Verified " + data.pool().size() + " cards in the game pool (" + VERSION + ") at " + target);
    }

    private static JsonObject download() throws IOException, InterruptedException {
        var http = new Downloader.Options(1, Duration.ZERO, 2, Duration.ofSeconds(2), Duration.ofMinutes(2),
                "tavern-card-game/0.1");
        var responses = new LinkedHashMap<String, JsonObject>();
        var file = Files.createTempFile("tavern-cards-", ".json");
        try (var downloader = new Downloader(http)) {
            for (var locale : CardData.LOCALES) {
                IO.println("Fetching " + VERSION + " card data from gwent.one (" + locale + ")");
                var result = downloader.fetch(URI.create(API + locale), file, true);
                if (!result.available()) {
                    throw new IOException("Could not fetch " + locale + " card data from gwent.one: " + result);
                }
                responses.put(locale, JsonReader.read(file).asObject());
            }
        } finally {
            Files.deleteIfExists(file);
        }
        return merge(responses);
    }

    static JsonObject merge(Map<String, JsonObject> responses) throws IOException {
        var cards = new TreeMap<Integer, LinkedHashMap<String, JsonValue>>();
        for (var locale : CardData.LOCALES) {
            var response = responses.get(locale);
            var request = response.object("request");
            var parameters = request.object("REQUEST");
            if (request.integer("status") != 200 || !VERSION.equals(parameters.string("version"))
                    || !locale.equals(parameters.string("language"))) {
                throw new IOException("Unexpected gwent.one response for " + locale + " " + VERSION);
            }
            for (var row : response.object("response").members().values()) {
                var record = row.asObject();
                var id = record.object("id");
                var attributes = record.object("attributes");
                var card = cards.computeIfAbsent(id.integer("card"), _ -> new LinkedHashMap<>());
                card.putIfAbsent("id", id);
                card.putIfAbsent("attributes", attributes);
                if (!id.equals(card.get("id")) || !attributes.equals(card.get("attributes"))
                        || card.containsKey(locale)) {
                    throw new IOException("Inconsistent or duplicate " + locale + " card " + id.integer("card"));
                }
                var text = new LinkedHashMap<>(record.members());
                text.remove("id");
                text.remove("attributes");
                card.put(locale, new JsonObject(text));
            }
        }
        var rows = JsonObject.builder();
        int index = 0;
        for (var card : cards.values()) {
            if (!card.keySet().containsAll(CardData.LOCALES)) {
                throw new IOException("Incomplete translations for card " + card.get("id").asObject().integer("card"));
            }
            rows.put(Integer.toString(index++), new JsonObject(card));
        }
        var parameters = JsonObject.builder().put("version", VERSION).build();
        return JsonObject.builder().put("request", JsonObject.builder().put("REQUEST", parameters).build())
                .put("response", rows.build()).build();
    }
}
