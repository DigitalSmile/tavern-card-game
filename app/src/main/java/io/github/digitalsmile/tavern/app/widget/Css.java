package io.github.digitalsmile.tavern.app.widget;

import dev.goldberry.widgets.controls.button.Button;

/// The CSS classes the Java code names in more than one place, by the stylesheet that styles them.
/// A class named once stays a literal, or a constant of the view that names it.
public final class Css {

    // The UI kit's buttons (kit.css, ADR 0127).

    /// The button of the page's main step, or the chosen one of a set.
    public static final String PRIMARY = "primary";
    /// A secondary button, or one not chosen in a set (Goldberry's [Button#OUTLINED]).
    public static final String OUTLINED = Button.OUTLINED;

    // The menu pages (flow.css).

    /// A page's title.
    public static final String HOME_TITLE = "home-title";
    /// The caption of a group of lines, or a line that is the player's own.
    public static final String HOME_LABEL = "home-label";
    /// A line of a page's text.
    public static final String HOME_NOTE = "home-note";
    /// A line that says what is in the way.
    public static final String HOME_WARNING = "home-warning";
    /// An entry's head line: a save, a ladder, a finished Run, the next opponent.
    public static final String HOME_DECK_NAME = "home-deck-name";
    /// A row of controls or of a line and its button.
    public static final String HOME_ROW = "home-row";
    /// A caption over its control.
    public static final String HOME_FIELD = "home-field";
    /// A wrapping row of deck or Character buttons.
    public static final String HOME_LEADERS = "home-leaders";
    /// An avatar beside its Character's lines, the avatar and the lines.
    public static final String HOME_AVATAR_ROW = "home-avatar-row";
    public static final String HOME_AVATAR = "home-avatar";
    public static final String HOME_CHARACTER = "home-character";
    /// A control that takes the rest of its row.
    public static final String HOME_GROW = "home-grow";
    /// A page's start button; no rule of the sheets styles it.
    public static final String HOME_WIDE = "home-wide";
    /// A menu's last item, set apart: Exit on the main menu, Back on New game.
    public static final String HOME_EXIT = "home-exit";
    /// A short scrolled list: the finished Runs, the Series to watch.
    public static final String HOME_RUNS = "home-runs";
    /// The deck builder's notes and warnings.
    public static final String BUILDER_NOTE = "builder-note";
    public static final String BUILDER_WARNING = "builder-warning";
    /// Two controls of a custom Cup side by side.
    public static final String CUSTOM_PAIR = "custom-pair";

    // The controls (controls.css).

    /// A ◀ or ▶ stepper button.
    public static final String ARROW = "arrow";
    /// A page's title with the bar beside it.
    public static final String HOME_TITLE_ROW = "home-title-row";
    /// A framed line of rules or a rating.
    public static final String HOME_PLAQUE = "home-plaque";
    /// A switch on a menu page.
    public static final String HOME_SWITCH = "home-switch";
    /// The choice bars' sizes: small buttons, numbers, the Stakes' bands and Classic or Modern.
    public static final String CHOICE_SMALL = "choice-small";
    public static final String CHOICE_NUMBERS = "choice-numbers";
    public static final String CHOICE_BANDS = "choice-bands";
    public static final String CHOICE_MODE = "choice-mode";

    // The match screen (match.css).

    /// The HUD's plates, their titles and text.
    public static final String MATCH_PLATE = "match-plate";
    public static final String MATCH_TITLE = "match-title";
    public static final String MATCH_TEXT = "match-text";
    /// The match menu's title, captions, notes, button rows and choice rows.
    public static final String MENU_TITLE = "menu-title";
    public static final String MENU_LABEL = "menu-label";
    public static final String MENU_NOTE = "menu-note";
    public static final String MENU_BUTTONS = "menu-buttons";
    public static final String MENU_CHOICES = "menu-choices";
    /// The picker's and the browser's title, prompt and buttons, and a picker's card.
    public static final String PICK_TITLE = "pick-title";
    public static final String PICK_PROMPT = "pick-prompt";
    public static final String PICK_BUTTONS = "pick-buttons";
    public static final String PICK_CARD = "pick-card";
    /// The inspect view's headings and lines.
    public static final String INSPECT_HEADING = "inspect-heading";
    public static final String INSPECT_LINE = "inspect-line";

    // The lab (lab.css).

    /// A row of the lab's controls.
    public static final String LAB_ROW = "lab-row";

    private Css() {
    }
}
