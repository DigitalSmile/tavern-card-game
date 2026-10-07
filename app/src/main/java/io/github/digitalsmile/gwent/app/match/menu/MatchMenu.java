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

/// The match's menu (ADR 0048, ADR 0049): a button in the HUD's corner and, while open, the settings
/// panel on a scrim that stops the pointer. The panel offers the languages (each named in itself, the
/// current one pressed), the card styles, which premium cards play (ADR 0072), a new match, the way
/// back to the main menu (ADR 0076), quitting the game (ADR 0082), and closing it. Placed by `match.css`.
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
    public record Actions(Runnable toggle, Consumer<Language> language, Consumer<CardStyle> cards,
                          Consumer<PremiumPolicy> premium, Runnable newMatch, Optional<Runnable> leave,
                          Optional<Runnable> exit) {

        public Actions {
            Objects.requireNonNull(toggle, "toggle");
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(cards, "cards");
            Objects.requireNonNull(premium, "premium");
            Objects.requireNonNull(newMatch, "newMatch");
            Objects.requireNonNull(leave, "leave");
            Objects.requireNonNull(exit, "exit");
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
