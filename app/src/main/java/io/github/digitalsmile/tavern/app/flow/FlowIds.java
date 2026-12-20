package io.github.digitalsmile.tavern.app.flow;

import io.github.digitalsmile.tavern.ai.agent.Tier;
import io.github.digitalsmile.tavern.app.deck.NewDeckView;
import io.github.digitalsmile.tavern.json.Words;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.rules.card.Faction;

/// The ids of the elements on [FlowScreen]'s pages, by which the tests find them, and the classes of a page
/// that is a list of words, of its items, and of a page with the two sides.
public final class FlowIds {

    public static final String ROOT = "home";
    public static final String PANEL = "home-panel";
    public static final String TITLE = "home-title";
    /// The class of a page that is a list of words (the main menu, New game), and of its items (ADR 0133).
    public static final String MENU = "home-menu";
    public static final String ITEM = "menu-item";
    public static final String NOTE = "home-note";
    public static final String NEW_PROFILE = "home-new-profile";
    public static final String NEW_GAME = "home-new-game";
    public static final String LOAD = "home-load";
    public static final String SETTINGS = "home-settings";
    public static final String EXIT = "home-exit";
    public static final String BACK = "flow-back";
    /// The cross of a page that can go back (ADR 0088).
    public static final String CLOSE = "home-close";
    public static final String RANDOM_GAME = "new-random-game";
    public static final String TOURNAMENT = "new-tournament";
    /// Why the Run refused a deck the hub's builder kept (ADR 0186).
    public static final String RUN_DECK_PROBLEM = "hub-deck-problem";
    public static final String MULTIPLAYER = "new-multiplayer";
    public static final String FREE_PLAY = "new-free-play";
    public static final String SAVES = "load-saves";
    public static final String RECORDS = "load-records";
    /// Resume and Delete of the saved game (ADR 0102).
    public static final String RESUME = "load-resume";
    public static final String DELETE_SAVE = "load-delete";
    public static final String BROKEN_SAVE = "load-broken";
    /// The Tournament's Run on the Saves tab, its Resume and Delete (ADR 0169).
    public static final String SAVED_RUN = "load-run";
    public static final String RESUME_RUN = "load-run-resume";
    public static final String DELETE_RUN = "load-run-delete";
    /// The Records tab's line when no Character keeps a Dossier.
    public static final String DOSSIERS = "load-dossiers";
    public static final String SETTINGS_GROUPS = "settings-groups";
    /// The main menu's Decks, and free play's way to them (ADR 0190).
    public static final String DECKS = "home-decks";
    public static final String FREE_DECKS = "free-decks";
    public static final String FREE_SEED = "free-seed";
    public static final String FREE_START = "free-start";
    /// The line that says who the seated Character is (ADR 0099).
    public static final String FREE_CHARACTER = "free-character";
    /// The button with the Character shown, which seats it.
    public static final String FREE_CHARACTER_SEAT = "free-character-seat";
    public static final String FREE_CHARACTER_PREVIOUS = "free-character-previous";
    public static final String FREE_CHARACTER_NEXT = "free-character-next";
    /// The class of a page with the two sides (ADR 0137): wider than the others.
    public static final String VERSUS_PANEL = "home-panel-versus";
    /// Free play's two sides (ADR 0137).
    public static final String FREE_YOURS = "free-side-yours";
    public static final String FREE_THEIRS = "free-side-theirs";
    /// The bar of the AI that plays the opponent (ADR 0189).
    public static final String FREE_AI = "free-ai";
    /// The avatar of the Character the stepper shows (ADR 0136).
    public static final String FREE_CHARACTER_AVATAR = "free-character-avatar";
    /// The builder's page under its floating description and its card details (ADR 0192).
    public static final String BUILDER_STAGE = "builder-stage";

    private FlowIds() {
    }

    /// The id of the tile that starts a new deck led by `cardId` ([NewDeckView]).
    public static String leaderId(int cardId) {
        return NewDeckView.leaderId(cardId);
    }

    /// The id of free play's slide of choice `index` on `side` (`yours` or `theirs`): only the deck shown is
    /// built (ADR 0189).
    public static String choiceId(String side, int index) {
        return "free-" + side + "-" + index;
    }

    /// The id of free play's carousel of decks for `side` (ADR 0189).
    public static String decksId(String side) {
        return "free-" + side + "-decks";
    }

    /// The id of free play's crest that shows `faction`'s decks for `side`.
    public static String factionId(String side, Faction faction) {
        return "free-" + side + "-faction-" + Words.of(faction);
    }

    /// The id of the Records tab's line of `mode`'s ladder (ADR 0100).
    public static String ladderId(Mode mode) {
        return "records-" + mode.word();
    }

    /// The id of the Records tab's line of the Character `id`'s Dossier; its button adds `-forget`.
    public static String dossierId(String id) {
        return "records-dossier-" + id;
    }

    /// The id of free play's segment that picks `tier` on the AI's bar ([#FREE_AI]).
    public static String tierId(Tier tier) {
        return "free-ai-" + Words.of(tier);
    }
}
