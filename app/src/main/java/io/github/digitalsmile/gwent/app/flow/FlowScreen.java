package io.github.digitalsmile.gwent.app.flow;

import dev.goldberry.image.Image;
import dev.goldberry.media.MediaPlayer;
import dev.goldberry.gpu.view.Canvas3dRenderer;
import dev.goldberry.widget.BuildContext;
import dev.goldberry.widget.State;
import dev.goldberry.render.event.EventLoop;
import dev.goldberry.render.model.LogicalRect;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.Stack;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.form.textinput.TextFilter;
import dev.goldberry.widgets.form.textinput.TextInput;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.app.art.MenuArt;
import io.github.digitalsmile.gwent.app.backdrop.Backdrops;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.character.AvatarSet;
import io.github.digitalsmile.gwent.app.character.AvatarView;
import io.github.digitalsmile.gwent.app.control.ChoiceBar;
import io.github.digitalsmile.gwent.app.control.CrestPicker;
import io.github.digitalsmile.gwent.app.control.FactionCrests;
import io.github.digitalsmile.gwent.app.deck.CardGrid;
import io.github.digitalsmile.gwent.app.deck.CardTip;
import io.github.digitalsmile.gwent.app.deck.DeckCarousel;
import io.github.digitalsmile.gwent.app.deck.DeckBuilderView;
import io.github.digitalsmile.gwent.app.deck.DeckEditor;
import io.github.digitalsmile.gwent.app.deck.DeckLibraryView;
import io.github.digitalsmile.gwent.app.deck.NewDeckView;
import io.github.digitalsmile.gwent.app.deck.DeckTexts;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Lexicon;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.keys.Control;
import io.github.digitalsmile.gwent.app.keys.KeyBindings;
import io.github.digitalsmile.gwent.app.match.Opponent;
import io.github.digitalsmile.gwent.app.match.inspect.Inspector;
import io.github.digitalsmile.gwent.app.match.inspect.CardDetails;
import io.github.digitalsmile.gwent.app.match.screen.InspectView;
import io.github.digitalsmile.gwent.app.match.screen.LabelInks;
import io.github.digitalsmile.gwent.app.panel.CloseCross;
import io.github.digitalsmile.gwent.app.premium.PremiumCards;
import io.github.digitalsmile.gwent.app.premium.PremiumPolicy;
import io.github.digitalsmile.gwent.app.panel.Versus;
import io.github.digitalsmile.gwent.app.random.RandomGameSetup;
import io.github.digitalsmile.gwent.app.random.RandomGameStart;
import io.github.digitalsmile.gwent.app.random.RandomGameView;
import io.github.digitalsmile.gwent.app.settings.DisplayMode;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.settings.SettingsStore;
import io.github.digitalsmile.gwent.app.settings.SettingsView;
import io.github.digitalsmile.gwent.app.tournament.TournamentMatch;
import io.github.digitalsmile.gwent.app.tournament.CupResultView;
import io.github.digitalsmile.gwent.app.tournament.FinishedRunsView;
import io.github.digitalsmile.gwent.app.tournament.ModernSource;
import io.github.digitalsmile.gwent.app.tournament.RunHubView;
import io.github.digitalsmile.gwent.app.tournament.RunPlay;
import io.github.digitalsmile.gwent.app.tournament.SeriesStakes;
import io.github.digitalsmile.gwent.app.tournament.SeriesView;
import io.github.digitalsmile.gwent.app.tournament.TournamentSetup;
import io.github.digitalsmile.gwent.app.tournament.TournamentSetupView;
import io.github.digitalsmile.gwent.app.tournament.TournamentTexts;
import io.github.digitalsmile.gwent.app.tournament.WatchSeriesView;
import io.github.digitalsmile.gwent.app.tournament.WatchedMatch;
import io.github.digitalsmile.gwent.app.widget.Spot;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.profile.store.ProfileStoreException;
import io.github.digitalsmile.gwent.profile.save.SavedGame;
import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.tournament.bracket.Fixture;
import io.github.digitalsmile.gwent.tournament.run.FinishedCup;
import io.github.digitalsmile.gwent.tournament.run.MatchPlan;
import io.github.digitalsmile.gwent.tournament.run.Run;
import io.github.digitalsmile.gwent.tournament.run.RunSession;
import io.github.digitalsmile.gwent.tournament.stake.Band;
import io.github.digitalsmile.gwent.tournament.stake.StakeChoices;

import java.time.Instant;
import java.time.ZoneId;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/// The game outside a match (ADR 0096; the main menu of ADR 0076 before it), along game-flow's screen
/// map ([Flow]): the main menu with New game, Decks, Load, Settings and Quit; New game's kinds of game;
/// free play's setup; the deck library ([DeckLibraryView], ADR 0190) and the deck builder
/// ([DeckBuilderView], ADR 0077) on a deck or on a new one, whose faction and leader are chosen first
/// ([NewDeckView]); Load, with the Record's ladders and Dossiers (ADR 0100) and no saves yet; and Settings. A
/// match replaces the menus, and its own menu leads back here. Every page stands over the menus'
/// animated backdrop when there is one (ADR 0130), in a column at the window's left, without a
/// panel; the main menu and New game are lists of words rather than buttons (ADR 0133).
///
/// An unreadable profile gets its own page: it is set aside, never overwritten, before a new one
/// begins.
///
/// @param controller makes the flow's model, once
/// @param settings   the language, shared with the match's menu
/// @param cardNames  the cards' names in a language, for the validation line
/// @param match      the match screen for a start
/// @param faces      the cards' portraits for the deck builder's grid (ADR 0077)
/// @param inks       the colours of the portraits' numbers
/// @param exit       quits the game (ADR 0082)
/// @param display    puts the window in a display mode the Settings page chose (ADR 0097)
/// @param backdrop   the menus' animated backdrop under every page (ADR 0130), when the art set has one
/// @param avatars    the Characters' avatars on free play and the Random game (ADR 0136)
/// @param art        the factions' crests and the leaders' art on the pages before a game (ADR 0189)
/// @param premium    the premium cards' videos: the deck builder plays the card under the pointer (ADR 0191)
public record FlowScreen(Supplier<FlowController> controller, SettingsStore settings,
                         Function<Language, CardNames> cardNames, Function<MatchStart, Widget> match, CardFaces faces,
                         LabelInks inks, Runnable exit, Consumer<DisplayMode> display,
                         Optional<Canvas3dRenderer> backdrop, AvatarSet avatars, MenuArt art, PremiumCards premium)
        implements Widget.Stateful {

    public static final String ROOT = "home";
    public static final String PANEL = "home-panel";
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
    /// How the Saves tab says when a game was kept.
    static final DateTimeFormatter SAVED = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT);
    /// The Records tab's line when no Character keeps a Dossier.
    public static final String DOSSIERS = "load-dossiers";
    public static final String SETTINGS_GROUPS = "settings-groups";
    /// The deck library's tile that starts a new deck (ADR 0190).
    public static final String FREE_NEW_DECK = DeckLibraryView.NEW;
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
    /// Portraits kept for the builder's grid: a few of the largest pages' worth (ADR 0191).
    static final int PORTRAITS = 3 * CardGrid.MAX_COLUMNS * CardGrid.MAX_ROWS;
    /// The custom properties `flow.css` sets by the window's size: the builder's columns and rows (ADR 0191).
    static final String COLUMNS = "--builder-columns";
    static final String ROWS = "--builder-rows";

    public FlowScreen {
        Objects.requireNonNull(controller, "controller");
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(cardNames, "cardNames");
        Objects.requireNonNull(match, "match");
        Objects.requireNonNull(faces, "faces");
        Objects.requireNonNull(inks, "inks");
        Objects.requireNonNull(exit, "exit");
        Objects.requireNonNull(display, "display");
        Objects.requireNonNull(backdrop, "backdrop");
        Objects.requireNonNull(avatars, "avatars");
        Objects.requireNonNull(art, "art");
        Objects.requireNonNull(premium, "premium");
    }

    /// The builder's page under its floating description and its card details (ADR 0192).
    public static final String BUILDER_STAGE = "builder-stage";

    /// The flow without the premium cards' videos.
    public FlowScreen(Supplier<FlowController> controller, SettingsStore settings,
                      Function<Language, CardNames> cardNames, Function<MatchStart, Widget> match, CardFaces faces,
                      LabelInks inks, Runnable exit, Consumer<DisplayMode> display,
                      Optional<Canvas3dRenderer> backdrop, AvatarSet avatars, MenuArt art) {
        this(controller, settings, cardNames, match, faces, inks, exit, display, backdrop, avatars, art,
                PremiumCards.NONE);
    }

    /// The flow without the crests and the art.
    public FlowScreen(Supplier<FlowController> controller, SettingsStore settings,
                      Function<Language, CardNames> cardNames, Function<MatchStart, Widget> match, CardFaces faces,
                      LabelInks inks, Runnable exit, Consumer<DisplayMode> display,
                      Optional<Canvas3dRenderer> backdrop, AvatarSet avatars) {
        this(controller, settings, cardNames, match, faces, inks, exit, display, backdrop, avatars, MenuArt.NONE);
    }

    /// The flow without the Characters' avatars.
    public FlowScreen(Supplier<FlowController> controller, SettingsStore settings,
                      Function<Language, CardNames> cardNames, Function<MatchStart, Widget> match, CardFaces faces,
                      LabelInks inks, Runnable exit, Consumer<DisplayMode> display,
                      Optional<Canvas3dRenderer> backdrop) {
        this(controller, settings, cardNames, match, faces, inks, exit, display, backdrop, AvatarSet.EMPTY);
    }

    /// The flow on its own dark colour.
    public FlowScreen(Supplier<FlowController> controller, SettingsStore settings,
                      Function<Language, CardNames> cardNames, Function<MatchStart, Widget> match, CardFaces faces,
                      LabelInks inks, Runnable exit, Consumer<DisplayMode> display) {
        this(controller, settings, cardNames, match, faces, inks, exit, display, Optional.empty());
    }

    /// A match to show, and how to come back from it.
    ///
    /// @param decks    the decks it is played with
    /// @param leave    goes back to the menus
    /// @param opponent the AI or the Character free play chose (ADR 0078, ADR 0099); the game's own
    ///                 otherwise
    /// @param seed     the first match's seed free play chose; a new one otherwise
    /// @param random     the Classic Random game it begins, which books its matches (ADR 0101)
    /// @param tournament the Tournament Match it is, which its Run books (ADR 0169)
    /// @param watch      the Characters' Match it plays back, which books nothing (ADR 0179)
    public record MatchStart(MatchDecks decks, Runnable leave, Optional<Opponent> opponent, OptionalLong seed,
                             Optional<RandomGameStart> random, Optional<TournamentMatch> tournament,
                             Optional<WatchedMatch> watch) {
        public MatchStart {
            Objects.requireNonNull(watch, "watch");
            Objects.requireNonNull(decks, "decks");
            Objects.requireNonNull(leave, "leave");
            Objects.requireNonNull(opponent, "opponent");
            Objects.requireNonNull(seed, "seed");
            Objects.requireNonNull(random, "random");
            Objects.requireNonNull(tournament, "tournament");
        }

        /// A match of the player's.
        public MatchStart(MatchDecks decks, Runnable leave, Optional<Opponent> opponent, OptionalLong seed,
                          Optional<RandomGameStart> random, Optional<TournamentMatch> tournament) {
            this(decks, leave, opponent, seed, random, tournament, Optional.empty());
        }

        /// A match that is no Tournament's.
        public MatchStart(MatchDecks decks, Runnable leave, Optional<Opponent> opponent, OptionalLong seed,
                          Optional<RandomGameStart> random) {
            this(decks, leave, opponent, seed, random, Optional.empty());
        }

        /// A Characters' Match played back (ADR 0179): `watched`'s decks, from its first Seat.
        public static MatchStart watching(WatchedMatch watched, String code, Function<PredefinedDeck, Deck> decks,
                                          Runnable leave) {
            var matchDecks = new MatchDecks(decks.apply(watched.firstDeck()), watched.firstDeck().name(code),
                    decks.apply(watched.secondDeck()), watched.secondDeck().name(code));
            return new MatchStart(matchDecks, leave, Optional.empty(), OptionalLong.empty(), Optional.empty(),
                    Optional.empty(), Optional.of(watched));
        }

        /// A match that books nothing: free play's.
        public MatchStart(MatchDecks decks, Runnable leave, Optional<Opponent> opponent, OptionalLong seed) {
            this(decks, leave, opponent, seed, Optional.empty());
        }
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
        return "free-" + side + "-faction-" + faction.name().toLowerCase(Locale.ROOT).replace('_', '-');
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
        return "free-ai-" + tier.name().toLowerCase(Locale.ROOT);
    }


    /// The id of `action`'s control on the deck library's tile of the free-play deck at `index`
    /// ([DeckLibraryView#tileId]).
    public static String freeDeckId(int index, String action) {
        return DeckLibraryView.tileId(index, action);
    }

    @Override
    public State<?> createState() {
        return new FlowState();
    }

    /// A Modern deck the builder holds (ADR 0184, ADR 0186): a place of the Tournament's setup, or a deck of the
    /// player's Lineup the hub edits.
    sealed interface RunDeck {

        record Place(int place) implements RunDeck {
        }

        record Hub(String id) implements RunDeck {
        }
    }

    static final class FlowState extends State<FlowScreen> {

        private FlowController flow;
        private Flow page;
        private Settings settings;
        /// The match on, made once per start so that its state lasts.
        private Optional<Widget> playing = Optional.empty();
        /// Said once on the next page: where an unreadable profile went, or why it could not.
        private Optional<String> note = Optional.empty();
        /// The deck in the builder, and whether its last save was refused for the name.
        private Optional<DeckEditor> editor = Optional.empty();
        /// The builder's grid card under the pointer, its premium video's player and frame, whether it plays, and
        /// the preview shown once it does (ADR 0191).
        private OptionalInt previewed = OptionalInt.empty();
        private Optional<MediaPlayer> previewPlayer = Optional.empty();
        private Optional<Image> previewOverlay = Optional.empty();
        private boolean previewPlaying;
        private Optional<DeckBuilderView.Preview> moving = Optional.empty();
        /// The grid card whose description floats beside it, where each grid card and the builder were painted,
        /// and the card shown whole with its video (ADR 0192).
        private Optional<CardDef> tipped = Optional.empty();
        private final Map<Integer, LogicalRect> spots = new HashMap<>();
        private LogicalRect stage;
        private Optional<CardDef> inspected = Optional.empty();
        private Optional<MediaPlayer> inspectPlayer = Optional.empty();
        private Optional<Image> inspectOverlay = Optional.empty();
        private boolean inspectPlaying;
        private Optional<InspectView.Moving> inspectMoving = Optional.empty();
        private boolean nameProblem;
        /// The Modern deck the builder holds, if it holds one: a place of the Tournament's setup (ADR 0184) or a
        /// deck of the Lineup the hub edits (ADR 0186).
        private Optional<RunDeck> runDeck = Optional.empty();
        /// Why the Run refused the deck the hub's builder kept last, until the next one it keeps.
        private Optional<String> runDeckProblem = Optional.empty();
        /// The Series page's Stake as the player chooses it (ADR 0186): the band and the option.
        private Optional<Band> stakeBand = Optional.empty();
        private int stakeOption;
        /// How Stakes are chosen, made on first use.
        private Optional<StakeChoices> stakeChoices = Optional.empty();
        /// The grid's portraits, the least recently shown dropped first, and those asked for.
        private final Map<Integer, Image> portraits = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Integer, Image> eldest) {
                return size() > PORTRAITS;
            }
        };
        private final Set<Integer> asked = new HashSet<>();
        /// Free play's choices: the decks by their place in [FlowController#freePlayChoices], the
        /// opponent, and the seed as typed.
        private int yours;
        private int theirs = -1;
        private Opponent opponent = Opponent.of(Tier.LOOKAHEAD);
        /// The Character the stepper shows, by its place in the roster.
        private int browsed;
        /// The deck library's faction, if it shows one; a new deck's faction (ADR 0190).
        private Optional<Faction> deckFilter = Optional.empty();
        private Optional<Faction> newDeckFaction = Optional.empty();
        /// The Random game's page, once visited (ADR 0101).
        private Optional<RandomGameSetup> random = Optional.empty();
        /// The page a match was started from, where leaving it goes back to.
        private Flow from = new Flow.FreePlay();
        private String seed = "";
        /// This screen's answer to the keys while it is mounted (ADR 0087).
        private Optional<KeyBindings.Binding> keys = Optional.empty();
        /// The Tournament (ADR 0169): the next Cup's setup, the Run open with its background threads, the
        /// hub's look again while the other Series play, the Series a page shows, and the Cup just finished.
        private Optional<TournamentSetup> setup = Optional.empty();
        private Optional<RunPlay> runPlay = Optional.empty();
        private Optional<EventLoop.Timer> poll = Optional.empty();
        private Optional<Fixture> shownSeries = Optional.empty();
        private Optional<FinishedCup> shownCup = Optional.empty();
        private Optional<Fixture> watchedSeries = Optional.empty();

        @Override
        protected void initState() {
            flow = widget().controller().get();
            settings = widget().settings().load();
            page = flow.open();
            keys = context().host().map(host -> KeyBindings.of(host).push(this::key));
        }

        @Override
        protected void dispose() {
            keys.ifPresent(KeyBindings.Binding::close);
            poll.ifPresent(EventLoop.Timer::cancel);
            runPlay.ifPresent(RunPlay::close);
            endPreview();
            closeInspection();
        }

        /// What a key does in the menus (ADR 0087): Esc goes back. A match on answers its keys first.
        boolean key(Control control) {
            if (control == Control.BACK && inspected.isPresent()) {
                setState(this::closeInspection);
                return true;
            }
            return control == Control.BACK && back();
        }

        /// One step up the screen map, as the page's Back button does; returns whether there was
        /// somewhere to go ([Flow#up]).
        boolean back() {
            var to = Flow.up(page);
            to.ifPresent(next -> setState(() -> page = next));
            return to.isPresent();
        }

        @Override
        public Widget build(BuildContext context) {
            if (page instanceof Flow.Playing && playing.isPresent()) {
                return playing.get();
            }
            var backdrop = widget().backdrop();
            if (page instanceof Flow.Building && editor.isPresent()) {
                return Backdrops.under(backdrop, new Column(List.of(builder(editor.get())),
                        Attributes.NONE.id(ROOT).classes(Backdrops.classes(backdrop, "home-building"))));
            }
            var lines = switch (page) {
                case Flow.Unreadable(var reason) -> unreadable(reason);
                case Flow.Main _, Flow.Playing _, Flow.Building _ -> main();
                case Flow.NewGame _ -> newGame();
                case Flow.FreePlay _ -> freePlay();
                case Flow.RandomGame _ -> randomGame();
                case Flow.Tournament _ -> tournament();
                case Flow.RunHub _ -> hub();
                case Flow.RunSeries _ -> seriesPage();
                case Flow.RunWatch _ -> watchPage();
                case Flow.CupResult _ -> cupResult();
                case Flow.NewDeck _ -> newDeck();
                case Flow.Decks _ -> decks();
                case Flow.Load _ -> load();
                case Flow.Settings _ -> settingsPage();
            };
            if (Flow.up(page).isPresent()) {
                lines.add(CloseCross.of(CLOSE, this::back));
            }
            // Settings shows its three groups side by side (ADR 0097), free play and the Random game
            // their two sides (ADR 0137); the main menu and New game are lists of words, without
            // buttons (ADR 0133).
            var panel = new Column(lines, switch (page) {
                case Flow.Settings _, Flow.Tournament _, Flow.RunHub _, Flow.RunSeries _, Flow.RunWatch _,
                     Flow.CupResult _ ->
                        Attributes.NONE.id(PANEL).classes("home-panel-wide");
                case Flow.Decks _, Flow.NewDeck _ -> Attributes.NONE.id(PANEL).classes(VERSUS_PANEL, "home-panel-decks");
                case Flow.FreePlay _, Flow.RandomGame _ -> Attributes.NONE.id(PANEL).classes(VERSUS_PANEL);
                case Flow.Main _, Flow.NewGame _, Flow.Playing _, Flow.Building _ ->
                        Attributes.NONE.id(PANEL).classes(MENU);
                default -> Attributes.NONE.id(PANEL);
            });
            return Backdrops.under(backdrop, new Column(List.of(panel),
                    Attributes.NONE.id(ROOT).classes(Backdrops.classes(backdrop))));
        }

        Flow page() {
            return page;
        }

        FlowController flow() {
            return flow;
        }

        Optional<DeckEditor> editor() {
            return editor;
        }

        private Texts texts() {
            return Texts.of(settings.language());
        }

        String name(int cardId) {
            return widget().cardNames().apply(settings.language()).name().apply(cardId);
        }

        private String faction(Faction faction) {
            return texts().get(Texts.faction(faction));
        }

        private void go(Flow next) {
            setState(() -> page = next);
        }

        private List<Widget> unreadable(String reason) {
            var lines = new ArrayList<Widget>();
            lines.add(title(Msg.HOME_TITLE));
            lines.add(new Text(texts().get(Msg.PROFILE_UNREADABLE, reason), Attributes.NONE.id(NOTE).classes("home-note")));
            lines.add(new Button(texts().get(Msg.PROFILE_NEW), () -> setState(this::newProfile))
                    .withAttributes(Attributes.NONE.id(NEW_PROFILE)));
            return lines;
        }

        private void newProfile() {
            try {
                var aside = flow.setAside();
                note = aside.isEmpty() ? Optional.empty() : Optional.of(texts().get(Msg.PROFILE_SET_ASIDE, aside));
                page = new Flow.Main();
            } catch (ProfileStoreException e) {
                note = Optional.of(texts().get(Msg.PROFILE_NOT_SAVED, e.getMessage()));
            }
        }

        private List<Widget> main() {
            var lines = new ArrayList<Widget>();
            lines.add(new Text(texts().get(Msg.HOME_TITLE), Attributes.NONE.classes("home-title", "home-brand")));
            lines.add(new Column(List.of(
                    item(Msg.HOME_NEW_GAME, NEW_GAME, () -> go(new Flow.NewGame())),
                    item(Msg.HOME_DECKS, DECKS, () -> go(new Flow.Decks())),
                    item(Msg.HOME_LOAD, LOAD, () -> go(new Flow.Load())),
                    item(Msg.MENU_SETTINGS, SETTINGS, () -> go(new Flow.Settings()))),
                    Attributes.NONE.classes("home-choices")));
            lines.add(new Button(texts().get(Msg.MENU_EXIT), widget().exit())
                    .withAttributes(Attributes.NONE.id(EXIT).classes(ITEM, "home-exit")));
            noteLine().ifPresent(lines::add);
            problem().ifPresent(lines::add);
            return lines;
        }

        /// The kinds of game: the ones still to come say so and cannot be pressed.
        private List<Widget> newGame() {
            var lines = new ArrayList<Widget>();
            lines.add(title(Msg.HOME_NEW_GAME));
            lines.add(kind(Msg.NEW_GAME_RANDOM, Msg.NEW_GAME_RANDOM_TEXT, RANDOM_GAME,
                    Optional.of(() -> go(new Flow.RandomGame()))));
            lines.add(kind(Msg.NEW_GAME_TOURNAMENT, Msg.NEW_GAME_TOURNAMENT_TEXT, TOURNAMENT,
                    Optional.of(() -> go(new Flow.Tournament()))));
            lines.add(kind(Msg.NEW_GAME_MULTIPLAYER, Msg.NEW_GAME_MULTIPLAYER_TEXT, MULTIPLAYER, Optional.empty()));
            lines.add(kind(Msg.HOME_FREE_PLAY, Msg.NEW_GAME_FREE_PLAY_TEXT, FREE_PLAY,
                    Optional.of(() -> go(new Flow.FreePlay()))));
            lines.add(new Button(texts().get(Msg.DECKS_BACK), this::back)
                    .withAttributes(Attributes.NONE.id(BACK).classes(ITEM, "home-exit")));
            return lines;
        }

        /// A kind of game: its name as a menu item, what it is under it; a kind still to come says so
        /// and cannot be chosen.
        private Widget kind(Msg name, Msg text, String id, Optional<Runnable> start) {
            var label = start.isPresent() ? texts().get(name) : texts().get(Msg.NEW_GAME_LOCKED, texts().get(name));
            return new Column(List.of(
                    new Button(label, start.orElse(() -> {
                    })).disabled(start.isEmpty()).withAttributes(Attributes.NONE.id(id).classes(ITEM)),
                    new Text(texts().get(text), Attributes.NONE.classes("home-kind-text"))),
                    Attributes.NONE.classes("home-kind"));
        }

        /// Saved games, none kept yet, and the Record.
        private List<Widget> load() {
            var lines = new ArrayList<Widget>();
            lines.add(title(Msg.HOME_LOAD));
            lines.add(new Text(texts().get(Msg.LOAD_SAVES), Attributes.NONE.classes("home-label")));
            lines.addAll(saves());
            lines.add(new Text(texts().get(Msg.LOAD_RECORDS), Attributes.NONE.classes("home-label")));
            lines.addAll(records());
            lines.add(backButton());
            return lines;
        }

        /// The saved games: the Tournament's Run (ADR 0169) and the unfinished Random game (ADR 0102), each
        /// with Resume and Delete; a note when there is none.
        private List<Widget> saves() {
            var lines = new ArrayList<Widget>();
            var run = runPlay.isPresent() ? Optional.<Run>empty() : flow.run();
            run.ifPresent(found -> lines.addAll(savedRun(found)));
            var save = flow.save();
            if (save.isEmpty()) {
                if (run.isEmpty()) {
                    lines.add(new Text(texts().get(Msg.LOAD_NO_SAVES), Attributes.NONE.id(SAVES).classes("home-note")));
                }
                flow.broken().ifPresent(reason -> lines.add(new Text(texts().get(Msg.LOAD_SAVE_BROKEN, reason),
                        Attributes.NONE.id(BROKEN_SAVE).classes("home-warning"))));
                return lines;
            }
            lines.addAll(savedRandomGame(save.get()));
            return lines;
        }

        /// The Run under way: where it stands, Resume (inside its Match, at the hub, or at the next Cup's
        /// setup) and Delete (given up, nothing booked).
        private List<Widget> savedRun(Run run) {
            boolean modern = run.mode() == Mode.MODERN;
            var line = run.current().map(current -> texts().get(modern ? Msg.LOAD_RUN_MODERN : Msg.LOAD_RUN,
                            TournamentTexts.name(current.cup().rules(), texts()), run.finished().size() + 1, run.score()))
                    .orElse(texts().get(modern ? Msg.LOAD_RUN_BETWEEN_MODERN : Msg.LOAD_RUN_BETWEEN,
                            run.finished().size(), run.score()));
            return List.of(
                    new Text(line, Attributes.NONE.id(SAVED_RUN).classes("home-deck-name")),
                    new Row(List.of(
                            new Button(texts().get(Msg.LOAD_RESUME), () -> setState(() -> resumeRun(run)))
                                    .withAttributes(Attributes.NONE.id(RESUME_RUN).classes("primary")),
                            new Button(texts().get(Msg.LOAD_DELETE), () -> setState(flow::giveUpRun))
                                    .withAttributes(Attributes.NONE.id(DELETE_RUN).classes("outlined"))),
                            Attributes.NONE.classes("home-row")));
        }

        /// The unfinished Random game with Resume and Delete (ADR 0102).
        private List<Widget> savedRandomGame(SavedGame game) {
            var code = settings.language().code();
            var opponent = Roster.standard().find(game.opponent()).map(found -> found.name().in(code))
                    .orElse(game.opponent());
            var deck = DeckPool.standard().find(game.deck()).map(found -> found.name(code)).orElse(game.deck());
            var when = SAVED.withLocale(settings.language().locale()).format(game.saved().atZone(ZoneId.systemDefault()));
            return List.of(
                    new Text(texts().get(game.mode() == Mode.MODERN ? Msg.LOAD_SAVE_MODERN : Msg.LOAD_SAVE, opponent, deck,
                            when), Attributes.NONE.id(SAVES)
                            .classes("home-deck-name")),
                    new Row(List.of(
                            new Button(texts().get(Msg.LOAD_RESUME), () -> setState(() -> flow.resume()
                                    .ifPresent(start -> startRandom(start, new Flow.Load()))))
                                    .withAttributes(Attributes.NONE.id(RESUME).classes("primary")),
                            new Button(texts().get(Msg.LOAD_DELETE), () -> setState(flow::deleteSave))
                                    .withAttributes(Attributes.NONE.id(DELETE_SAVE).classes("outlined"))),
                            Attributes.NONE.classes("home-row")));
        }

        /// The Record (ADR 0100): each Mode's ladder with its Rating, Classic per faction, the finished Runs
        /// (ADR 0173), and every Character's Dossier with a button that forgets it.
        private List<Widget> records() {
            var record = flow.record();
            var ladders = record.ladders();
            var lines = new ArrayList<Widget>();
            if (ladders.modes().isEmpty() && record.dossiers().isEmpty() && record.runs().isEmpty()) {
                lines.add(new Text(texts().get(Msg.LOAD_NO_RECORDS), Attributes.NONE.id(RECORDS).classes("home-note")));
                return lines;
            }
            for (var mode : Mode.values()) {
                var standing = ladders.of(mode);
                if (standing.matches() == 0) {
                    continue;
                }
                var rating = ladders.rating(mode);
                lines.add(new Text(texts().get(mode == Mode.CLASSIC ? Msg.RECORDS_CLASSIC : Msg.RECORDS_MODERN,
                        standing.score(), standing.matches(), standing.wins(), rating.elo(), rating.band().number()),
                        Attributes.NONE.id(ladderId(mode)).classes("home-deck-name")));
                if (mode == Mode.CLASSIC) {
                    ladders.classic().keySet().stream().sorted().forEach(faction -> {
                        var mine = ladders.classic(faction);
                        lines.add(new Text(texts().get(Msg.RECORDS_FACTION, faction(faction), mine.score(),
                                mine.matches(), mine.wins()), Attributes.NONE.id(ladderId(mode) + "-" + faction.name()
                                .toLowerCase(Locale.ROOT).replace('_', '-')).classes("home-label")));
                    });
                }
            }
            lines.addAll(FinishedRunsView.of(record.runs(), texts(), ZoneId.systemDefault()));
            lines.add(new Text(texts().get(Msg.RECORDS_DOSSIERS), Attributes.NONE.classes("home-label")));
            var dossiers = new ArrayList<Widget>();
            var code = settings.language().code();
            for (var character : flow.characters()) {
                if (!record.dossiers().containsKey(character.id())) {
                    continue;
                }
                var dossier = record.dossier(character.id());
                var remembered = String.join(", ", character.memory().stream()
                        .map(key -> texts().get(Texts.memory(key))).toList());
                dossiers.add(new Row(List.of(
                        new Text(texts().get(Msg.RECORDS_DOSSIER, character.name().in(code), dossier.matches(),
                                remembered), Attributes.NONE.id(dossierId(character.id())).classes("home-note")),
                        new Button(texts().get(Msg.RECORDS_FORGET), () -> setState(() -> flow.resetDossier(character.id())))
                                .withAttributes(Attributes.NONE.id(dossierId(character.id()) + "-forget")
                                        .classes("outlined"))),
                        Attributes.NONE.classes("home-row")));
            }
            if (dossiers.isEmpty()) {
                dossiers.add(new Text(texts().get(Msg.RECORDS_NO_DOSSIERS), Attributes.NONE.id(DOSSIERS)
                        .classes("home-note")));
            }
            lines.add(new Scroll(dossiers, ScrollAxis.VERTICAL, Attributes.NONE.classes("home-free-decks")));
            problem().ifPresent(lines::add);
            return lines;
        }

        /// Game-flow's three groups ([SettingsView]); a change is kept at once, and a display mode
        /// is applied at once.
        private List<Widget> settingsPage() {
            var lines = new ArrayList<Widget>();
            lines.add(title(Msg.MENU_SETTINGS));
            lines.add(new Column(List.of(SettingsView.of(settings, texts(), this::change)),
                    Attributes.NONE.id(SETTINGS_GROUPS)));
            lines.add(backButton());
            return lines;
        }

        private void change(Settings next) {
            setState(() -> {
                boolean display = next.display() != settings.display();
                settings = next;
                widget().settings().save(next);
                if (display) {
                    widget().display().accept(next.display());
                }
            });
        }

        /// Back from the match to the page it started from: its menu may have changed the language, and
        /// a Random game booked into the Record, so the page rolls anew (ADR 0101).
        private void leave() {
            if (!isMounted()) {
                return;
            }
            setState(() -> {
                playing = Optional.empty();
                page = from;
                settings = widget().settings().load();
                flow.reload();
                random.ifPresent(RandomGameSetup::reroll);
            });
        }

        /// New game → Tournament (ADR 0169): a Run under way to continue or give up, else the setup of a new
        /// Run's first Cup or of the open Run's next one.
        private List<Widget> tournament() {
            if (runPlay.isEmpty()) {
                var under = flow.run();
                if (under.isPresent()) {
                    var run = under.get();
                    var lines = new ArrayList<>(TournamentSetupView.underWay(run, texts(),
                            () -> setState(() -> resumeRun(run)), () -> setState(flow::giveUpRun)));
                    lines.add(backButton());
                    return lines;
                }
            }
            var chosen = setup.orElseGet(() -> {
                var open = runPlay.map(found -> found.session().run());
                long seed = open.map(Run::seed).orElseGet(() -> RandomGenerator.getDefault().nextLong() & Long.MAX_VALUE);
                // a new Run chooses its Mode; an open one keeps it, a Modern one building from its Collection
                var source = open.isPresent() && open.get().mode() == Mode.CLASSIC ? Optional.<ModernSource>empty()
                        : Optional.of(flow.modernSource(open));
                var made = new TournamentSetup(DeckPool.standard(), seed, open.map(Run::mode), source);
                setup = Optional.of(made);
                return made;
            });
            int cup = runPlay.map(open -> open.session().run().finished().size() + 1).orElse(1);
            var actions = new TournamentSetupView.Actions(
                    preset -> setState(() -> chosen.choose(preset)),
                    () -> setState(chosen::customise),
                    change -> setState(() -> chosen.edit(change)),
                    (place, faction) -> setState(() -> chosen.faction(place, faction)),
                    (place, deck) -> setState(() -> chosen.deck(place, deck)),
                    () -> setState(() -> enterCup(chosen)),
                    mode -> setState(() -> chosen.mode(mode)),
                    value -> setState(() -> chosen.offFaction(value)),
                    place -> setState(() -> openRunDeck(chosen, place)),
                    stakes -> setState(() -> chosen.stakes(stakes)),
                    step -> setState(() -> chosen.potStep(step)));
            var lines = new ArrayList<>(TournamentSetupView.of(chosen, cup, DeckPool.standard(), Roster.standard(),
                    Calibration.standard(), texts(), this::faction, this::name, widget().art(), actions));
            flow.runProblem().ifPresent(problem -> lines.add(new Text(problem, Attributes.NONE.classes("home-warning"))));
            lines.add(backButton());
            return lines;
        }

        /// Opens a Run (a new one first) and enters its next Cup of `chosen`.
        private void enterCup(TournamentSetup chosen) {
            if (!chosen.ready(Roster.standard())) {
                return;
            }
            if (runPlay.isEmpty()) {
                var executor = RunPlay.background();
                var run = chosen.mode() == Mode.MODERN ? flow.services().modernRun(chosen.seed(), chosen.places())
                        : Run.classic(chosen.seed());
                runPlay = Optional.of(new RunPlay(flow.session(run, executor), executor));
            }
            runPlay.get().session().enter(chosen.rules(), chosen.offFaction(), chosen.stakes(), chosen.lineup(),
                    chosen.pot());
            setup = Optional.empty();
            page = new Flow.RunHub();
        }

        /// Opens place `place`'s Modern deck of `chosen` in the deck builder (ADR 0184); Save puts it back.
        private void openRunDeck(TournamentSetup chosen, int place) {
            var deck = chosen.places().get(place);
            editor = Optional.of(flow.runDeck(deck, chosen.source(), chosen.offFaction(),
                    deck.name(settings.language().code())));
            runDeck = Optional.of(new RunDeck.Place(place));
            nameProblem = false;
            page = new Flow.Building();
        }

        /// Takes the saved `run` up: inside its Match when it was left in one, else at the hub, or at the next
        /// Cup's setup between Cups (game-flow 7.3).
        private void resumeRun(Run run) {
            var executor = RunPlay.background();
            var open = new RunPlay(flow.session(run, executor), executor);
            runPlay = Optional.of(open);
            var current = run.current();
            if (current.isEmpty()) {
                page = new Flow.Tournament();
            } else if (current.get().match().isPresent()) {
                var saved = current.get().match().get();
                startTournamentMatch(open.session().nextMatch(DeckPool.standard().find(saved.playerDeck()).orElseThrow()));
            } else {
                page = new Flow.RunHub();
            }
        }

        /// The Run hub; while the other Series play, or the Character met next builds its deck, it looks again every
        /// half second.
        private List<Widget> hub() {
            var session = runPlay.orElseThrow().session();
            var run = session.run();
            var cup = run.current().orElseThrow().cup();
            var mine = session.playerFixture();
            boolean building = !session.opponentReady();
            if (mine.isEmpty() && !cup.over() || building) {
                lookAgain();
            }
            var actions = new RunHubView.Actions(
                    () -> setState(() -> {
                        shownSeries = mine;
                        page = new Flow.RunSeries();
                    }),
                    () -> setState(this::finishCup),
                    () -> setState(this::saveAndExit),
                    fixture -> setState(() -> {
                        watchedSeries = Optional.of(fixture);
                        page = new Flow.RunWatch();
                    }),
                    id -> setState(() -> openHubDeck(run, id)));
            var lines = new ArrayList<>(RunHubView.of(run, cup, mine, session.notes(), session.watched(), texts(),
                    widget().avatars(), session.flagged(), building, this::name, actions));
            runDeckProblem.ifPresent(problem -> lines.add(1, new Text(problem,
                    Attributes.NONE.id(RUN_DECK_PROBLEM).classes("home-warning"))));
            return lines;
        }

        /// Opens the deck `id` of the player's Lineup in the deck builder on their Collection (ADR 0186); Save
        /// repairs it.
        private void openHubDeck(Run run, String id) {
            var current = run.current().orElseThrow();
            var deck = current.lineup().find(id).orElseThrow();
            editor = Optional.of(flow.runDeck(deck, flow.modernSource(Optional.of(run)), current.offFaction(),
                    deck.name(settings.language().code())));
            runDeck = Optional.of(new RunDeck.Hub(id));
            nameProblem = false;
            page = new Flow.Building();
        }

        /// Puts the deck `list` the builder kept where it belongs: a place of the setup, or the Lineup's deck it
        /// repairs; a deck the Run refuses says why on the hub.
        private void keepRunDeck(RunDeck target, DeckList list) {
            switch (target) {
                case RunDeck.Place(int place) -> setup.orElseThrow().edited(place, list);
                case RunDeck.Hub(var id) -> {
                    try {
                        runPlay.orElseThrow().session().repair(id, list);
                        runDeckProblem = Optional.empty();
                    } catch (IllegalArgumentException | IllegalStateException e) {
                        runDeckProblem = Optional.of(e.getMessage());
                    }
                }
            }
        }

        private void lookAgain() {
            if (poll.isPresent()) {
                return;
            }
            context().host().ifPresent(host -> poll = Optional.of(host.after(Duration.ofMillis(500), () -> {
                poll = Optional.empty();
                if (isMounted() && page instanceof Flow.RunHub) {
                    setState(() -> {
                    });
                }
            })));
        }

        /// The player's Series the hub opened: as it stands, or as it ended.
        private List<Widget> seriesPage() {
            var session = runPlay.orElseThrow().session();
            var fixture = shownSeries.orElseThrow();
            var live = session.playerFixture().filter(fixture::equals).isPresent();
            var series = live ? session.series() : session.lastSeries().filter(last -> last.fixture().equals(fixture))
                    .orElseThrow().series();
            var stakes = live ? seriesStakes(session) : SeriesStakes.NONE;
            return SeriesView.of(series, fixture, DeckPool.standard(), Calibration.standard(), texts(), stakes, this::name,
                    new SeriesView.Actions(
                            deck -> setState(() -> session.ban(deck)),
                            deck -> setState(() -> startTournamentMatch(session.nextMatch(deck))),
                            () -> go(new Flow.RunHub()),
                            band -> setState(() -> {
                                stakeBand = Optional.of(band);
                                stakeOption = 0;
                            }),
                            option -> setState(() -> stakeOption = option),
                            () -> setState(() -> stakes.chosen().ifPresent(stake -> {
                                session.stake(stakes.band(), stake);
                                stakeBand = Optional.empty();
                                stakeOption = 0;
                            })),
                            () -> setState(() -> {
                                session.declineStake();
                                stakeBand = Optional.empty();
                                stakeOption = 0;
                            })));
        }

        /// The Stakes of the player's Series under way as the page shows them (ADR 0186).
        private SeriesStakes seriesStakes(RunSession session) {
            var offer = session.stakeOffer();
            if (offer.isEmpty()) {
                return new SeriesStakes(List.of(), Band.I, List.of(), 0, session.escrow());
            }
            var bands = offer.get().bands();
            var band = stakeBand.filter(bands::contains).orElse(bands.getFirst());
            var choices = stakeChoices.orElseGet(() -> {
                var made = flow.services().stakeChoices();
                stakeChoices = Optional.of(made);
                return made;
            });
            return new SeriesStakes(bands, band, choices.options(band, offer.get().offered()), stakeOption,
                    Optional.empty());
        }

        /// Starts the player's Match of `plan`; leaving it goes back to its Series.
        private void startTournamentMatch(MatchPlan plan) {
            var code = settings.language().code();
            var decks = new MatchDecks(flow.deck(plan.playerDeck()), plan.playerDeck().name(code),
                    flow.deck(plan.opponentDeck()), plan.opponentDeck().name(code));
            var session = runPlay.orElseThrow().session();
            shownSeries = session.playerFixture();
            from = new Flow.RunSeries();
            page = new Flow.Playing(decks);
            playing = Optional.of(widget().match().apply(new MatchStart(decks, this::leave, Optional.empty(),
                    OptionalLong.of(plan.seed()), Optional.empty(), Optional.of(new TournamentMatch(plan, session)))));
        }

        /// A Characters' Series to watch (ADR 0179); the hub when it is no longer there.
        private List<Widget> watchPage() {
            var session = runPlay.orElseThrow().session();
            var played = watchedSeries.map(fixture -> session.watched().get(fixture));
            if (played.isEmpty() || played.get() == null) {
                page = new Flow.RunHub();
                return hub();
            }
            var fixture = watchedSeries.get();
            var matches = WatchedMatch.of(fixture, played.get(), DeckPool.standard());
            return WatchSeriesView.of(fixture, played.get(), matches, texts(), new WatchSeriesView.Actions(
                    watched -> setState(() -> startWatching(watched)), () -> go(new Flow.RunHub())));
        }

        /// Plays a Characters' Match back on the table; leaving it comes back to its Series.
        private void startWatching(WatchedMatch watched) {
            var start = MatchStart.watching(watched, settings.language().code(), flow::deck, this::leave);
            from = new Flow.RunWatch();
            page = new Flow.Playing(start.decks());
            playing = Optional.of(widget().match().apply(start));
        }

        private void finishCup() {
            shownCup = Optional.of(runPlay.orElseThrow().session().finishCup());
            page = new Flow.CupResult();
        }

        /// The Cup just finished, then the next Cup or the Run's end.
        private List<Widget> cupResult() {
            var session = runPlay.orElseThrow().session();
            return CupResultView.of(shownCup.orElseThrow(), session.run(), texts(), this::name, new CupResultView.Actions(
                    () -> go(new Flow.Tournament()),
                    () -> setState(this::endRun)));
        }

        /// Ends the Run: its Score to the ladder, the Run closed, the main menu saying so.
        private void endRun() {
            var open = runPlay.orElseThrow();
            int score = open.session().run().score();
            open.session().end(Instant.now());
            open.close();
            runPlay = Optional.empty();
            flow.reload();
            note = Optional.of(texts().get(Msg.RUN_ENDED, score));
            page = new Flow.Main();
        }

        /// Leaves the hub for the main menu: the Run is kept, its other Series stop until it is taken up.
        private void saveAndExit() {
            runPlay.ifPresent(open -> {
                open.session().save();
                open.close();
            });
            runPlay = Optional.empty();
            setup = Optional.empty();
            page = new Flow.Main();
        }

        /// New game → Random game (ADR 0101): the setup rolled once on the first visit.
        private List<Widget> randomGame() {
            var setup = random.orElseGet(() -> {
                var made = flow.randomGame(RandomGenerator.getDefault());
                random = Optional.of(made);
                return made;
            });
            var actions = new RandomGameView.Actions(
                    mode -> setState(() -> setup.mode(mode)),
                    tier -> setState(() -> setup.tier(tier)),
                    faction -> setState(() -> setup.faction(faction)),
                    deck -> setState(() -> setup.adjust(deck)),
                    () -> setState(setup::reroll),
                    () -> setState(() -> setup.start().ifPresent(start -> startRandom(start, new Flow.RandomGame()))));
            var lines = new ArrayList<>(RandomGameView.of(setup, Roster.standard(), DeckPool.standard(),
                    Calibration.standard(), texts(), this::faction, this::name, widget().avatars(), widget().art(),
                    actions));
            lines.add(backButton());
            return lines;
        }

        /// Starts the Random game's match against the rolled Character, which knows its Dossier; leaving
        /// it goes back to `back`.
        private void startRandom(RandomGameStart start, Flow back) {
            var code = settings.language().code();
            var roll = start.roll();
            var opponent = roll.opponent();
            var decks = new MatchDecks(flow.deck(roll.deck()), roll.deck().name(code), flow.deck(opponent.deck()),
                    opponent.deck().name(code));
            from = back;
            page = new Flow.Playing(decks);
            playing = Optional.of(widget().match().apply(new MatchStart(decks, this::leave,
                    Optional.of(Opponent.of(opponent, flow.record().dossier(opponent.id()))), OptionalLong.empty(),
                    Optional.of(start))));
        }

        /// A new deck (ADR 0190): the faction by its crest, then its leaders as tiles over their art; choosing
        /// one opens the builder on the new deck.
        private List<Widget> newDeck() {
            var lines = new ArrayList<Widget>();
            lines.add(title(Msg.DECKS_NEW));
            var builder = flow.builder();
            var factions = builder.factions();
            var chosen = newDeckFaction.filter(factions::contains).orElse(factions.getFirst());
            lines.addAll(NewDeckView.of(factions, chosen, builder.leaders(chosen), texts(), this::faction, this::name,
                    widget().art(), faction -> setState(() -> newDeckFaction = Optional.of(faction)),
                    leader -> setState(() -> open(Optional.of(flow.create(texts().get(Msg.DECK_NEW_NAME,
                            faction(chosen)), leader))))));
            lines.add(backButton());
            return lines;
        }

        /// The deck library (ADR 0190): the free-play decks as tiles over their covers' art, a new one first.
        private List<Widget> decks() {
            var lines = new ArrayList<Widget>();
            lines.add(title(Msg.DECKS_TITLE));
            var tiles = new ArrayList<DeckLibraryView.Tile>();
            for (var row : flow.decks()) {
                var list = row.deck().list();
                var counts = row.summary().map(summary -> texts().get(Msg.DECKS_COUNTS, summary.cards(),
                        summary.provisions(), summary.limit())).orElse("");
                tiles.add(new DeckLibraryView.Tile(row.index(), row.deck().name(), row.faction(),
                        widget().art().cover(list.leaderId(), list.cardIds()), status(row), row.playable(),
                        row.opened().isPresent(), counts));
            }
            lines.addAll(DeckLibraryView.of(tiles, deckFilter, flow.builder().factions(), texts(), this::faction,
                    widget().art(), new DeckLibraryView.Actions(
                            faction -> setState(() -> deckFilter = faction),
                            () -> go(new Flow.NewDeck()),
                            index -> setState(() -> open(flow.edit(index))),
                            index -> setState(() -> {
                                flow.delete(index);
                                theirs = -1;
                            }))));
            lines.add(backButton());
            problem().ifPresent(lines::add);
            return lines;
        }

        /// Opens `found` in the builder.
        private void open(Optional<DeckEditor> found) {
            found.ifPresent(opened -> {
                editor = Optional.of(opened);
                nameProblem = false;
                page = new Flow.Building();
            });
        }

        private Widget builder(DeckEditor opened) {
            IntFunction<String> names = this::name;
            // as many cards as the window has room for (ADR 0191): the stylesheet says how many by its size
            opened.layout((int) Math.round(context().token(COLUMNS, CardGrid.PER_ROW)),
                    (int) Math.round(context().token(ROWS, CardGrid.ROWS)));
            var actions = new DeckBuilderView.Actions(
                    card -> setState(() -> opened.add(card)),
                    id -> setState(() -> opened.remove(id)),
                    index -> setState(() -> opened.page(index, names)),
                    query -> setState(() -> opened.query(query)),
                    typed -> setState(() -> opened.search(typed)),
                    step -> setState(() -> opened.cycleLeader(step)),
                    step -> setState(() -> opened.cycleStratagem(step)),
                    typed -> setState(() -> opened.rename(typed)),
                    () -> setState(() -> {
                        if (runDeck.isPresent()) {
                            keepRunDeck(runDeck.get(), DeckList.of(opened.draft().deck()));
                            closeBuilder();
                        } else if (flow.keep(opened)) {
                            closeBuilder();
                        } else {
                            nameProblem = true;
                        }
                    }),
                    () -> setState(this::closeBuilder),
                    card -> {
                        setState(() -> tipped = Optional.of(card));
                        preview(card);
                    },
                    cardId -> setState(() -> {
                        if (tipped.filter(card -> card.id() == cardId).isPresent()) {
                            tipped = Optional.empty();
                        }
                        if (previewed.equals(OptionalInt.of(cardId))) {
                            endPreview();
                        }
                    }),
                    card -> setState(() -> inspect(card)),
                    spots::put);
            var layers = new ArrayList<Widget>();
            layers.add(DeckBuilderView.of(opened, texts(), names, this::portrait, widget().inks(), widget().art(),
                    moving, actions, nameProblem));
            // the description of the card under the pointer beside it, and the card's details over all (ADR 0192)
            if (inspected.isEmpty()) {
                tipped.ifPresent(card -> Optional.ofNullable(spots.get(card.id())).filter(_ -> stage != null)
                        .ifPresent(rect -> layers.add(CardTip.of(details(card), rect, stage, texts()))));
            }
            inspected.ifPresent(card -> layers.add(InspectView.of(details(card), portrait(card), inspectMoving, texts(),
                    widget().inks(), () -> setState(this::closeInspection))));
            return new Spot(new Stack(layers, Attributes.NONE.id(BUILDER_STAGE)), rect -> stage = rect, () -> {
            }, Attributes.NONE.classes("builder-stage-spot"));
        }

        /// What is printed on `card`, in the player's language.
        private CardDetails details(CardDef card) {
            return Inspector.printed(0, card, new Lexicon(texts(), widget().cardNames().apply(settings.language())));
        }

        /// Shows `card` whole over the builder (ADR 0192): the inspect view of the match, its premium video with its
        /// sound once it plays and its frame is made, whatever the premium policy, as a card shown whole does.
        private void inspect(CardDef card) {
            closeInspection();
            endPreview();
            tipped = Optional.empty();
            inspected = Optional.of(card);
            int cardId = card.id();
            var marks = InspectView.marks(Inspector.printed(card), widget().inks());
            widget().faces().portraitOverlay(cardId, marks, overlay -> {
                if (isMounted() && inspected.filter(shown -> shown.id() == cardId).isPresent() && overlay.isPresent()) {
                    inspectOverlay = overlay;
                    showInspected();
                }
            });
            inspectPlayer = widget().premium().inspect(cardId, () -> {
                if (isMounted() && inspected.filter(shown -> shown.id() == cardId).isPresent()) {
                    inspectPlaying = true;
                    showInspected();
                }
            });
        }

        /// Shows the inspected card's video once it plays and its frame is made.
        private void showInspected() {
            if (inspectPlaying && inspectOverlay.isPresent() && inspectPlayer.isPresent()) {
                setState(() -> inspectMoving = Optional.of(new InspectView.Moving(inspectPlayer.get(),
                        inspectOverlay.get())));
            }
        }

        /// Closes the card's details and stops their video.
        private void closeInspection() {
            if (inspectPlayer.isPresent()) {
                widget().premium().endInspect();
            }
            inspected = Optional.empty();
            inspectPlayer = Optional.empty();
            inspectOverlay = Optional.empty();
            inspectPlaying = false;
            inspectMoving = Optional.empty();
        }

        /// Plays the premium video of the grid card `card` under the pointer, silent, its frame over it
        /// (ADR 0191), unless the settings play no premium card; the video shows once it plays and its
        /// frame has been made.
        private void preview(CardDef card) {
            int cardId = card.id();
            if (previewed.equals(OptionalInt.of(cardId)) || settings.premium() == PremiumPolicy.OFF
                    || !widget().premium().has(cardId)) {
                return;
            }
            setState(() -> {
                endPreview();
                previewed = OptionalInt.of(cardId);
                var marks = InspectView.marks(Inspector.printed(card), widget().inks());
                widget().faces().portraitOverlay(cardId, marks, overlay -> {
                    if (isMounted() && previewed.equals(OptionalInt.of(cardId)) && overlay.isPresent()) {
                        previewOverlay = overlay;
                        showPreview(cardId);
                    }
                });
                previewPlayer = widget().premium().preview(cardId, () -> {
                    if (isMounted() && previewed.equals(OptionalInt.of(cardId))) {
                        previewPlaying = true;
                        showPreview(cardId);
                    }
                });
                if (previewPlayer.isEmpty()) {
                    previewed = OptionalInt.empty();
                }
            });
        }

        /// Shows the preview of `cardId` once both its video plays and its frame is made.
        private void showPreview(int cardId) {
            if (previewPlaying && previewOverlay.isPresent() && previewPlayer.isPresent()) {
                setState(() -> moving = Optional.of(new DeckBuilderView.Preview(cardId,
                        new InspectView.Moving(previewPlayer.get(), previewOverlay.get()))));
            }
        }

        /// Stops the preview, if one plays.
        private void endPreview() {
            if (previewed.isPresent()) {
                widget().premium().endPreview();
            }
            previewed = OptionalInt.empty();
            previewPlayer = Optional.empty();
            previewOverlay = Optional.empty();
            previewPlaying = false;
            moving = Optional.empty();
        }

        private void closeBuilder() {
            endPreview();
            closeInspection();
            tipped = Optional.empty();
            spots.clear();
            page = switch (runDeck.orElse(null)) {
                case RunDeck.Place _ -> new Flow.Tournament();
                case RunDeck.Hub _ -> new Flow.RunHub();
                case null -> new Flow.Decks();
            };
            runDeck = Optional.empty();
            editor = Optional.empty();
            nameProblem = false;
        }

        /// Free play (ADR 0078): both decks, the AI or a Character (ADR 0099) and the seed, Play, and the
        /// way to the deck library, where the free-play decks are made (ADR 0190). The decks and who plays
        /// the opponent stand on the two sides, the player's and the opponent's (ADR 0137).
        private List<Widget> freePlay() {
            var lines = new ArrayList<Widget>();
            lines.add(title(Msg.FREE_TITLE));
            lines.add(new Text(texts().get(Msg.FREE_PROMPT), Attributes.NONE.classes("home-label")));
            var choices = flow.freePlayChoices(settings.language().code());
            yours = Math.clamp(yours, 0, choices.size() - 1);
            if (theirs < 0 || theirs >= choices.size()) {
                theirs = FlowController.opponent(choices, yours);
            }
            // The two sides apart (ADR 0137): the player's deck at the left in blue, the opponent's
            // deck and who plays it at the right in red. Each deck is chosen by its faction's crest and on a
            // carousel of that faction's decks (ADR 0189).
            // The seed under the player's deck (ADR 0189), where the side has room.
            var mine = List.of(
                    new Text(texts().get(Msg.FREE_YOURS), Attributes.NONE.classes("home-label")),
                    deckPicker("yours", choices, yours, index -> yours = index),
                    new Column(List.of(new Text(texts().get(Msg.FREE_SEED), Attributes.NONE.classes("home-label")),
                            new TextInput(seed, typed -> seed = typed).filter(TextFilter.DIGITS).maxLength(18)
                                    .placeholder(texts().get(Msg.FREE_SEED_HINT))
                                    .withAttributes(Attributes.NONE.id(FREE_SEED).classes("home-seed"))),
                            Attributes.NONE.classes("home-field")));
            var other = new ArrayList<Widget>();
            other.add(new Text(texts().get(Msg.FREE_OPPONENT), Attributes.NONE.classes("home-label")));
            other.add(deckPicker("theirs", choices, theirs, index -> theirs = index));
            // Who plays it: the AI's bar, then the Character stepper and its note, the shown Character's
            // avatar (ADR 0136) beside them all.
            other.add(new Text(texts().get(Msg.FREE_AI), Attributes.NONE.classes("home-label")));
            var played = new ArrayList<Widget>();
            var tiers = ChoiceBar.choices(List.of(Tier.values()), FlowScreen::tierId, option -> texts().get(switch (option) {
                case RANDOM -> Msg.FREE_AI_RANDOM_SHORT;
                case LOOKAHEAD -> Msg.FREE_AI_LOOKAHEAD_SHORT;
                case SEARCH -> Msg.FREE_AI_SEARCH_SHORT;
            }));
            var tier = opponent instanceof Opponent.OfTier(var chosenTier) ? chosenTier : null;
            other.add(ChoiceBar.of(FREE_AI, tiers, tier, option -> setState(() -> opponent = Opponent.of(option))));
            if (tier != null) {
                other.add(new Text(texts().get(switch (tier) {
                    case RANDOM -> Msg.FREE_AI_RANDOM;
                    case LOOKAHEAD -> Msg.FREE_AI_LOOKAHEAD;
                    case SEARCH -> Msg.FREE_AI_SEARCH;
                }), Attributes.NONE.id(FREE_AI + "-note").classes("home-note")));
            }
            // The Characters' names are long (Barnabas-Basil Foulty): beside the tiers they overran
            // the row, so the stepper has one of its own.
            played.add(new Row(characterStepper(choices), Attributes.NONE.classes("home-row", "home-stepper")));
            characterNote().ifPresent(played::add);
            var shown = flow.characters().get(browsed);
            var avatar = widget().avatars().of(shown);
            if (avatar.isEmpty()) {
                other.addAll(played);
            } else {
                other.add(new Row(List.of(
                        AvatarView.of(avatar.get(), shown.name().in(settings.language().code()), FREE_CHARACTER_AVATAR,
                                "home-avatar-stepper"),
                        new Column(played, Attributes.NONE.classes("home-character"))),
                        Attributes.NONE.classes("home-avatar-row")));
            }
            lines.add(Versus.of(Versus.side(Versus.Side.YOURS, FREE_YOURS, texts(), mine),
                    Versus.side(Versus.Side.THEIRS, FREE_THEIRS, texts(), other), texts()));
            lines.add(new Button(texts().get(Msg.FREE_PLAY), () -> setState(() -> freePlay(choices)))
                    .withAttributes(Attributes.NONE.id(FREE_START).classes("primary", "home-wide")));
            // The free-play decks are made in the deck library on the main menu (ADR 0190).
            lines.add(new Row(List.of(
                    new Button(texts().get(Msg.FREE_DECK_BUILDER), () -> go(new Flow.Decks()))
                            .withAttributes(Attributes.NONE.id(FREE_DECKS).classes("outlined")),
                    backButton()),
                    Attributes.NONE.classes("home-row")));
            problem().ifPresent(lines::add);
            return lines;
        }

        /// The Character free play may seat (ADR 0099), stepped through the roster with ◀ ▶: pressing
        /// the name, or stepping, seats it and puts its deck on the opponent's side.
        private List<Widget> characterStepper(List<DeckChoice> choices) {
            var characters = flow.characters();
            browsed = Math.floorMod(browsed, characters.size());
            var shown = characters.get(browsed);
            boolean seated = opponent.equals(Opponent.of(shown));
            return List.of(
                    new Button("◀", () -> setState(() -> step(choices, -1)))
                            .withAttributes(Attributes.NONE.id(FREE_CHARACTER_PREVIOUS).classes("arrow")),
                    new Button(shown.name().in(settings.language().code()), () -> setState(() -> seat(choices, shown)))
                            .disabled(seated).withAttributes(Attributes.NONE.id(FREE_CHARACTER_SEAT)
                                    .classes(seated ? "primary" : "outlined", "home-grow")),
                    new Button("▶", () -> setState(() -> step(choices, 1)))
                            .withAttributes(Attributes.NONE.id(FREE_CHARACTER_NEXT).classes("arrow")));
        }

        /// Who the seated Character is, if one is.
        private Optional<Widget> characterNote() {
            var code = settings.language().code();
            return opponent instanceof Opponent.OfCharacter(var character, var _, var _)
                    ? Optional.of(new Text(texts().get(Msg.FREE_CHARACTER_NOTE, character.name().in(code),
                    character.title().in(code), character.tier().number(), character.deck().name(code)),
                    Attributes.NONE.id(FREE_CHARACTER).classes("home-note")))
                    : Optional.empty();
        }

        /// Seats the Character `by` steps along the roster.
        private void step(List<DeckChoice> choices, int by) {
            var characters = flow.characters();
            browsed = Math.floorMod(browsed + by, characters.size());
            seat(choices, characters.get(browsed));
        }

        /// Seats `character` and puts its deck on the opponent's side.
        private void seat(List<DeckChoice> choices, CharacterProfile character) {
            opponent = Opponent.of(character);
            FlowController.deckOf(choices, character).ifPresent(index -> theirs = index);
        }

        /// The deck for `side` (ADR 0189): the crests of the factions with decks, a crest putting its
        /// faction's first deck on that side, and the chosen deck's faction's decks on a carousel, a
        /// Predefined deck with its strength, a deck of the player's with where it comes from.
        private Widget deckPicker(String side, List<DeckChoice> choices, int chosen, IntConsumer choose) {
            var factions = choices.stream().map(DeckChoice::faction).distinct().toList();
            var firsts = choices.stream().map(DeckChoice::faction).toList();
            var current = choices.get(chosen).faction();
            var crests = CrestPicker.of(FactionCrests.of(factions, faction -> factionId(side, faction), this::faction,
                    widget().art()), current, faction -> setState(() -> choose.accept(firsts.indexOf(faction))));
            var indices = new ArrayList<Integer>();
            var slides = new ArrayList<DeckCarousel.Slide>();
            for (int i = 0; i < choices.size(); i++) {
                var choice = choices.get(i);
                if (choice.faction() != current) {
                    continue;
                }
                indices.add(i);
                int leader = choice.deck().leader().id();
                var strength = choice.poolId().flatMap(id -> {
                    var measured = Calibration.standard().deck(id);
                    return measured.isPresent() ? Optional.of(Integer.toString(measured.getAsInt())) : Optional.empty();
                });
                var note = switch (choice.origin()) {
                    case PREDEFINED -> Optional.<String>empty();
                    case FREE_PLAY -> Optional.of(texts().get(Msg.FREE_FROM_FREE_PLAY));
                    case COLLECTION -> Optional.of(texts().get(Msg.FREE_FROM_COLLECTION));
                };
                int cover = widget().art().cover(leader, choice.deck().cards().stream().map(CardDef::id).toList());
                slides.add(new DeckCarousel.Slide(choiceId(side, i), choice.name(), cover, name(leader), strength, note));
            }
            return new Column(List.of(crests, DeckCarousel.of(decksId(side), slides, indices.indexOf(chosen),
                    index -> setState(() -> choose.accept(indices.get(index))), widget().art())),
                    Attributes.NONE.classes("home-deck-picker"));
        }

        /// Starts free play's match with the chosen decks, opponent and seed.
        private void freePlay(List<DeckChoice> choices) {
            var mine = choices.get(yours);
            var other = choices.get(theirs);
            var decks = new MatchDecks(mine.deck(), mine.name(), other.deck(), other.name());
            var chosen = seed.isBlank() ? OptionalLong.empty() : OptionalLong.of(Long.parseLong(seed.strip()));
            from = new Flow.FreePlay();
            page = new Flow.Playing(decks);
            playing = Optional.of(widget().match().apply(new MatchStart(decks, this::leave, Optional.of(opponent),
                    chosen)));
        }

        /// The portrait of `card` with its printed numbers, asked for the first time it is shown.
        private Optional<Image> portrait(CardDef card) {
            int id = card.id();
            var found = portraits.get(id);
            if (found != null) {
                return Optional.of(found);
            }
            if (asked.add(id)) {
                widget().faces().portrait(id, InspectView.marks(Inspector.printed(card), widget().inks()), image -> {
                    asked.remove(id);
                    if (isMounted() && image.isPresent()) {
                        setState(() -> portraits.put(id, image.get()));
                    }
                });
            }
            return Optional.empty();
        }

        /// The deck's validation line: ready, the first thing in the way, or a leader that is gone;
        /// cards left out on opening are said after it.
        private String status(DeckRow row) {
            if (row.summary().isEmpty()) {
                return texts().get(Msg.DECK_GONE);
            }
            var summary = row.summary().get();
            var line = summary.legal() ? texts().get(Msg.DECK_LEGAL)
                    : DeckTexts.violation(summary.violations().getFirst(), texts(), this::name);
            var dropped = row.opened().map(opened -> opened.dropped().size()).orElse(0);
            return dropped == 0 ? line : line + " · " + texts().get(Msg.DECK_DROPPED, dropped);
        }

        /// A menu item: a word that is pressed, not a button (ADR 0133).
        private Widget item(Msg label, String id, Runnable action) {
            return new Button(texts().get(label), action).withAttributes(Attributes.NONE.id(id).classes(ITEM));
        }

        private Widget backButton() {
            return new Button(texts().get(Msg.DECKS_BACK), this::back).withAttributes(Attributes.NONE.id(BACK));
        }

        private Widget title(Msg key) {
            return new Text(texts().get(key), Attributes.NONE.classes("home-title"));
        }

        private Optional<Widget> noteLine() {
            return note.map(text -> new Text(text, Attributes.NONE.id(NOTE).classes("home-note")));
        }

        private Optional<Widget> problem() {
            return flow.problem().map(reason -> new Text(texts().get(Msg.PROFILE_NOT_SAVED, reason),
                    Attributes.NONE.id(NOTE).classes("home-warning")));
        }
    }
}
