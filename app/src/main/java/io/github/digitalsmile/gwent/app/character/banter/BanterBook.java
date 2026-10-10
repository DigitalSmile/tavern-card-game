package io.github.digitalsmile.gwent.app.character.banter;

import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonReader;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// The Characters' lines (ADR 0158), from `banter.json` beside this class: each Character's voice
/// (`soldier`, `noble` …), each voice's lines by [Situation] in each language, and each Character's own
/// greeting. A Character the book does not know speaks in the folk voice.
public final class BanterBook {

    /// The voice of a Character the book does not name.
    public static final String FALLBACK_VOICE = "folk";

    private static final class Standard {
        static final BanterBook BOOK = read();
    }

    private final JsonObject voices;
    private final JsonObject lines;
    private final JsonObject greetings;

    BanterBook(JsonObject book) {
        Objects.requireNonNull(book, "book");
        this.voices = book.object("voices");
        this.lines = book.object("lines");
        this.greetings = book.object("greetings");
    }

    /// The game's book, read once.
    public static BanterBook standard() {
        return Standard.BOOK;
    }

    private static BanterBook read() {
        try (InputStream in = BanterBook.class.getResourceAsStream("banter.json")) {
            if (in == null) {
                throw new IllegalStateException("banter.json is missing beside " + BanterBook.class.getName());
            }
            return new BanterBook(JsonReader.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)).asObject());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /// The voice `character` (a roster id) speaks in.
    public String voice(String character) {
        return voices.find(character).map(JsonValue::asText).orElse(FALLBACK_VOICE);
    }

    /// The voices the book has lines for.
    public List<String> voiceNames() {
        return List.copyOf(lines.members().keySet());
    }

    /// The Characters the book names a voice for.
    public List<String> characters() {
        return List.copyOf(voices.members().keySet());
    }

    /// `voice`'s lines for `situation` in `language`; none when the book has none.
    public List<String> lines(String voice, Situation situation, Language language) {
        return lines.find(voice).map(JsonValue::asObject)
                .flatMap(byVoice -> byVoice.find(situation.key()))
                .map(JsonValue::asObject)
                .flatMap(byLanguage -> byLanguage.find(language.code()))
                .map(found -> found.asArray().values().stream().map(JsonValue::asText).toList())
                .orElse(List.of());
    }

    /// `character`'s own greeting in `language`, if the book has one.
    public Optional<String> greeting(String character, Language language) {
        return greetings.find(character).map(JsonValue::asObject).flatMap(found -> found.find(language.code()))
                .map(JsonValue::asText);
    }
}
