package io.github.digitalsmile.tavern.app.settings;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// The values of the Settings page (ADR 0097): speeds, display modes and volumes.
class SettingValuesTest {

    @ParameterizedTest
    @EnumSource(AnimationSpeed.class)
    void aSpeedReadsBackFromItsWord(AnimationSpeed speed) {
        assertEquals(speed, AnimationSpeed.parse(speed.word()));
    }

    @Test
    void speedsAreTheDesignsFactors() {
        assertEquals(1.0, AnimationSpeed.NORMAL.factor());
        assertEquals("1×", AnimationSpeed.NORMAL.label());
        assertEquals("1.5×", AnimationSpeed.FAST.label());
        assertEquals("2×", AnimationSpeed.FASTEST.label());
        assertThrows(IllegalArgumentException.class, () -> AnimationSpeed.parse("ludicrous"));
    }

    @ParameterizedTest
    @EnumSource(DisplayMode.class)
    void aDisplayModeReadsBackFromItsWord(DisplayMode mode) {
        assertEquals(mode, DisplayMode.parse(mode.word()));
    }

    @Test
    void windowedReadsAsAWindow() {
        assertEquals(DisplayMode.WINDOW, DisplayMode.parse(" Windowed "));
        assertThrows(IllegalArgumentException.class, () -> DisplayMode.parse("hologram"));
    }

    @Test
    void volumesStepByTenWithinNoneAndAHundred() {
        var audio = AudioLevels.DEFAULT;
        assertEquals(80, audio.level(AudioBus.MASTER));
        assertEquals(60, audio.level(AudioBus.MUSIC));
        assertEquals(70, audio.step(AudioBus.MASTER, -1).level(AudioBus.MASTER));
        assertEquals(100, audio.step(AudioBus.MASTER, 5).level(AudioBus.MASTER), "not above a hundred");
        assertEquals(0, audio.with(AudioBus.VOICE, -40).level(AudioBus.VOICE), "not below none");
        assertEquals(80, audio.step(AudioBus.MUSIC, 2).level(AudioBus.EFFECTS), "the others stay");
        assertFalse(audio.withMuteUnfocused(false).muteUnfocused());
    }

    @Test
    void everyBusNeedsALevelWithinRange() {
        assertThrows(IllegalArgumentException.class, () -> new AudioLevels(Map.of(AudioBus.MASTER, 50), true));
        assertThrows(IllegalArgumentException.class, () -> new AudioLevels(Map.of(AudioBus.MASTER, 101,
                AudioBus.MUSIC, 0, AudioBus.EFFECTS, 0, AudioBus.VOICE, 0), true));
    }
}
