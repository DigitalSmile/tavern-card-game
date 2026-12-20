package io.github.digitalsmile.tavern.app.settings;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.Scale;
import dev.goldberry.widgets.controls.slider.Slider;
import dev.goldberry.widgets.controls.toggle.Toggle;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.card.face.CardStyle;
import io.github.digitalsmile.tavern.app.control.ChoiceBar;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.MenuMsg;
import io.github.digitalsmile.tavern.app.i18n.SettingsMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.premium.PremiumPolicy;
import io.github.digitalsmile.tavern.app.widget.Css;
import io.github.digitalsmile.tavern.app.widget.Ui;
import io.github.digitalsmile.tavern.profile.record.Difficulty;
import io.github.digitalsmile.tavern.render.quality.Tier;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/// The Settings page (ADR 0097; game-flow 7.2, design system 10): game-flow's three groups side by
/// side:
///
/// - **Gameplay:** the language, which applies at once, the animation speed, and the difficulty (ADR
///   0106), which the next match plays at;
/// - **Video:** fullscreen or a window, which applies at once, the board's quality tier, the card
///   faces and which premium cards play;
/// - **Audio:** the master, music, effects and voice volumes and the mute when unfocused, kept for
///   when there is sound.
///
/// Speed and quality apply from the next match. Every press hands the changed [Settings] to `change`. Since
/// ADR 0189 each choice is a [ChoiceBar], each volume a slider and the mute a switch.
public final class SettingsView {

    public static final String NEXT_MATCH = "settings-next-match";
    public static final String NO_SOUND = "settings-no-sound";
    /// The switch of the mute when unfocused (ADR 0189).
    public static final String MUTE = "settings-mute";

    private SettingsView() {
    }

    /// The id of the segment that sets `group` to `word`: `settings-language-ru`, `settings-quality-high`; the
    /// group's bar is `settings-<group>`.
    public static String choiceId(String group, String word) {
        return "settings-" + group + "-" + word;
    }

    /// The id of `bus`'s volume slider (`settings-volume-music`), and with `-level` its number.
    public static String volumeId(AudioBus bus) {
        return "settings-volume-" + bus.word();
    }

    /// The page's groups for `settings`, in `texts`' language.
    public static Widget of(Settings settings, Texts texts, Consumer<Settings> change) {
        return new Column(List.of(
                new Row(List.of(
                        group(gameplay(settings, texts, change)),
                        group(video(settings, texts, change)),
                        group(audio(settings, texts, change))),
                        Attributes.NONE.classes("settings-groups")),
                Ui.note(texts.get(SettingsMsg.SETTINGS_NEXT_MATCH), NEXT_MATCH)),
                Attributes.NONE.classes("settings-page"));
    }

    private static List<Widget> gameplay(Settings settings, Texts texts, Consumer<Settings> change) {
        var lines = new ArrayList<Widget>();
        lines.add(heading(texts.get(SettingsMsg.SETTINGS_GAMEPLAY)));
        lines.add(Ui.label(texts.get(MenuMsg.MENU_LANGUAGE)));
        lines.add(choices("language", List.of(Language.values()), settings.language(), Language::code,
                Language::endonym, language -> change.accept(settings.withLanguage(language))));
        lines.add(Ui.label(texts.get(SettingsMsg.SETTINGS_SPEED)));
        lines.add(choices("speed", List.of(AnimationSpeed.values()), settings.speed(), AnimationSpeed::word,
                AnimationSpeed::label, speed -> change.accept(settings.withSpeed(speed))));
        lines.add(Ui.label(texts.get(SettingsMsg.SETTINGS_DIFFICULTY)));
        lines.add(choices("difficulty", List.of(Difficulty.values()), settings.difficulty(), Difficulty::word,
                difficulty -> texts.get(switch (difficulty) {
                    case STORY -> SettingsMsg.DIFFICULTY_STORY;
                    case NORMAL -> SettingsMsg.DIFFICULTY_NORMAL;
                    case HARD -> SettingsMsg.DIFFICULTY_HARD;
                }), difficulty -> change.accept(settings.withDifficulty(difficulty))));
        return lines;
    }

    private static List<Widget> video(Settings settings, Texts texts, Consumer<Settings> change) {
        var lines = new ArrayList<Widget>();
        lines.add(heading(texts.get(SettingsMsg.SETTINGS_VIDEO)));
        lines.add(Ui.label(texts.get(SettingsMsg.SETTINGS_DISPLAY)));
        lines.add(choices("display", List.of(DisplayMode.values()), settings.display(), DisplayMode::word,
                mode -> texts.get(mode == DisplayMode.FULLSCREEN ? SettingsMsg.DISPLAY_FULLSCREEN
                        : SettingsMsg.DISPLAY_WINDOW),
                mode -> change.accept(settings.withDisplay(mode))));
        lines.add(Ui.label(texts.get(SettingsMsg.SETTINGS_QUALITY)));
        lines.add(choices("quality", List.of(Tier.values()), settings.quality(), Tier::word,
                tier -> texts.get(switch (tier) {
                    case LOW -> SettingsMsg.QUALITY_LOW;
                    case MEDIUM -> SettingsMsg.QUALITY_MEDIUM;
                    case HIGH -> SettingsMsg.QUALITY_HIGH;
                }), tier -> change.accept(settings.withQuality(tier))));
        lines.add(Ui.label(texts.get(MenuMsg.MENU_CARDS)));
        lines.add(choices("cards", List.of(CardStyle.values()), settings.cards(), CardStyle::word,
                style -> texts.get(style == CardStyle.SIMPLE ? MenuMsg.STYLE_SIMPLE : MenuMsg.STYLE_ARTWORK),
                style -> change.accept(settings.withCards(style))));
        lines.add(Ui.label(texts.get(MenuMsg.MENU_PREMIUM)));
        lines.add(choices("premium", List.of(PremiumPolicy.values()), settings.premium(), PremiumPolicy::word,
                policy -> texts.get(switch (policy) {
                    case OFF -> MenuMsg.PREMIUM_OFF;
                    case FOCUSED -> MenuMsg.PREMIUM_FOCUSED;
                    case ALL -> MenuMsg.PREMIUM_ALL;
                }), policy -> change.accept(settings.withPremium(policy))));
        return lines;
    }

    private static List<Widget> audio(Settings settings, Texts texts, Consumer<Settings> change) {
        var lines = new ArrayList<Widget>();
        lines.add(heading(texts.get(SettingsMsg.SETTINGS_AUDIO)));
        var audio = settings.audio();
        for (var bus : AudioBus.values()) {
            lines.add(Ui.row(List.of(
                    new Text(texts.get(switch (bus) {
                        case MASTER -> SettingsMsg.AUDIO_MASTER;
                        case MUSIC -> SettingsMsg.AUDIO_MUSIC;
                        case EFFECTS -> SettingsMsg.AUDIO_EFFECTS;
                        case VOICE -> SettingsMsg.AUDIO_VOICE;
                    }), Attributes.NONE.classes(Css.HOME_LABEL, "settings-bus")),
                    new Slider(0, AudioLevels.MAX, audio.level(bus), AudioLevels.STEP, 0, null, Scale.LINEAR, null,
                            level -> change.accept(settings.withAudio(audio.with(bus, (int) Math.round(level)))), false,
                            Attributes.NONE.id(volumeId(bus)).classes("settings-volume")),
                    new Text(String.valueOf(audio.level(bus)), Attributes.NONE.id(volumeId(bus) + "-level")
                            .classes(Css.HOME_LABEL, "settings-level")))));
        }
        lines.add(new Toggle(texts.get(SettingsMsg.AUDIO_MUTE_UNFOCUSED), audio.muteUnfocused(), null,
                on -> change.accept(settings.withAudio(audio.withMuteUnfocused(on))), false,
                Attributes.NONE.id(MUTE).classes(Css.HOME_SWITCH)));
        lines.add(Ui.note(texts.get(SettingsMsg.AUDIO_NO_SOUND), NO_SOUND));
        return lines;
    }

    private static <T> Widget choices(String group, List<T> values, T current, Function<T, String> word,
                                      Function<T, String> name, Consumer<T> choose) {
        return ChoiceBar.of("settings-" + group, ChoiceBar.choices(values, value -> choiceId(group, word.apply(value)),
                name), current, choose);
    }

    private static Widget group(List<Widget> lines) {
        return new Column(lines, Attributes.NONE.classes("settings-group-column"));
    }

    private static Widget heading(String text) {
        return new Text(text, Attributes.NONE.classes("settings-group"));
    }
}
