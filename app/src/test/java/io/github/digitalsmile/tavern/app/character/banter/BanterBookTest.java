package io.github.digitalsmile.tavern.app.character.banter;

import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The game's book of lines (ADR 0158): every Character of the roster has a voice and a greeting of
/// its own in both languages, every voice three short lines for every situation in both, and the
/// book names no one the roster does not know.
class BanterBookTest {

    private static final BanterBook BOOK = BanterBook.standard();
    /// The longest line, in characters: it fits the bubble in two or three lines.
    private static final int LONGEST = 80;

    @Test
    void everyCharacterHasAVoiceAndAGreetingInBothLanguages() {
        var ids = Roster.standard().all().stream().map(CharacterProfile::id).toList();
        assertEquals(56, ids.size());
        assertEquals(new HashSet<>(ids), new HashSet<>(BOOK.characters()), "the book names the roster");
        for (var id : ids) {
            assertTrue(BOOK.voiceNames().contains(BOOK.voice(id)), id + " speaks in a voice the book has");
            for (var language : Language.values()) {
                var greeting = BOOK.greeting(id, language).orElseThrow(() -> new AssertionError(id + " " + language));
                assertFalse(greeting.isBlank());
                assertTrue(greeting.length() <= LONGEST, greeting);
            }
        }
    }

    @Test
    void everyVoiceHasThreeLinesForEverySituationInBothLanguages() {
        assertEquals(List.of("soldier", "noble", "scholar", "rogue", "folk", "mystic", "brute"), BOOK.voiceNames());
        for (var voice : BOOK.voiceNames()) {
            for (var situation : Situation.values()) {
                for (var language : Language.values()) {
                    var lines = BOOK.lines(voice, situation, language);
                    assertEquals(3, lines.size(), voice + " " + situation + " " + language);
                    assertEquals(3, new HashSet<>(lines).size(), "three different lines");
                    lines.forEach(line -> assertTrue(!line.isBlank() && line.length() <= LONGEST, line));
                }
            }
        }
    }

    @Test
    void aCharacterTheBookDoesNotKnowSpeaksInTheFolkVoice() {
        assertEquals(BanterBook.FALLBACK_VOICE, BOOK.voice("nobody"));
        assertTrue(BOOK.greeting("nobody", Language.ENGLISH).isEmpty());
        assertTrue(BOOK.lines("nobody", Situation.GREETING, Language.ENGLISH).isEmpty());
    }
}
