package io.github.digitalsmile.tavern.json;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WordsTest {

    enum CupPreset {
        TAVERN_CUP, MASTERS, R1_CHEAP_LONG_R3
    }

    @Test
    void wordIsTheNameInLowerCaseWithDashes() {
        assertEquals("tavern-cup", Words.of(CupPreset.TAVERN_CUP));
        assertEquals("masters", Words.of(CupPreset.MASTERS));
        assertEquals("r1-cheap-long-r3", Words.of(CupPreset.R1_CHEAP_LONG_R3));
    }

    @ParameterizedTest
    @EnumSource(CupPreset.class)
    void everyWordReadsBack(CupPreset preset) {
        assertEquals(Optional.of(preset), Words.find(CupPreset.class, Words.of(preset)));
        assertEquals(preset, Words.parse(CupPreset.class, Words.of(preset)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"TAVERN_CUP", "tavern_cup", "Tavern-Cup", " tavern-cup", "tavern", ""})
    void onlyTheExactWordMatches(String word) {
        assertEquals(Optional.empty(), Words.find(CupPreset.class, word));
    }

    @Test
    void parseNamesTheTypeOfAnUnknownWord() {
        var error = assertThrows(JsonException.class, () -> Words.parse(CupPreset.class, "redania"));

        assertEquals("unknown cup preset 'redania'", error.getMessage());
    }

    record HandPicked() {
    }

    @Test
    void aTypesWordIsItsSimpleNameInLowerCaseWithDashes() {
        assertEquals("hand-picked", Words.ofType(HandPicked.class));
        assertEquals("cup-preset", Words.ofType(CupPreset.class));
        assertEquals("words-test", Words.ofType(WordsTest.class));
    }
}
