package io.github.digitalsmile.gwent.tools.cues.voice;

import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonReader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/// How well the grab covers the voice cues: the grabber's card → lines table (`index.json`) and
/// the files on disk. Lines are counted once even when variants of a character share them.
///
/// @param cards           cards looked at
/// @param silent          of those, the ones without a voice line, by id
/// @param lines           distinct line ids of those cards
/// @param filesByLocale   per locale, the lines whose file is on disk
/// @param missingByLocale per locale, the lines without a file (not grabbed, or 404 on the site)
public record VoiceCoverage(int cards, List<Integer> silent, int lines, Map<String, Integer> filesByLocale,
                            Map<String, Integer> missingByLocale) {

    public VoiceCoverage {
        silent = List.copyOf(silent);
        filesByLocale = Map.copyOf(filesByLocale);
        missingByLocale = Map.copyOf(missingByLocale);
    }

    /// Reads `index.json` below `dump`.
    ///
    /// @param scope the cards to look at; every card of the index without one
    public static VoiceCoverage read(Path dump, List<String> locales, Optional<Set<Integer>> scope) throws IOException {
        var index = dump.resolve("index.json");
        if (!Files.isRegularFile(index)) {
            throw new NoSuchFileException(index.toString(), null, "no grabber index; run gwent-tools grab first");
        }
        return of(dump, JsonReader.read(index).asObject(), locales, scope);
    }

    static VoiceCoverage of(Path dump, JsonObject index, List<String> locales, Optional<Set<Integer>> scope) {
        var silent = new TreeSet<Integer>();
        var lines = new TreeMap<String, JsonObject>();
        var cards = new HashSet<Integer>();
        index.object("cards").members().forEach((id, value) -> {
            int cardId = Integer.parseInt(id);
            if (scope.isPresent() && !scope.get().contains(cardId)) {
                return;
            }
            cards.add(cardId);
            var cardLines = value.asObject().find("voiceLines").map(JsonValue::asArray).map(a -> a.map(JsonValue::asObject))
                    .orElse(List.of());
            if (cardLines.isEmpty()) {
                silent.add(cardId);
            }
            cardLines.forEach(line -> lines.putIfAbsent(line.string("lineId"), line));
        });
        var files = new LinkedHashMap<String, Integer>();
        var missing = new LinkedHashMap<String, Integer>();
        for (var locale : locales) {
            int present = 0;
            for (var line : lines.values()) {
                var file = line.find("files").map(JsonValue::asObject).flatMap(f -> f.find(locale)).map(JsonValue::asText);
                if (file.isPresent() && Files.isRegularFile(dump.resolve(file.get()))) {
                    present++;
                }
            }
            files.put(locale, present);
            missing.put(locale, lines.size() - present);
        }
        return new VoiceCoverage(cards.size(), List.copyOf(silent), lines.size(), files, missing);
    }
}
