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
import dev.goldberry.widgets.form.textinput.TextInput;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.deck.DeckBuilderView;
import io.github.digitalsmile.gwent.app.deck.DeckEditor;
import io.github.digitalsmile.gwent.app.deck.DeckTexts;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.inspect.Inspector;
import io.github.digitalsmile.gwent.app.match.screen.InspectView;
import io.github.digitalsmile.gwent.app.match.screen.LabelInks;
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
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/// The main menu (M7 slice 2, ADR 0076): where the game opens. A new player chooses a starter deck
/// first; then the menu shows the selected deck, whether it can be played and against whom, Play,
/// the deck list and the languages. The deck list selects, renames, copies and deletes decks, and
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
public record HomeScreen(Supplier<HomeController> controller, SettingsStore settings,
                         Function<Language, CardNames> cardNames, Function<MatchStart, Widget> match, CardFaces faces,
                         LabelInks inks)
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
    public static final String NEW_DECK = "decks-new";
    /// Portraits kept for the builder's grid: a few pages' worth.
    static final int PORTRAITS = 4 * DeckEditor.PAGE;

    public HomeScreen {
        Objects.requireNonNull(controller, "controller");
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(cardNames, "cardNames");
        Objects.requireNonNull(match, "match");
        Objects.requireNonNull(faces, "faces");
        Objects.requireNonNull(inks, "inks");
    }

    /// A match to show, and how to come back from it.
    ///
    /// @param decks the decks it is played with
    /// @param leave goes back to the main menu
    public record MatchStart(MatchDecks decks, Runnable leave) {
        public MatchStart {
            Objects.requireNonNull(decks, "decks");
            Objects.requireNonNull(leave, "leave");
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

        @Override
        protected void initState() {
            home = widget().controller().get();
            settings = widget().settings().load();
            page = home.open();
        }

        @Override
        public Widget build(BuildContext context) {
            if (page instanceof Page.Playing && playing.isPresent()) {
                return playing.get();
            }
            if (page instanceof Page.Building && editor.isPresent()) {
                return new Column(List.of(builder(editor.get())), Attributes.NONE.id(ROOT).classes("home-building"));
            }
            var lines = switch (page) {
                case Page.Unreadable(var reason) -> unreadable(reason);
                case Page.Starter _ -> starter();
                case Page.Main _, Page.Playing _, Page.Building _ -> main();
                case Page.Decks _ -> decks();
                case Page.NewDeck _ -> newDeck();
            };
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
                            .withAttributes(Attributes.NONE.id(DECKS).classes("home-wide"))),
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
                        page = new Page.NewDeck();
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

        /// The leaders of every faction a deck can be built for; choosing one opens the builder.
        private List<Widget> newDeck() {
            var lines = new ArrayList<Widget>();
            lines.add(title(Msg.BUILDER_CHOOSE_LEADER));
            var builder = home.builder();
            for (var faction : builder.factions()) {
                lines.add(new Text(faction(faction), Attributes.NONE.classes("home-label")));
                var leaders = new ArrayList<Widget>();
                for (var leader : builder.leaders(faction)) {
                    leaders.add(new Button(name(leader.id()), () -> setState(() -> open(Optional.of(
                            home.create(texts().get(Msg.DECK_NEW_NAME, faction(faction)), leader)))))
                            .withAttributes(Attributes.NONE.id(leaderId(leader.id())).classes("outlined")));
                }
                lines.add(new Row(leaders, Attributes.NONE.classes("home-leaders")));
            }
            lines.add(new Button(texts().get(Msg.DECKS_BACK), () -> setState(() -> page = new Page.Decks()))
                    .withAttributes(Attributes.NONE.id(BACK)));
            return lines;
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
            editor = Optional.empty();
            nameProblem = false;
            page = new Page.Decks();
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
