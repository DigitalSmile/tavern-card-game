package io.github.digitalsmile.gwent.app.home;

import dev.goldberry.image.Image;
import dev.goldberry.widget.BuildContext;
import dev.goldberry.widget.State;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.form.textinput.TextFilter;
import dev.goldberry.widgets.form.textinput.TextInput;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.deck.CardGrid;
import io.github.digitalsmile.gwent.app.deck.CollectionBrowser;
import io.github.digitalsmile.gwent.app.deck.CollectionView;
import io.github.digitalsmile.gwent.app.deck.DeckBuilderView;
import io.github.digitalsmile.gwent.app.deck.DeckEditor;
import io.github.digitalsmile.gwent.app.deck.DeckKind;
import io.github.digitalsmile.gwent.app.deck.DeckTexts;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.keys.Control;
import io.github.digitalsmile.gwent.app.keys.KeyBindings;
import io.github.digitalsmile.gwent.app.match.inspect.Inspector;
import io.github.digitalsmile.gwent.app.match.screen.InspectView;
import io.github.digitalsmile.gwent.app.match.screen.LabelInks;
import io.github.digitalsmile.gwent.app.panel.CloseCross;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.settings.SettingsStore;
import io.github.digitalsmile.gwent.cards.starter.StarterDeck;
import io.github.digitalsmile.gwent.profile.deck.SavedDeck;
import io.github.digitalsmile.gwent.profile.store.ProfileStoreException;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.ArrayList;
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
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/// The main menu (M7 slice 2, ADR 0076): where the game opens. A new player chooses a starter deck
/// first; then the menu shows the selected deck, whether it can be played and against whom, Play,
/// the deck list, the languages and Exit (ADR 0082). The deck list selects, renames, copies and deletes decks, and
/// opens the deck builder ([DeckBuilderView], ADR 0077) on a deck or on a new one, whose leader is
/// chosen first. Play replaces the menu with the match, whose own menu leads back here.
///
/// An unreadable profile gets its own page: it is set aside, never overwritten, before a new one
/// begins.
///
/// @param controller makes the menu's model, once
/// @param settings   the language, shared with the match's menu
/// @param cardNames  the cards' names in a language, for the validation line
/// @param match      the match screen for a start
/// @param faces      the cards' portraits for the deck builder's grid (ADR 0077)
/// @param inks       the colours of the portraits' numbers
/// @param exit       quits the game (ADR 0082)
public record HomeScreen(Supplier<HomeController> controller, SettingsStore settings,
                         Function<Language, CardNames> cardNames, Function<MatchStart, Widget> match, CardFaces faces,
                         LabelInks inks, Runnable exit)
        implements Widget.Stateful {

    public static final String ROOT = "home";
    public static final String PANEL = "home-panel";
    public static final String PLAY = "home-play";
    public static final String DECKS = "home-decks";
    public static final String DECK = "home-deck";
    public static final String STATUS = "home-status";
    public static final String NOTE = "home-note";
    public static final String NEW_PROFILE = "home-new-profile";
    public static final String BACK = "decks-back";
    /// The cross of a page that can go back (ADR 0088).
    public static final String CLOSE = "home-close";
    public static final String NEW_DECK = "decks-new";
    public static final String COLLECTION = "home-collection";
    public static final String FREE_PLAY = "home-free-play";
    public static final String EXIT = "home-exit";
    public static final String FREE_NEW_DECK = "free-new-deck";
    public static final String FREE_SEED = "free-seed";
    public static final String FREE_START = "free-start";
    /// Portraits kept for the builder's grid: a few pages' worth.
    static final int PORTRAITS = 4 * CardGrid.PAGE;

    public HomeScreen {
        Objects.requireNonNull(controller, "controller");
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(cardNames, "cardNames");
        Objects.requireNonNull(match, "match");
        Objects.requireNonNull(faces, "faces");
        Objects.requireNonNull(inks, "inks");
        Objects.requireNonNull(exit, "exit");
    }

    /// A match to show, and how to come back from it.
    ///
    /// @param decks the decks it is played with
    /// @param leave goes back to the main menu
    /// @param tier  the AI free play chose (ADR 0078); the game's own otherwise
    /// @param seed  the first match's seed free play chose; a new one otherwise
    public record MatchStart(MatchDecks decks, Runnable leave, Optional<Tier> tier, OptionalLong seed) {
        public MatchStart {
            Objects.requireNonNull(decks, "decks");
            Objects.requireNonNull(leave, "leave");
            Objects.requireNonNull(tier, "tier");
            Objects.requireNonNull(seed, "seed");
        }

        /// A match of the main menu's Play: the game's AI, a new seed.
        public MatchStart(MatchDecks decks, Runnable leave) {
            this(decks, leave, Optional.empty(), OptionalLong.empty());
        }
    }

    /// The id of the button that begins a profile with `starter`.
    public static String starterId(StarterDeck starter) {
        return "starter-" + starter.faction().name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /// The id of the button that switches to `language`.
    public static String languageId(Language language) {
        return "home-language-" + language.code();
    }

    /// The id of the button that starts a new deck led by `cardId`.
    public static String leaderId(int cardId) {
        return "leader-" + cardId;
    }

    /// The id of free play's button that puts choice `index` on `side` (`yours` or `theirs`).
    public static String choiceId(String side, int index) {
        return "free-" + side + "-" + index;
    }

    /// The id of free play's button that picks `tier`.
    public static String tierId(Tier tier) {
        return "free-ai-" + tier.name().toLowerCase(Locale.ROOT);
    }

    /// The id of `action`'s control on the free-play deck at `index`.
    public static String freeDeckId(int index, String action) {
        return "free-deck-" + index + "-" + action;
    }

    /// The id of `action`'s button on the deck at `index` of the list.
    public static String deckId(int index, String action) {
        return "deck-" + index + "-" + action;
    }

    @Override
    public State<?> createState() {
        return new HomeState();
    }

    static final class HomeState extends State<HomeScreen> {

        private HomeController home;
        private Page page;
        private Settings settings;
        /// The match on, made once per Play so that its state lasts.
        private Optional<Widget> playing = Optional.empty();
        /// Said once on the next page: where an unreadable profile went, or why it could not.
        private Optional<String> note = Optional.empty();
        /// The deck being renamed, and the name typed so far.
        private OptionalInt renaming = OptionalInt.empty();
        private String typed = "";
        /// The deck in the builder, and whether its last save was refused for the name.
        private Optional<DeckEditor> editor = Optional.empty();
        private boolean nameProblem;
        /// The grid's portraits, the least recently shown dropped first, and those asked for.
        private final Map<Integer, Image> portraits = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Integer, Image> eldest) {
                return size() > PORTRAITS;
            }
        };
        private final Set<Integer> asked = new HashSet<>();
        /// The collection being browsed.
        private Optional<CollectionBrowser> browsing = Optional.empty();
        /// Free play's choices: the decks by their place in [HomeController#freePlayChoices], the
        /// AI, and the seed as typed.
        private int yours;
        private int theirs = -1;
        private Tier tier = Tier.LOOKAHEAD;
        private String seed = "";
        /// This screen's answer to the keys while it is mounted (ADR 0087).
        private Optional<KeyBindings.Binding> keys = Optional.empty();

        @Override
        protected void initState() {
            home = widget().controller().get();
            settings = widget().settings().load();
            page = home.open();
            keys = context().host().map(host -> KeyBindings.of(host).push(this::key));
        }

        @Override
        protected void dispose() {
            keys.ifPresent(KeyBindings.Binding::close);
        }

        /// What a key does in the menus (ADR 0087): Esc goes back. A match on answers its keys first.
        boolean key(Control control) {
            return control == Control.BACK && back();
        }

        /// Back a page, as the page's Back button does, or out of renaming a deck; returns whether there
        /// was somewhere to go back to. Not out of the deck builder, whose Cancel loses the deck's
        /// changes, and not out of the main menu.
        boolean back() {
            if (renaming.isPresent()) {
                setState(() -> renaming = OptionalInt.empty());
                return true;
            }
            var to = switch (page) {
                case Page.Decks _, Page.FreePlay _, Page.Collection _ -> Optional.<Page>of(new Page.Main());
                case Page.NewDeck(var kind) -> Optional.of(back(kind));
                case Page.Main _, Page.Starter _, Page.Unreadable _, Page.Building _, Page.Playing _ ->
                        Optional.<Page>empty();
            };
            to.ifPresent(next -> setState(() -> {
                browsing = Optional.empty();
                page = next;
            }));
            return to.isPresent();
        }

        @Override
        public Widget build(BuildContext context) {
            if (page instanceof Page.Playing && playing.isPresent()) {
                return playing.get();
            }
            if (page instanceof Page.Building && editor.isPresent()) {
                return new Column(List.of(builder(editor.get())), Attributes.NONE.id(ROOT).classes("home-building"));
            }
            if (page instanceof Page.Collection && browsing.isPresent()) {
                return new Column(List.of(collection(browsing.get())), Attributes.NONE.id(ROOT).classes("home-building"));
            }
            var lines = switch (page) {
                case Page.Unreadable(var reason) -> unreadable(reason);
                case Page.Starter _ -> starter();
                case Page.Main _, Page.Playing _, Page.Building _, Page.Collection _ -> main();
                case Page.Decks _ -> decks();
                case Page.NewDeck(var kind) -> newDeck(kind);
                case Page.FreePlay _ -> freePlay();
            };
            if (page instanceof Page.Decks || page instanceof Page.NewDeck || page instanceof Page.FreePlay) {
                lines.add(CloseCross.of(CLOSE, this::back));
            }
            var panel = new Column(lines, Attributes.NONE.id(PANEL));
            return new Column(List.of(panel), Attributes.NONE.id(ROOT));
        }

        Page page() {
            return page;
        }

        HomeController home() {
            return home;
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
                var aside = home.setAside();
                note = aside.isEmpty() ? Optional.empty() : Optional.of(texts().get(Msg.PROFILE_SET_ASIDE, aside));
                page = new Page.Starter();
            } catch (ProfileStoreException e) {
                note = Optional.of(texts().get(Msg.PROFILE_NOT_SAVED, e.getMessage()));
            }
        }

        private List<Widget> starter() {
            var lines = new ArrayList<Widget>();
            lines.add(title(Msg.STARTER_TITLE));
            lines.add(new Text(texts().get(Msg.STARTER_PROMPT), Attributes.NONE.classes("home-label")));
            var choices = new ArrayList<Widget>();
            for (var starter : home.starters()) {
                choices.add(new Button(texts().get(Msg.STARTER_DECK, faction(starter.faction()), starter.name()),
                        () -> setState(() -> {
                            home.begin(starter);
                            page = new Page.Main();
                        })).withAttributes(Attributes.NONE.id(starterId(starter)).classes("home-starter")));
            }
            lines.add(new Column(choices, Attributes.NONE.classes("home-choices")));
            noteLine().ifPresent(lines::add);
            return lines;
        }

        private List<Widget> main() {
            var lines = new ArrayList<Widget>();
            lines.add(title(Msg.HOME_TITLE));
            var selected = home.selected();
            var play = home.play();
            if (selected.isEmpty()) {
                lines.add(new Text(texts().get(Msg.HOME_NO_DECK), Attributes.NONE.id(DECK).classes("home-label")));
            } else {
                var row = selected.get();
                lines.add(new Text(texts().get(Msg.HOME_DECK, row.deck().name(),
                        row.faction().map(this::faction).orElse("?")), Attributes.NONE.id(DECK).classes("home-label")));
                if (!row.playable()) {
                    lines.add(new Text(texts().get(Msg.HOME_UNPLAYABLE, status(row)),
                            Attributes.NONE.id(STATUS).classes("home-warning")));
                }
            }
            play.ifPresent(decks -> lines.add(new Text(texts().get(Msg.HOME_OPPONENT, decks.opponentName(),
                    faction(decks.opponent().leader().faction())), Attributes.NONE.classes("home-label"))));
            lines.add(new Column(List.of(
                    new Button(texts().get(Msg.HOME_PLAY), () -> setState(this::play))
                            .disabled(play.isEmpty())
                            .withAttributes(Attributes.NONE.id(PLAY).classes("primary", "home-wide")),
                    new Button(texts().get(Msg.HOME_DECKS), () -> setState(() -> page = new Page.Decks()))
                            .withAttributes(Attributes.NONE.id(DECKS).classes("home-wide")),
                    new Button(texts().get(Msg.HOME_COLLECTION), () -> setState(() -> {
                        browsing = Optional.of(new CollectionBrowser(home.catalogue(),
                                home.profile().orElseThrow().collection()));
                        page = new Page.Collection();
                    })).withAttributes(Attributes.NONE.id(COLLECTION).classes("home-wide")),
                    new Button(texts().get(Msg.HOME_FREE_PLAY), () -> setState(() -> page = new Page.FreePlay()))
                            .withAttributes(Attributes.NONE.id(FREE_PLAY).classes("home-wide"))),
                    Attributes.NONE.classes("home-choices")));
            lines.add(new Text(texts().get(Msg.MENU_LANGUAGE), Attributes.NONE.classes("home-label")));
            var languages = new ArrayList<Widget>();
            for (var language : Language.values()) {
                boolean current = language == settings.language();
                languages.add(new Button(language.endonym(), () -> setState(() -> language(language)))
                        .disabled(current)
                        .withAttributes(Attributes.NONE.id(languageId(language)).classes(current ? "primary" : "outlined")));
            }
            lines.add(new Row(languages, Attributes.NONE.classes("home-row")));
            lines.add(new Button(texts().get(Msg.MENU_EXIT), widget().exit())
                    .withAttributes(Attributes.NONE.id(EXIT).classes("home-wide", "home-exit")));
            problem().ifPresent(lines::add);
            return lines;
        }

        private void language(Language language) {
            settings = settings.withLanguage(language);
            widget().settings().save(settings);
        }

        private void play() {
            home.play().ifPresent(decks -> {
                page = new Page.Playing(decks);
                playing = Optional.of(widget().match().apply(new MatchStart(decks, this::leave)));
            });
        }

        /// Back from the match: its menu may have changed the language.
        private void leave() {
            if (!isMounted()) {
                return;
            }
            setState(() -> {
                playing = Optional.empty();
                page = new Page.Main();
                settings = widget().settings().load();
            });
        }

        private List<Widget> decks() {
            var lines = new ArrayList<Widget>();
            lines.add(title(Msg.DECKS_TITLE));
            var rows = new ArrayList<Widget>();
            for (var row : home.decks()) {
                rows.add(deckRow(row));
            }
            lines.add(new Scroll(rows, ScrollAxis.VERTICAL, Attributes.NONE.classes("home-decks")));
            lines.add(new Row(List.of(
                    new Button(texts().get(Msg.DECKS_NEW), () -> setState(() -> {
                        renaming = OptionalInt.empty();
                        page = new Page.NewDeck(DeckKind.COLLECTION);
                    })).withAttributes(Attributes.NONE.id(NEW_DECK).classes("primary")),
                    new Button(texts().get(Msg.DECKS_BACK), () -> setState(() -> {
                        renaming = OptionalInt.empty();
                        page = new Page.Main();
                    })).withAttributes(Attributes.NONE.id(BACK))),
                    Attributes.NONE.classes("home-row")));
            problem().ifPresent(lines::add);
            return lines;
        }

        private Widget deckRow(DeckRow row) {
            int index = row.index();
            var parts = new ArrayList<Widget>();
            if (renaming.equals(OptionalInt.of(index))) {
                parts.add(new Row(List.of(
                        new TextInput(typed, value -> typed = value).maxLength(SavedDeck.MAX_NAME)
                                .withAttributes(Attributes.NONE.id(deckId(index, "name")).classes("home-name-input")),
                        new Button(texts().get(Msg.DECKS_SAVE), () -> setState(() -> {
                            if (home.rename(index, typed)) {
                                renaming = OptionalInt.empty();
                            }
                        })).withAttributes(Attributes.NONE.id(deckId(index, "save")).classes("primary")),
                        new Button(texts().get(Msg.DECKS_CANCEL), () -> setState(() -> renaming = OptionalInt.empty()))
                                .withAttributes(Attributes.NONE.id(deckId(index, "cancel")))),
                        Attributes.NONE.classes("home-row")));
            } else {
                parts.add(new Text(row.deck().name(), Attributes.NONE.id(deckId(index, "title")).classes("home-deck-name")));
            }
            row.summary().ifPresent(summary -> parts.add(new Text(texts().get(Msg.DECKS_SUMMARY,
                    row.faction().map(this::faction).orElse("?"), summary.cards(), summary.provisions(), summary.limit()),
                    Attributes.NONE.classes("home-label"))));
            parts.add(new Text(status(row), Attributes.NONE.id(deckId(index, "status"))
                    .classes(row.playable() ? "home-good" : "home-warning")));
            parts.add(new Row(List.of(
                    new Button(texts().get(row.selected() ? Msg.DECKS_SELECTED : Msg.DECKS_SELECT),
                            () -> setState(() -> home.select(index)))
                            .disabled(row.selected())
                            .withAttributes(Attributes.NONE.id(deckId(index, "select"))
                                    .classes(row.selected() ? "primary" : "outlined")),
                    new Button(texts().get(Msg.DECKS_EDIT), () -> setState(() -> open(home.edit(index))))
                            .disabled(row.opened().isEmpty())
                            .withAttributes(Attributes.NONE.id(deckId(index, "edit")).classes("outlined")),
                    new Button(texts().get(Msg.DECKS_RENAME), () -> setState(() -> {
                        renaming = OptionalInt.of(index);
                        typed = row.deck().name();
                    })).withAttributes(Attributes.NONE.id(deckId(index, "rename")).classes("outlined")),
                    new Button(texts().get(Msg.DECKS_COPY), () -> setState(() ->
                            home.copy(index, texts().get(Msg.DECK_COPY_NAME, row.deck().name()))))
                            .withAttributes(Attributes.NONE.id(deckId(index, "copy")).classes("outlined")),
                    new Button(texts().get(Msg.DECKS_DELETE), () -> setState(() -> {
                        renaming = OptionalInt.empty();
                        home.delete(index);
                    })).disabled(!home.deletable())
                            .withAttributes(Attributes.NONE.id(deckId(index, "delete")).classes("outlined"))),
                    Attributes.NONE.classes("home-row")));
            return new Column(parts, Attributes.NONE.id(deckId(index, "row"))
                    .classes(row.selected() ? "home-deck-selected" : "home-deck"));
        }

        /// The leaders of every faction a deck of `kind` can be built for; choosing one opens the
        /// builder.
        private List<Widget> newDeck(DeckKind kind) {
            var lines = new ArrayList<Widget>();
            lines.add(title(Msg.BUILDER_CHOOSE_LEADER));
            var builder = home.builder(kind);
            for (var faction : builder.factions()) {
                lines.add(new Text(faction(faction), Attributes.NONE.classes("home-label")));
                var leaders = new ArrayList<Widget>();
                for (var leader : builder.leaders(faction)) {
                    leaders.add(new Button(name(leader.id()), () -> setState(() -> open(Optional.of(
                            home.create(kind, texts().get(Msg.DECK_NEW_NAME, faction(faction)), leader)))))
                            .withAttributes(Attributes.NONE.id(leaderId(leader.id())).classes("outlined")));
                }
                lines.add(new Row(leaders, Attributes.NONE.classes("home-leaders")));
            }
            lines.add(new Button(texts().get(Msg.DECKS_BACK), () -> setState(() -> page = back(kind)))
                    .withAttributes(Attributes.NONE.id(BACK)));
            return lines;
        }

        /// The page a deck of `kind` was chosen from.
        private static Page back(DeckKind kind) {
            return switch (kind) {
                case COLLECTION -> new Page.Decks();
                case FREE_PLAY -> new Page.FreePlay();
            };
        }

        /// Opens `found` in the builder.
        private void open(Optional<DeckEditor> found) {
            found.ifPresent(opened -> {
                editor = Optional.of(opened);
                nameProblem = false;
                page = new Page.Building();
            });
        }

        private Widget builder(DeckEditor opened) {
            IntFunction<String> names = this::name;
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
                        if (home.keep(opened)) {
                            closeBuilder();
                        } else {
                            nameProblem = true;
                        }
                    }),
                    () -> setState(this::closeBuilder));
            return DeckBuilderView.of(opened, texts(), names, this::portrait, widget().inks(), actions, nameProblem);
        }

        private void closeBuilder() {
            page = back(editor.map(DeckEditor::kind).orElse(DeckKind.COLLECTION));
            editor = Optional.empty();
            nameProblem = false;
        }

        private Widget collection(CollectionBrowser browser) {
            IntFunction<String> names = this::name;
            var actions = new CollectionView.Actions(
                    query -> setState(() -> browser.query(query)),
                    typed -> setState(() -> browser.search(typed)),
                    index -> setState(() -> browser.page(index, names)),
                    () -> setState(() -> {
                        browsing = Optional.empty();
                        page = new Page.Main();
                    }));
            return CollectionView.of(browser, texts(), names, this::portrait, widget().inks(), actions);
        }

        /// Free play (ADR 0078): both decks, the AI and the seed, Play; the free-play decks with New,
        /// Edit and Delete.
        private List<Widget> freePlay() {
            var lines = new ArrayList<Widget>();
            lines.add(title(Msg.FREE_TITLE));
            lines.add(new Text(texts().get(Msg.FREE_PROMPT), Attributes.NONE.classes("home-label")));
            var choices = home.freePlayChoices();
            yours = Math.clamp(yours, 0, choices.size() - 1);
            if (theirs < 0 || theirs >= choices.size()) {
                theirs = defaultOpponent(choices, choices.get(yours).faction());
            }
            lines.add(new Text(texts().get(Msg.FREE_YOURS), Attributes.NONE.classes("home-label")));
            lines.add(choiceRow("yours", choices, yours, index -> yours = index));
            lines.add(new Text(texts().get(Msg.FREE_OPPONENT), Attributes.NONE.classes("home-label")));
            lines.add(choiceRow("theirs", choices, theirs, index -> theirs = index));
            lines.add(new Text(texts().get(Msg.FREE_AI), Attributes.NONE.classes("home-label")));
            var tiers = new ArrayList<Widget>();
            for (var option : Tier.values()) {
                boolean on = option == tier;
                tiers.add(new Button(texts().get(option == Tier.RANDOM ? Msg.FREE_AI_RANDOM : Msg.FREE_AI_LOOKAHEAD),
                        () -> setState(() -> tier = option)).disabled(on)
                        .withAttributes(Attributes.NONE.id(tierId(option)).classes(on ? "primary" : "outlined")));
            }
            lines.add(new Row(tiers, Attributes.NONE.classes("home-row")));
            lines.add(new Row(List.of(
                    new Text(texts().get(Msg.FREE_SEED), Attributes.NONE.classes("home-label")),
                    new TextInput(seed, typed -> seed = typed).filter(TextFilter.DIGITS).maxLength(18)
                            .placeholder(texts().get(Msg.FREE_SEED_HINT))
                            .withAttributes(Attributes.NONE.id(FREE_SEED).classes("home-seed"))),
                    Attributes.NONE.classes("home-row")));
            lines.add(new Button(texts().get(Msg.FREE_PLAY), () -> setState(() -> freePlay(choices)))
                    .withAttributes(Attributes.NONE.id(FREE_START).classes("primary", "home-wide")));
            lines.add(new Text(texts().get(Msg.FREE_DECKS), Attributes.NONE.classes("home-label")));
            var rows = new ArrayList<Widget>();
            for (var row : home.decks(DeckKind.FREE_PLAY)) {
                rows.add(freePlayRow(row));
            }
            if (rows.isEmpty()) {
                rows.add(new Text(texts().get(Msg.FREE_NO_DECKS), Attributes.NONE.classes("home-note")));
            }
            lines.add(new Scroll(rows, ScrollAxis.VERTICAL, Attributes.NONE.classes("home-free-decks")));
            lines.add(new Row(List.of(
                    new Button(texts().get(Msg.FREE_NEW_DECK), () -> setState(() ->
                            page = new Page.NewDeck(DeckKind.FREE_PLAY)))
                            .withAttributes(Attributes.NONE.id(FREE_NEW_DECK)),
                    new Button(texts().get(Msg.DECKS_BACK), () -> setState(() -> page = new Page.Main()))
                            .withAttributes(Attributes.NONE.id(BACK))),
                    Attributes.NONE.classes("home-row")));
            problem().ifPresent(lines::add);
            return lines;
        }

        /// The first choice of another faction than `faction`, else the first.
        private static int defaultOpponent(List<DeckChoice> choices, Faction faction) {
            for (int i = 0; i < choices.size(); i++) {
                if (choices.get(i).faction() != faction) {
                    return i;
                }
            }
            return 0;
        }

        private Widget choiceRow(String side, List<DeckChoice> choices, int chosen, IntConsumer choose) {
            var buttons = new ArrayList<Widget>();
            for (int i = 0; i < choices.size(); i++) {
                int index = i;
                var choice = choices.get(i);
                boolean on = i == chosen;
                buttons.add(new Button(texts().get(Msg.FREE_CHOICE, choice.name(), faction(choice.faction()),
                        texts().get(switch (choice.origin()) {
                            case STARTER -> Msg.FREE_FROM_STARTER;
                            case FREE_PLAY -> Msg.FREE_FROM_FREE_PLAY;
                            case COLLECTION -> Msg.FREE_FROM_COLLECTION;
                        })),
                        () -> setState(() -> choose.accept(index))).disabled(on)
                        .withAttributes(Attributes.NONE.id(choiceId(side, i)).classes(on ? "primary" : "outlined")));
            }
            return new Row(buttons, Attributes.NONE.classes("home-leaders"));
        }

        private Widget freePlayRow(DeckRow row) {
            int index = row.index();
            return new Column(List.of(
                    new Text(row.deck().name(), Attributes.NONE.id(freeDeckId(index, "title")).classes("home-deck-name")),
                    new Text(status(row), Attributes.NONE.id(freeDeckId(index, "status"))
                            .classes(row.playable() ? "home-good" : "home-warning")),
                    new Row(List.of(
                            new Button(texts().get(Msg.DECKS_EDIT), () -> setState(() ->
                                    open(home.edit(DeckKind.FREE_PLAY, index))))
                                    .disabled(row.opened().isEmpty())
                                    .withAttributes(Attributes.NONE.id(freeDeckId(index, "edit")).classes("outlined")),
                            new Button(texts().get(Msg.DECKS_DELETE), () -> setState(() -> {
                                home.delete(DeckKind.FREE_PLAY, index);
                                theirs = -1;
                            })).withAttributes(Attributes.NONE.id(freeDeckId(index, "delete")).classes("outlined"))),
                            Attributes.NONE.classes("home-row"))),
                    Attributes.NONE.id(freeDeckId(index, "row")).classes("home-deck"));
        }

        /// Starts free play's match with the chosen decks, AI and seed.
        private void freePlay(List<DeckChoice> choices) {
            var mine = choices.get(yours);
            var other = choices.get(theirs);
            var decks = new MatchDecks(mine.deck(), mine.name(), other.deck(), other.name());
            var chosen = seed.isBlank() ? OptionalLong.empty() : OptionalLong.of(Long.parseLong(seed.strip()));
            page = new Page.Playing(decks);
            playing = Optional.of(widget().match().apply(new MatchStart(decks, this::leave, Optional.of(tier), chosen)));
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

        private Widget title(Msg key) {
            return new Text(texts().get(key), Attributes.NONE.classes("home-title"));
        }

        private Optional<Widget> noteLine() {
            return note.map(text -> new Text(text, Attributes.NONE.id(NOTE).classes("home-note")));
        }

        private Optional<Widget> problem() {
            return home.problem().map(reason -> new Text(texts().get(Msg.PROFILE_NOT_SAVED, reason),
                    Attributes.NONE.id(NOTE).classes("home-warning")));
        }
    }
}
