package io.github.digitalsmile.gwent.app.match.menu;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.board.HudPanel;
import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.panel.CloseCross;
import io.github.digitalsmile.gwent.app.premium.PremiumPolicy;
import io.github.digitalsmile.gwent.app.settings.Settings;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/// The match's pause menu (ADR 0048, ADR 0049, ADR 0095): a button in the HUD's corner and, while
/// open, the panel on a scrim that stops the pointer. The panel offers Resume and, while the match
/// goes on, Concede (asked once more before it counts); then the settings: the languages (each named
/// in itself, the current one pressed), the card styles, which premium cards play (ADR 0072); then a
/// new match, the way back to the main menu (ADR 0076), quitting the game (ADR 0082), and closing
/// it. Placed by `match.css`.
public final class MatchMenu {

    public static final String BUTTON = "menu-button";
    public static final String SCRIM = "menu-scrim";
    public static final String PANEL = "menu-panel";
    public static final String CLOSE = "menu-close";
    public static final String NEW_MATCH = "menu-new-match";
    public static final String LEAVE = "menu-leave";
    public static final String EXIT = "menu-exit";
    public static final String NOTE = "menu-note";
    public static final String PREMIUM_NOTE = "menu-premium-note";
    public static final String RESUME = "menu-resume";
    public static final String CONCEDE = "menu-concede";
    public static final String CONCEDE_QUESTION = "menu-concede-question";
    public static final String CONCEDE_CONFIRM = "menu-concede-confirm";
    public static final String CONCEDE_CANCEL = "menu-concede-cancel";
    /// Save and exit (ADR 0102).
    public static final String SAVE = "menu-save";

    private MatchMenu() {
    }

    /// What the menu's buttons do.
    ///
    /// @param toggle   opens or closes the panel
    /// @param language switches the language
    /// @param cards    switches the card style
    /// @param premium  switches which premium cards play
    /// @param newMatch starts a new match
    /// @param leave    leaves the match for the main menu (ADR 0076), when there is one
    /// @param exit     quits the game (ADR 0082), when the game can
    /// @param concede  gives the match up (ADR 0095), while it goes on
    /// @param save     keeps the unfinished match and leaves it (ADR 0102), when it can be kept
    public record Actions(Runnable toggle, Consumer<Language> language, Consumer<CardStyle> cards,
                          Consumer<PremiumPolicy> premium, Runnable newMatch, Optional<Runnable> leave,
                          Optional<Runnable> exit, Optional<Concession> concede, Optional<Runnable> save) {

        public Actions {
            Objects.requireNonNull(toggle, "toggle");
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(cards, "cards");
            Objects.requireNonNull(premium, "premium");
            Objects.requireNonNull(newMatch, "newMatch");
            Objects.requireNonNull(leave, "leave");
            Objects.requireNonNull(exit, "exit");
            Objects.requireNonNull(concede, "concede");
            Objects.requireNonNull(save, "save");
        }

        /// The actions of a match that cannot be kept.
        public Actions(Runnable toggle, Consumer<Language> language, Consumer<CardStyle> cards,
                       Consumer<PremiumPolicy> premium, Runnable newMatch, Optional<Runnable> leave,
                       Optional<Runnable> exit, Optional<Concession> concede) {
            this(toggle, language, cards, premium, newMatch, leave, exit, concede, Optional.empty());
        }

        /// The actions of a match that cannot be conceded.
        public Actions(Runnable toggle, Consumer<Language> language, Consumer<CardStyle> cards,
                       Consumer<PremiumPolicy> premium, Runnable newMatch, Optional<Runnable> leave,
                       Optional<Runnable> exit) {
            this(toggle, language, cards, premium, newMatch, leave, exit, Optional.empty());
        }

        /// The actions of a match that cannot quit the game.
        public Actions(Runnable toggle, Consumer<Language> language, Consumer<CardStyle> cards,
                       Consumer<PremiumPolicy> premium, Runnable newMatch, Optional<Runnable> leave) {
            this(toggle, language, cards, premium, newMatch, leave, Optional.empty());
        }

        /// The actions of a match with no menu to go back to.
        public Actions(Runnable toggle, Consumer<Language> language, Consumer<CardStyle> cards,
                       Consumer<PremiumPolicy> premium, Runnable newMatch) {
            this(toggle, language, cards, premium, newMatch, Optional.empty(), Optional.empty());
        }
    }

    /// Concede and its question (ADR 0095).
    ///
    /// @param ask     asks whether the match is to be given up
    /// @param confirm gives it up
    /// @param cancel  takes the question back
    /// @param asking  whether the question is up
    public record Concession(Runnable ask, Runnable confirm, Runnable cancel, boolean asking) {

        public Concession {
            Objects.requireNonNull(ask, "ask");
            Objects.requireNonNull(confirm, "confirm");
            Objects.requireNonNull(cancel, "cancel");
        }
    }

    /// The id of the button that picks `language`.
    public static String languageId(Language language) {
        return "menu-language-" + language.code();
    }

    /// The id of the button that picks `style`.
    public static String styleId(CardStyle style) {
        return "menu-cards-" + style.word();
    }

    /// The id of the button that picks `policy`.
    public static String premiumId(PremiumPolicy policy) {
        return "menu-premium-" + policy.word();
    }

    /// The menu's button, which the HUD puts in its corner.
    public static Widget button(Texts texts, Actions actions) {
        return new Button(texts.get(Msg.MENU), actions.toggle()).withAttributes(Attributes.NONE.id(BUTTON));
    }

    /// The settings panel on its scrim.
    ///
    /// @param artwork whether the art was found: the panel says when it was not
    /// @param premium whether any premium card was baked: the panel says when none was
    public static Widget panel(Settings settings, Texts texts, Actions actions, boolean artwork, boolean premium) {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts.get(Msg.MENU_TITLE), Attributes.NONE.classes("menu-title")));
        var pause = new ArrayList<Widget>();
        pause.add(new Button(texts.get(Msg.MENU_RESUME), actions.toggle())
                .withAttributes(Attributes.NONE.id(RESUME).classes("primary")));
        actions.concede().filter(concession -> !concession.asking()).ifPresent(concession -> pause.add(
                new Button(texts.get(Msg.MENU_CONCEDE), concession.ask()).withAttributes(Attributes.NONE.id(CONCEDE))));
        actions.save().ifPresent(save -> pause.add(
                new Button(texts.get(Msg.MENU_SAVE_EXIT), save).withAttributes(Attributes.NONE.id(SAVE))));
        lines.add(new Row(pause, Attributes.NONE.classes("menu-buttons")));
        actions.concede().filter(Concession::asking).ifPresent(concession -> {
            lines.add(new Text(texts.get(Msg.CONCEDE_QUESTION), Attributes.NONE.id(CONCEDE_QUESTION).classes("menu-note")));
            lines.add(new Row(List.of(
                    new Button(texts.get(Msg.MENU_CONCEDE), concession.confirm())
                            .withAttributes(Attributes.NONE.id(CONCEDE_CONFIRM)),
                    new Button(texts.get(Msg.CONCEDE_CANCEL), concession.cancel())
                            .withAttributes(Attributes.NONE.id(CONCEDE_CANCEL).classes("outlined"))),
                    Attributes.NONE.classes("menu-buttons")));
        });
        lines.add(new Text(texts.get(Msg.MENU_SETTINGS), Attributes.NONE.classes("menu-title")));
        lines.add(new Text(texts.get(Msg.MENU_LANGUAGE), Attributes.NONE.classes("menu-label")));
        var languages = new ArrayList<Widget>();
        for (var language : Language.values()) {
            boolean current = language == settings.language();
            languages.add(new Button(language.endonym(), () -> actions.language().accept(language))
                    .disabled(current)
                    .withAttributes(Attributes.NONE.id(languageId(language)).classes(current ? "primary" : "outlined")));
        }
        lines.add(new Row(languages, Attributes.NONE.classes("menu-choices")));
        lines.add(new Text(texts.get(Msg.MENU_CARDS), Attributes.NONE.classes("menu-label")));
        var styles = new ArrayList<Widget>();
        for (var style : CardStyle.values()) {
            boolean current = style == settings.cards();
            styles.add(new Button(texts.get(style == CardStyle.SIMPLE ? Msg.STYLE_SIMPLE : Msg.STYLE_ARTWORK),
                    () -> actions.cards().accept(style))
                    .disabled(current)
                    .withAttributes(Attributes.NONE.id(styleId(style)).classes(current ? "primary" : "outlined")));
        }
        lines.add(new Row(styles, Attributes.NONE.classes("menu-choices")));
        if (!artwork) {
            lines.add(new Text(texts.get(Msg.ARTWORK_MISSING), Attributes.NONE.id(NOTE).classes("menu-note")));
        }
        lines.add(new Text(texts.get(Msg.MENU_PREMIUM), Attributes.NONE.classes("menu-label")));
        var policies = new ArrayList<Widget>();
        for (var policy : PremiumPolicy.values()) {
            boolean current = policy == settings.premium();
            policies.add(new Button(texts.get(switch (policy) {
                case OFF -> Msg.PREMIUM_OFF;
                case FOCUSED -> Msg.PREMIUM_FOCUSED;
                case ALL -> Msg.PREMIUM_ALL;
            }), () -> actions.premium().accept(policy))
                    .disabled(current)
                    .withAttributes(Attributes.NONE.id(premiumId(policy)).classes(current ? "primary" : "outlined")));
        }
        lines.add(new Row(policies, Attributes.NONE.classes("menu-choices")));
        if (!premium) {
            lines.add(new Text(texts.get(Msg.PREMIUM_MISSING), Attributes.NONE.id(PREMIUM_NOTE).classes("menu-note")));
        }
        var buttons = new ArrayList<Widget>();
        buttons.add(new Button(texts.get(Msg.NEW_MATCH), actions.newMatch()).withAttributes(Attributes.NONE.id(NEW_MATCH)));
        actions.leave().ifPresent(leave -> buttons.add(
                new Button(texts.get(Msg.MENU_LEAVE), leave).withAttributes(Attributes.NONE.id(LEAVE))));
        actions.exit().ifPresent(exit -> buttons.add(
                new Button(texts.get(Msg.MENU_EXIT), exit).withAttributes(Attributes.NONE.id(EXIT))));
        lines.add(new Row(buttons, Attributes.NONE.classes("menu-buttons")));
        // Last, so that it is drawn over the panel's own lines (ADR 0088).
        lines.add(CloseCross.of(CLOSE, actions.toggle()));
        var panel = new Column(lines, Attributes.NONE.id(PANEL));
        return new HudPanel(List.of(panel), Attributes.NONE.id(SCRIM));
    }
}
