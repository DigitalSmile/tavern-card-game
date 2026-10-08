package io.github.digitalsmile.gwent.app.settings;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.premium.PremiumPolicy;
import io.github.digitalsmile.gwent.profile.record.Difficulty;
import io.github.digitalsmile.gwent.render.quality.Tier;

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
/// Speed and quality apply from the next match. Every press hands the changed [Settings] to `change`.
public final class SettingsView {

    public static final String NEXT_MATCH = "settings-next-match";
    public static final String NO_SOUND = "settings-no-sound";

    private SettingsView() {
    }

    /// The id of the button that sets `group` to `word`: `settings-language-ru`, `settings-quality-high`.
    public static String choiceId(String group, String word) {
        return "settings-" + group + "-" + word;
    }

    /// The id of `bus`'s volume (`settings-volume-music`), and with `-down` or `-up` its buttons.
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
                new Text(texts.get(Msg.SETTINGS_NEXT_MATCH), Attributes.NONE.id(NEXT_MATCH).classes("home-note"))),
                Attributes.NONE.classes("settings-page"));
    }

    private static List<Widget> gameplay(Settings settings, Texts texts, Consumer<Settings> change) {
        var lines = new ArrayList<Widget>();
        lines.add(heading(texts.get(Msg.SETTINGS_GAMEPLAY)));
        lines.add(label(texts.get(Msg.MENU_LANGUAGE)));
        lines.add(choices("language", List.of(Language.values()), settings.language(), Language::code,
                Language::endonym, language -> change.accept(settings.withLanguage(language))));
        lines.add(label(texts.get(Msg.SETTINGS_SPEED)));
        lines.add(choices("speed", List.of(AnimationSpeed.values()), settings.speed(), AnimationSpeed::word,
                AnimationSpeed::label, speed -> change.accept(settings.withSpeed(speed))));
        lines.add(label(texts.get(Msg.SETTINGS_DIFFICULTY)));
        lines.add(choices("difficulty", List.of(Difficulty.values()), settings.difficulty(), Difficulty::word,
                difficulty -> texts.get(switch (difficulty) {
                    case STORY -> Msg.DIFFICULTY_STORY;
                    case NORMAL -> Msg.DIFFICULTY_NORMAL;
                    case HARD -> Msg.DIFFICULTY_HARD;
                }), difficulty -> change.accept(settings.withDifficulty(difficulty))));
        return lines;
    }

    private static List<Widget> video(Settings settings, Texts texts, Consumer<Settings> change) {
        var lines = new ArrayList<Widget>();
        lines.add(heading(texts.get(Msg.SETTINGS_VIDEO)));
        lines.add(label(texts.get(Msg.SETTINGS_DISPLAY)));
        lines.add(choices("display", List.of(DisplayMode.values()), settings.display(), DisplayMode::word,
                mode -> texts.get(mode == DisplayMode.FULLSCREEN ? Msg.DISPLAY_FULLSCREEN : Msg.DISPLAY_WINDOW),
                mode -> change.accept(settings.withDisplay(mode))));
        lines.add(label(texts.get(Msg.SETTINGS_QUALITY)));
        lines.add(choices("quality", List.of(Tier.values()), settings.quality(), Tier::word,
                tier -> texts.get(switch (tier) {
                    case LOW -> Msg.QUALITY_LOW;
                    case MEDIUM -> Msg.QUALITY_MEDIUM;
                    case HIGH -> Msg.QUALITY_HIGH;
                }), tier -> change.accept(settings.withQuality(tier))));
        lines.add(label(texts.get(Msg.MENU_CARDS)));
        lines.add(choices("cards", List.of(CardStyle.values()), settings.cards(), CardStyle::word,
                style -> texts.get(style == CardStyle.SIMPLE ? Msg.STYLE_SIMPLE : Msg.STYLE_ARTWORK),
                style -> change.accept(settings.withCards(style))));
        lines.add(label(texts.get(Msg.MENU_PREMIUM)));
        lines.add(choices("premium", List.of(PremiumPolicy.values()), settings.premium(), PremiumPolicy::word,
                policy -> texts.get(switch (policy) {
                    case OFF -> Msg.PREMIUM_OFF;
                    case FOCUSED -> Msg.PREMIUM_FOCUSED;
                    case ALL -> Msg.PREMIUM_ALL;
                }), policy -> change.accept(settings.withPremium(policy))));
        return lines;
    }

    private static List<Widget> audio(Settings settings, Texts texts, Consumer<Settings> change) {
        var lines = new ArrayList<Widget>();
        lines.add(heading(texts.get(Msg.SETTINGS_AUDIO)));
        var audio = settings.audio();
        for (var bus : AudioBus.values()) {
            lines.add(new Row(List.of(
                    new Text(texts.get(switch (bus) {
                        case MASTER -> Msg.AUDIO_MASTER;
                        case MUSIC -> Msg.AUDIO_MUSIC;
                        case EFFECTS -> Msg.AUDIO_EFFECTS;
                        case VOICE -> Msg.AUDIO_VOICE;
                    }), Attributes.NONE.classes("home-label", "settings-bus")),
                    new Button("−", () -> change.accept(settings.withAudio(audio.step(bus, -1))))
                            .disabled(audio.level(bus) == 0)
                            .withAttributes(Attributes.NONE.id(volumeId(bus) + "-down").classes("outlined")),
                    new Text(String.valueOf(audio.level(bus)),
                            Attributes.NONE.id(volumeId(bus)).classes("home-label", "settings-level")),
                    new Button("+", () -> change.accept(settings.withAudio(audio.step(bus, 1))))
                            .disabled(audio.level(bus) == AudioLevels.MAX)
                            .withAttributes(Attributes.NONE.id(volumeId(bus) + "-up").classes("outlined"))),
                    Attributes.NONE.classes("home-row")));
        }
        lines.add(label(texts.get(Msg.AUDIO_MUTE_UNFOCUSED)));
        lines.add(choices("mute", List.of(true, false), audio.muteUnfocused(), on -> on ? "on" : "off",
                on -> texts.get(on ? Msg.SETTINGS_ON : Msg.SETTINGS_OFF),
                on -> change.accept(settings.withAudio(audio.withMuteUnfocused(on)))));
        lines.add(new Text(texts.get(Msg.AUDIO_NO_SOUND), Attributes.NONE.id(NO_SOUND).classes("home-note")));
        return lines;
    }

    private static <T> Widget choices(String group, List<T> values, T current, Function<T, String> word,
                                      Function<T, String> name, Consumer<T> choose) {
        var buttons = new ArrayList<Widget>();
        for (var value : values) {
            boolean on = value.equals(current);
            buttons.add(new Button(name.apply(value), () -> choose.accept(value)).disabled(on)
                    .withAttributes(Attributes.NONE.id(choiceId(group, word.apply(value)))
                            .classes(on ? "primary" : "outlined")));
        }
        return new Row(buttons, Attributes.NONE.classes("settings-choices"));
    }

    private static Widget group(List<Widget> lines) {
        return new Column(lines, Attributes.NONE.classes("settings-group-column"));
    }

    private static Widget heading(String text) {
        return new Text(text, Attributes.NONE.classes("settings-group"));
    }

    private static Widget label(String text) {
        return new Text(text, Attributes.NONE.classes("home-label"));
    }
}
