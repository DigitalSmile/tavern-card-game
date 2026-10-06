package io.github.digitalsmile.gwent.app.match.menu;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.board.HudPanel;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.settings.Settings;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/// The match's menu (ADR 0048): a button in the HUD's corner and, while open, the settings panel on
/// a scrim that stops the pointer. The panel offers the languages (each named in itself, the current
/// one pressed), a new match, and closing it. Placed by `match.css`.
public final class MatchMenu {

    public static final String BUTTON = "menu-button";
    public static final String SCRIM = "menu-scrim";
    public static final String PANEL = "menu-panel";
    public static final String CLOSE = "menu-close";
    public static final String NEW_MATCH = "menu-new-match";

    private MatchMenu() {
    }

    /// What the menu's buttons do.
    ///
    /// @param toggle   opens or closes the panel
    /// @param language switches the language
    /// @param newMatch starts a new match
    public record Actions(Runnable toggle, Consumer<Language> language, Runnable newMatch) {

        public Actions {
            Objects.requireNonNull(toggle, "toggle");
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(newMatch, "newMatch");
        }
    }

    /// The id of the button that picks `language`.
    public static String languageId(Language language) {
        return "menu-language-" + language.code();
    }

    /// The menu's button, which the HUD puts in its corner.
    public static Widget button(Texts texts, Actions actions) {
        return new Button(texts.get(Msg.MENU), actions.toggle()).withAttributes(Attributes.NONE.id(BUTTON));
    }

    /// The settings panel on its scrim.
    public static Widget panel(Settings settings, Texts texts, Actions actions) {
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
        lines.add(new Row(List.of(
                new Button(texts.get(Msg.NEW_MATCH), actions.newMatch()).withAttributes(Attributes.NONE.id(NEW_MATCH)),
                new Button(texts.get(Msg.MENU_CLOSE), actions.toggle()).withAttributes(Attributes.NONE.id(CLOSE))),
                Attributes.NONE.classes("menu-buttons")));
        var panel = new Column(lines, Attributes.NONE.id(PANEL));
        return new HudPanel(List.of(panel), Attributes.NONE.id(SCRIM));
    }
}
