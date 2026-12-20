package io.github.digitalsmile.tavern.app.i18n;

import io.github.digitalsmile.tavern.roster.dossier.MemoryKey;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.event.PowerChangeCause;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextsTest {

    private static final Pattern ARGUMENT = Pattern.compile("%(\\d+)\\$s");

    @ParameterizedTest
    @EnumSource(Language.class)
    void everyLanguageHasEveryKey(Language language) {
        var texts = Texts.of(language);
        assertSame(texts, Texts.of(language), "read once");
        assertEquals(language, texts.language());
        assertEquals("Tavern Card Game", texts.get(HomeMsg.HOME_TITLE));
        for (var key : Msg.all()) {
            assertTrue(!texts.pattern(key).isBlank(), language + " " + key);
        }
    }

    @Test
    void translationsTakeTheSameArguments() {
        var english = Texts.english();
        var russian = Texts.of(Language.RUSSIAN);
        for (var key : Msg.all()) {
            assertEquals(arguments(english.pattern(key)), arguments(russian.pattern(key)), key.name());
        }
    }

    @Test
    void russianIsTranslated() {
        var english = Texts.english();
        var russian = Texts.of(Language.RUSSIAN);
        var same = new TreeSet<String>();
        for (var key : Msg.all()) {
            if (english.pattern(key).equals(russian.pattern(key))) {
                same.add(key.name());
            }
        }
        // The game title stays in English. Argument-only patterns and the VS label are shared too.
        assertEquals(Set.of("LOG_MATCH_ENDED", "PROMPT_MATCH_OVER",
                "HOME_TITLE", "QUESTION", "QUESTION_FROM", "RANDOM_DECK", "SIDE_VERSUS", "CUP_STANDING", "CUP_WHO_TIERS",
                "CUSTOM_PICK", "HUB_FIXTURE", "HUB_FIXTURE_PLAYED", "HUB_WATCH_LINE"), same);
    }

    @Test
    void argumentsAreFilledAndPhrasesAreSaidInside() {
        var texts = Texts.english();
        assertEquals("Round 3", texts.get(MatchMsg.ROUND, 3));
        var line = Phrase.of(LogMsg.LOG_GAINS, Phrase.card(7), Phrase.of(Texts.status(Status.LOCK)));
        assertEquals("Card 7 gains lock.", texts.say(line, id -> "Card " + id));
        assertEquals("«Карта 7» получает статус «блокировка».", Texts.of(Language.RUSSIAN).say(line, id -> "Карта " + id));
    }

    @Test
    void everyEnumHasAText() {
        var keys = new HashSet<Msg>();
        for (var status : Status.values()) {
            keys.add(Texts.status(status));
        }
        for (var type : CardType.values()) {
            keys.add(Texts.type(type));
        }
        for (var zone : Zone.values()) {
            keys.add(Texts.zone(zone));
        }
        for (var cause : PowerChangeCause.values()) {
            keys.add(Texts.cause(cause));
        }
        for (var key : MemoryKey.values()) {
            keys.add(Texts.memory(key));
        }
        assertEquals(Status.values().length + CardType.values().length + Zone.values().length
                + PowerChangeCause.values().length + MemoryKey.values().length, keys.size(), "no two share a text");
    }

    @Test
    void aMissingKeyIsRefused() {
        var partial = new HashMap<Msg, String>();
        partial.put(MatchMsg.ROUND, "Round %1$s");
        assertThrows(IllegalArgumentException.class, () -> new Texts(Language.ENGLISH, partial));
        var all = new HashMap<Msg, String>();
        for (var key : Msg.all()) {
            all.put(key, key.name());
        }
        assertEquals("MENU", new Texts(Language.ENGLISH, Map.copyOf(all)).get(MenuMsg.MENU));
    }

    @Test
    void phrasesTakeOnlyWhatCanBeSaid() {
        assertThrows(IllegalArgumentException.class, () -> Phrase.of(MatchMsg.ROUND, 2.5));
        assertNotEquals(Phrase.of(MatchMsg.ROUND, 1), Phrase.of(MatchMsg.ROUND, 2));
    }

    private static Set<String> arguments(String pattern) {
        var out = new TreeSet<String>();
        var matcher = ARGUMENT.matcher(pattern);
        while (matcher.find()) {
            out.add(matcher.group(1));
        }
        return out;
    }
}
