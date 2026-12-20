package io.github.digitalsmile.tavern.tournament.cup;

import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// The presets' words, which the Record keeps finished Cups by (ADR 0173).
class CupPresetTest {

    @Test
    void theWordsAreTheNamesInLowerCase() {
        assertEquals("tavern-cup", CupPreset.TAVERN_CUP.word());
        assertEquals("high-stakes", CupPreset.HIGH_STAKES.word());
        assertEquals("masters", CupPreset.MASTERS.word());
    }

    @ParameterizedTest
    @EnumSource(CupPreset.class)
    void aPresetIsFoundByItsRulesAndByItsWord(CupPreset preset) {
        assertEquals(Optional.of(preset), CupPreset.of(preset.rules()));
        assertEquals(Optional.of(preset), CupPreset.parse(preset.word()));
    }

    @Test
    void aCustomCupIsNoPreset() {
        var custom = new CupRules(4, CupPreset.TAVERN_CUP.rules().rule(), BracketKind.LEAGUE, SeriesFormat.BO1);
        assertEquals(Optional.empty(), CupPreset.of(custom));
        assertEquals(Optional.empty(), CupPreset.parse("custom"));
    }
}
