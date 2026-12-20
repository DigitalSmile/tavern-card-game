package io.github.digitalsmile.tavern.app.match.menu;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.board.HudPanel;
import io.github.digitalsmile.tavern.app.card.face.CardStyle;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.MenuMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.panel.CloseCross;
import io.github.digitalsmile.tavern.app.premium.PremiumPolicy;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.app.widget.Css;
import io.github.digitalsmile.tavern.app.widget.Ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/// The match's pause menu (ADR 0048, ADR 0049, ADR 0095) opens from the HUD and covers the board
/// with a scrim. It offers Resume, Let AI finish, Concede, and Save and exit as applicable.
/// It also offers language, card style and premium settings (ADR 0072), a new match, the main
/// menu (ADR 0076), and Exit (ADR 0082). Placed by `match.css`.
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
    public static final String AUTOPLAY = "menu-autoplay";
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
    /// @param autoplay hands the player's Seat to AI during an unfinished match
    public record Actions(Runnable toggle, Consumer<Language> language, Consumer<CardStyle> cards,
                          Consumer<PremiumPolicy> premium, Runnable newMatch, Optional<Runnable> leave,
                          Optional<Runnable> exit, Optional<Concession> concede, Optional<Runnable> save,
                          Optional<Runnable> autoplay) {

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
            Objects.requireNonNull(autoplay, "autoplay");
        }

        /// The actions of a match that cannot be kept.
        public Actions(Runnable toggle, Consumer<Language> language, Consumer<CardStyle> cards,
                       Consumer<PremiumPolicy> premium, Runnable newMatch, Optional<Runnable> leave,
                       Optional<Runnable> exit, Optional<Concession> concede) {
            this(toggle, language, cards, premium, newMatch, leave, exit, concede, Optional.empty(), Optional.empty());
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
        return new Button(texts.get(MenuMsg.MENU), actions.toggle()).withAttributes(Attributes.NONE.id(BUTTON));
    }

    /// The settings panel on its scrim.
    ///
    /// @param artwork whether the art was found: the panel says when it was not
    /// @param premium whether any premium card was baked: the panel says when none was
    public static Widget panel(Settings settings, Texts texts, Actions actions, boolean artwork, boolean premium) {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts.get(MenuMsg.MENU_TITLE), Attributes.NONE.classes(Css.MENU_TITLE)));
        var pause = new ArrayList<Widget>();
        pause.add(Ui.primary(texts.get(MenuMsg.MENU_RESUME), actions.toggle(), RESUME));
        actions.autoplay().ifPresent(autoplay -> pause.add(
                new Button(texts.get(MenuMsg.MENU_AUTOPLAY), autoplay).withAttributes(Attributes.NONE.id(AUTOPLAY))));
        actions.concede().filter(concession -> !concession.asking()).ifPresent(concession -> pause.add(
                new Button(texts.get(MenuMsg.MENU_CONCEDE), concession.ask())
                        .withAttributes(Attributes.NONE.id(CONCEDE))));
        actions.save().ifPresent(save -> pause.add(
                new Button(texts.get(MenuMsg.MENU_SAVE_EXIT), save).withAttributes(Attributes.NONE.id(SAVE))));
        lines.add(new Row(pause, Attributes.NONE.classes(Css.MENU_BUTTONS)));
        actions.concede().filter(Concession::asking).ifPresent(concession -> {
            lines.add(new Text(texts.get(MenuMsg.CONCEDE_QUESTION),
                    Attributes.NONE.id(CONCEDE_QUESTION).classes(Css.MENU_NOTE)));
            lines.add(new Row(List.of(
                    new Button(texts.get(MenuMsg.MENU_CONCEDE), concession.confirm())
                            .withAttributes(Attributes.NONE.id(CONCEDE_CONFIRM)),
                    Ui.outlined(texts.get(MenuMsg.CONCEDE_CANCEL), concession.cancel(), CONCEDE_CANCEL)),
                    Attributes.NONE.classes(Css.MENU_BUTTONS)));
        });
        lines.add(new Text(texts.get(MenuMsg.MENU_SETTINGS), Attributes.NONE.classes(Css.MENU_TITLE)));
        lines.add(new Text(texts.get(MenuMsg.MENU_LANGUAGE), Attributes.NONE.classes(Css.MENU_LABEL)));
        var languages = new ArrayList<Widget>();
        for (var language : Language.values()) {
            boolean current = language == settings.language();
            languages.add(Ui.choice(language.endonym(), () -> actions.language().accept(language), languageId(language),
                    current));
        }
        lines.add(new Row(languages, Attributes.NONE.classes(Css.MENU_CHOICES)));
        lines.add(new Text(texts.get(MenuMsg.MENU_CARDS), Attributes.NONE.classes(Css.MENU_LABEL)));
        var styles = new ArrayList<Widget>();
        for (var style : CardStyle.values()) {
            boolean current = style == settings.cards();
            styles.add(Ui.choice(texts.get(style == CardStyle.SIMPLE ? MenuMsg.STYLE_SIMPLE : MenuMsg.STYLE_ARTWORK),
                    () -> actions.cards().accept(style), styleId(style), current));
        }
        lines.add(new Row(styles, Attributes.NONE.classes(Css.MENU_CHOICES)));
        if (!artwork) {
            lines.add(new Text(texts.get(MenuMsg.ARTWORK_MISSING), Attributes.NONE.id(NOTE).classes(Css.MENU_NOTE)));
        }
        lines.add(new Text(texts.get(MenuMsg.MENU_PREMIUM), Attributes.NONE.classes(Css.MENU_LABEL)));
        var policies = new ArrayList<Widget>();
        for (var policy : PremiumPolicy.values()) {
            boolean current = policy == settings.premium();
            policies.add(Ui.choice(texts.get(switch (policy) {
                case OFF -> MenuMsg.PREMIUM_OFF;
                case FOCUSED -> MenuMsg.PREMIUM_FOCUSED;
                case ALL -> MenuMsg.PREMIUM_ALL;
            }), () -> actions.premium().accept(policy), premiumId(policy), current));
        }
        lines.add(new Row(policies, Attributes.NONE.classes(Css.MENU_CHOICES)));
        if (!premium) {
            lines.add(new Text(texts.get(MenuMsg.PREMIUM_MISSING),
                    Attributes.NONE.id(PREMIUM_NOTE).classes(Css.MENU_NOTE)));
        }
        var buttons = new ArrayList<Widget>();
        buttons.add(new Button(texts.get(MatchMsg.NEW_MATCH), actions.newMatch())
                .withAttributes(Attributes.NONE.id(NEW_MATCH)));
        actions.leave().ifPresent(leave -> buttons.add(
                new Button(texts.get(MenuMsg.MENU_LEAVE), leave).withAttributes(Attributes.NONE.id(LEAVE))));
        actions.exit().ifPresent(exit -> buttons.add(
                new Button(texts.get(MenuMsg.MENU_EXIT), exit).withAttributes(Attributes.NONE.id(EXIT))));
        lines.add(new Row(buttons, Attributes.NONE.classes(Css.MENU_BUTTONS)));
        // Last, so that it is drawn over the panel's own lines (ADR 0088).
        lines.add(CloseCross.of(CLOSE, actions.toggle()));
        var panel = new Column(lines, Attributes.NONE.id(PANEL));
        return new HudPanel(List.of(panel), Attributes.NONE.id(SCRIM));
    }
}
