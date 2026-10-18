package io.github.digitalsmile.gwent.app.flow;

import dev.goldberry.gpu.view.Canvas3dRenderer;
import dev.goldberry.widget.BuildContext;
import dev.goldberry.widget.State;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Column;
import io.github.digitalsmile.gwent.app.art.MenuArt;
import io.github.digitalsmile.gwent.app.backdrop.Backdrops;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.character.AvatarSet;
import io.github.digitalsmile.gwent.app.deck.DeckBuilderView;
import io.github.digitalsmile.gwent.app.deck.DeckLibraryView;
import io.github.digitalsmile.gwent.app.deck.NewDeckView;
import io.github.digitalsmile.gwent.app.flow.page.BuilderPage;
import io.github.digitalsmile.gwent.app.flow.page.DeckPages;
import io.github.digitalsmile.gwent.app.flow.page.FreePlayPage;
import io.github.digitalsmile.gwent.app.flow.page.LoadPage;
import io.github.digitalsmile.gwent.app.flow.page.MainPages;
import io.github.digitalsmile.gwent.app.flow.page.PageHost;
import io.github.digitalsmile.gwent.app.flow.page.RandomGamePage;
import io.github.digitalsmile.gwent.app.flow.page.TournamentPages;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.keys.Control;
import io.github.digitalsmile.gwent.app.keys.KeyBindings;
import io.github.digitalsmile.gwent.app.match.Opponent;
import io.github.digitalsmile.gwent.app.match.screen.LabelInks;
import io.github.digitalsmile.gwent.app.panel.CloseCross;
import io.github.digitalsmile.gwent.app.premium.PremiumCards;
import io.github.digitalsmile.gwent.app.random.RandomGameStart;
import io.github.digitalsmile.gwent.app.settings.DisplayMode;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.settings.SettingsStore;
import io.github.digitalsmile.gwent.app.tournament.TournamentMatch;
import io.github.digitalsmile.gwent.app.tournament.WatchedMatch;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.rules.deck.Deck;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/// The game outside a match (ADR 0096; the main menu of ADR 0076 before it), along game-flow's screen
/// map ([Flow]): the main menu with New game, Decks, Load, Settings and Quit, New game's kinds of game and
/// Settings ([MainPages]); free play's setup ([FreePlayPage]); the Random game ([RandomGamePage]); the
/// Tournament ([TournamentPages]); the deck library ([DeckLibraryView], ADR 0190) and a new deck's faction
/// and leader ([NewDeckView]) in [DeckPages]; the deck builder ([DeckBuilderView], ADR 0077) in
/// [BuilderPage]; and Load, with the saved games and the Record's ladders and Dossiers (ADR 0100), in
/// [LoadPage]. The pages, in `app.flow.page`, build on this screen's state as their [PageHost]; their
/// elements' ids are [FlowIds]. A match replaces the menus, and its own menu leads back here. Every page
/// stands over the menus' animated backdrop when there is one (ADR 0130), in a column at the window's left,
/// without a panel; the main menu and New game are lists of words rather than buttons (ADR 0133).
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

    @Override
    public State<?> createState() {
        return new FlowState();
    }

    /// The page shown, the settings, the match on and the main menu's note; the pages themselves, each with
    /// what it keeps while the screen lasts.
    static final class FlowState extends State<FlowScreen> implements PageHost {

        private FlowController flow;
        private Flow page;
        private Settings settings;
        /// The match on, made once per start so that its state lasts.
        private Optional<Widget> playing = Optional.empty();
        /// Said once on the next page: where an unreadable profile went, or why it could not.
        private Optional<String> note = Optional.empty();
        /// The page a match was started from, where leaving it goes back to.
        private Flow from = new Flow.FreePlay();
        /// This screen's answer to the keys while it is mounted (ADR 0087).
        private Optional<KeyBindings.Binding> keys = Optional.empty();
        private final MainPages main = new MainPages(this);
        private final FreePlayPage freePlay = new FreePlayPage(this);
        private final RandomGamePage random = new RandomGamePage(this);
        private final BuilderPage builder = new BuilderPage(this);
        private final DeckPages decks = new DeckPages(this, builder, freePlay);
        private final TournamentPages tournament = new TournamentPages(this, builder);
        private final LoadPage load = new LoadPage(this, tournament, random);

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
            tournament.dispose();
            builder.dispose();
        }

        /// What a key does in the menus (ADR 0087): Esc goes back. A match on answers its keys first.
        boolean key(Control control) {
            if (control == Control.BACK && builder.inspecting()) {
                setState(builder::closeInspection);
                return true;
            }
            return control == Control.BACK && back();
        }

        /// One step up the screen map, as the page's Back button does; returns whether there was
        /// somewhere to go ([Flow#up]).
        @Override
        public boolean back() {
            var to = Flow.up(page);
            to.ifPresent(next -> setState(() -> page = next));
            return to.isPresent();
        }

        @Override
        public Widget build(BuildContext context) {
            var backdrop = widget().backdrop();
            switch (page) {
                case Flow.Playing _ when playing.isPresent() -> {
                    return playing.get();
                }
                case Flow.Building _ when builder.opened().isPresent() -> {
                    return Backdrops.under(backdrop, new Column(List.of(builder.page(builder.opened().get())),
                            Attributes.NONE.id(FlowIds.ROOT).classes(Backdrops.classes(backdrop, "home-building"))));
                }
                default -> {
                }
            }
            var lines = switch (page) {
                case Flow.Unreadable(var reason) -> main.unreadable(reason);
                case Flow.Main _, Flow.Playing _, Flow.Building _ -> main.main();
                case Flow.NewGame _ -> main.newGame();
                case Flow.FreePlay _ -> freePlay.lines();
                case Flow.RandomGame _ -> random.lines();
                case Flow.Tournament _ -> tournament.tournament();
                case Flow.RunHub _ -> tournament.hub();
                case Flow.RunSeries _ -> tournament.series();
                case Flow.RunWatch _ -> tournament.watch();
                case Flow.CupResult _ -> tournament.cupResult();
                case Flow.NewDeck _ -> decks.newDeck();
                case Flow.Decks _ -> decks.library();
                case Flow.Load _ -> load.lines();
                case Flow.Settings _ -> main.settingsPage();
            };
            if (Flow.up(page).isPresent()) {
                lines.add(CloseCross.of(FlowIds.CLOSE, this::back));
            }
            // Settings shows its three groups side by side (ADR 0097), free play and the Random game
            // their two sides (ADR 0137); the main menu and New game are lists of words, without
            // buttons (ADR 0133).
            var panel = new Column(lines, switch (page) {
                case Flow.Settings _, Flow.Tournament _, Flow.RunHub _, Flow.RunSeries _, Flow.RunWatch _,
                     Flow.CupResult _ ->
                        Attributes.NONE.id(FlowIds.PANEL).classes("home-panel-wide");
                case Flow.Decks _, Flow.NewDeck _ ->
                        Attributes.NONE.id(FlowIds.PANEL).classes(FlowIds.VERSUS_PANEL, "home-panel-decks");
                case Flow.FreePlay _, Flow.RandomGame _ ->
                        Attributes.NONE.id(FlowIds.PANEL).classes(FlowIds.VERSUS_PANEL);
                case Flow.Main _, Flow.NewGame _, Flow.Playing _, Flow.Building _ ->
                        Attributes.NONE.id(FlowIds.PANEL).classes(FlowIds.MENU);
                default -> Attributes.NONE.id(FlowIds.PANEL);
            });
            return Backdrops.under(backdrop, new Column(List.of(panel),
                    Attributes.NONE.id(FlowIds.ROOT).classes(Backdrops.classes(backdrop))));
        }

        @Override
        public Flow page() {
            return page;
        }

        @Override
        public void show(Flow next) {
            page = next;
        }

        @Override
        public FlowController flow() {
            return flow;
        }

        @Override
        public FlowScreen screen() {
            return widget();
        }

        @Override
        public BuildContext buildContext() {
            return context();
        }

        @Override
        public Settings settings() {
            return settings;
        }

        @Override
        public void change(Runnable change) {
            setState(change);
        }

        @Override
        public Optional<String> note() {
            return note;
        }

        @Override
        public void note(Optional<String> text) {
            note = text;
        }

        @Override
        public void changeSettings(Settings next) {
            setState(() -> {
                boolean display = next.display() != settings.display();
                settings = next;
                widget().settings().save(next);
                if (display) {
                    widget().display().accept(next.display());
                }
            });
        }

        @Override
        public void play(Flow back, MatchStart start) {
            from = back;
            page = new Flow.Playing(start.decks());
            playing = Optional.of(widget().match().apply(start));
        }

        /// Back from the match to the page it started from: its menu may have changed the language, and
        /// a Random game booked into the Record, so the page rolls anew (ADR 0101).
        @Override
        public void leave() {
            if (!isMounted()) {
                return;
            }
            setState(() -> {
                playing = Optional.empty();
                page = from;
                settings = widget().settings().load();
                flow.reload();
                random.reroll();
            });
        }
    }
}
