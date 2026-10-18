package io.github.digitalsmile.gwent.app.flow;

import dev.goldberry.widgets.controls.button.Button;
import io.github.digitalsmile.gwent.app.fixture.UiSession;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.settings.AnimationSpeed;
import io.github.digitalsmile.gwent.app.settings.AudioBus;
import io.github.digitalsmile.gwent.app.settings.AudioLevels;
import io.github.digitalsmile.gwent.app.settings.DisplayMode;
import io.github.digitalsmile.gwent.app.settings.SettingsView;
import io.github.digitalsmile.gwent.profile.record.Difficulty;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Settings page: every choice kept at once.
@Tag("data")
class FlowScreenSettingsTest extends FlowScreenTestBase {

    @Test
    void theLanguageSwitchesInSettingsAtOnceAndIsKept() {
        open(ProfileStore.inMemory());
        click(FlowScreen.SETTINGS);
        click(SettingsView.choiceId("language", Language.RUSSIAN.code()));
        assertEquals(Language.RUSSIAN, settings.load().language());
        assertTrue(chosen(SettingsView.choiceId("language", Language.RUSSIAN.code())));
        assertEquals("Скорость, сложность и детализация меняются со следующего матча.", text(SettingsView.NEXT_MATCH), "at once");
        click(FlowScreen.BACK);
        assertEquals("Новая игра", ((Button) element(FlowScreen.NEW_GAME).widget()).label());
    }

    @Test
    void settingsAreKeptAtOnceAndTheDisplayIsApplied() {
        open(ProfileStore.inMemory());
        click(FlowScreen.SETTINGS);
        click(SettingsView.choiceId("display", "window"));
        assertEquals(List.of(DisplayMode.WINDOW), displays, "applied at once");
        click(SettingsView.choiceId("quality", "high"));
        click(SettingsView.choiceId("speed", "fastest"));
        click(SettingsView.choiceId("difficulty", "hard"));
        UiSession.slide(session, SettingsView.volumeId(AudioBus.MUSIC), 50);
        assertTrue(chosen(SettingsView.MUTE), "muted when unfocused by default");
        click(SettingsView.MUTE);
        var kept = settings.load();
        assertEquals(DisplayMode.WINDOW, kept.display());
        assertEquals("high", kept.quality().word());
        assertEquals(AnimationSpeed.FASTEST, kept.speed());
        assertEquals(Difficulty.HARD, kept.difficulty());
        assertEquals(AudioLevels.DEFAULT.level(AudioBus.MUSIC) - AudioLevels.STEP, kept.audio().level(AudioBus.MUSIC));
        assertFalse(kept.audio().muteUnfocused());
        assertEquals("50", text(SettingsView.volumeId(AudioBus.MUSIC) + "-level"));
        assertEquals(List.of(DisplayMode.WINDOW), displays, "only a display change moves the window");
    }
}
