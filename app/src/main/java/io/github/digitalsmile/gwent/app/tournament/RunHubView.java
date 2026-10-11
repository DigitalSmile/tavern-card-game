package io.github.digitalsmile.gwent.app.tournament;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.character.AvatarSet;
import io.github.digitalsmile.gwent.app.character.AvatarView;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.tournament.bracket.Fixture;
import io.github.digitalsmile.gwent.tournament.bracket.League;
import io.github.digitalsmile.gwent.tournament.bracket.Played;
import io.github.digitalsmile.gwent.tournament.control.Cup;
import io.github.digitalsmile.gwent.tournament.cup.BracketKind;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.gwent.tournament.lineup.DossierDecks.Notes;
import io.github.digitalsmile.gwent.tournament.play.PlayedSeries;
import io.github.digitalsmile.gwent.tournament.run.PlayerSeries;
import io.github.digitalsmile.gwent.tournament.run.Run;
import io.github.digitalsmile.gwent.tournament.series.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

/// The Run hub (game-flow 7.3, ADR 0169), shown between Series: the Cup's Bracket or league table, the
/// Run's Score, and what comes next: the player's Series with the Character they meet (its avatar, Tier
/// and open Lineup), the other Series being played, or the Cup's result. Save and exit leaves it.
public final class RunHubView {

    public static final String TITLE = "hub-title";
    public static final String SCORE = "hub-score";
    public static final String NEXT = "hub-next";
    public static final String PLAY = "hub-play";
    public static final String WAITING = "hub-waiting";
    /// The note that the Character met next is still building its deck (ADR 0187).
    public static final String BUILDING = "hub-building";
    public static final String OUT = "hub-out";
    public static final String RESULT = "hub-result";
    public static final String SAVE_EXIT = "hub-save-exit";
    public static final String AVATAR = "hub-avatar";
    /// What the next opponent's Dossier holds (ADR 0178): its Matches, the deck it saw last, the Lineup's records.
    public static final String DOSSIER = "hub-dossier";
    public static final String LAST_DECK = "hub-last-deck";
    public static final String RECORDS = "hub-records";
    /// The next opponent's lines without an avatar: a column of its own height (flow.css).
    static final String NEXT_CLASS = "hub-next";
    /// A knockout's rounds side by side, and each round's column (flow.css).
    static final String BRACKET_CLASS = "hub-bracket";
    static final String ROUND_CLASS = "hub-round";

    private RunHubView() {
    }

    /// What the hub's buttons do.
    ///
    /// @param play     opens the player's Series
    /// @param result   shows the Cup's result
    /// @param saveExit leaves for the main menu, the Run kept
    /// @param watch    opens a Characters' Series to watch (ADR 0179)
    /// @param edit     opens a deck of the player's Modern Lineup in the deck builder, by its id (ADR 0186)
    public record Actions(Runnable play, Runnable result, Runnable saveExit, Consumer<Fixture> watch,
                          Consumer<String> edit) {

        /// A Classic hub's actions: no deck to edit.
        public Actions(Runnable play, Runnable result, Runnable saveExit, Consumer<Fixture> watch) {
            this(play, result, saveExit, watch, _ -> {
            });
        }
    }

    /// The Pot's line (ADR 0186).
    public static final String POT = "hub-pot";

    /// The id of the line of the Lineup's deck `id`; its Edit button adds `-edit`.
    public static String deckId(String id) {
        return "hub-deck-" + id;
    }

    /// The id of the line of the Characters' Series `fixture` to watch; its button adds `-play`.
    public static String watchId(Fixture fixture) {
        return "hub-watch-" + fixture.round() + "-" + fixture.slot();
    }

    /// The id of the line of `fixture`.
    public static String fixtureId(Fixture fixture) {
        return "hub-fixture-" + fixture.round() + "-" + fixture.slot();
    }

    /// The id of the table's line `place` (from 1).
    public static String rowId(int place) {
        return "hub-row-" + place;
    }

    /// The id of a Modern Run's Collection line (ADR 0184).
    public static final String COLLECTION = "hub-collection";

    /// The hub of `run` in `cup`, the player's Series `mine` when one is due, with what the Character's Dossier
    /// holds (`notes`), and the Characters' Series played so far to watch (`watched`, the latest last).
    public static List<Widget> of(Run run, Cup cup, Optional<Fixture> mine, Optional<Notes> notes,
                                  Map<Fixture, PlayedSeries> watched, Texts texts, AvatarSet avatars, Actions actions) {
        return of(run, cup, mine, notes, watched, texts, avatars, List.of(), false, String::valueOf, actions);
    }

    /// Like the hub above, a Modern Run's with the Pot, the player's Lineup and its decks `flagged` (ADR 0186),
    /// the cards named by `names`; the Series cannot begin while a deck is flagged, nor while the Character met
    /// next is still `building` its decks (ADR 0187).
    public static List<Widget> of(Run run, Cup cup, Optional<Fixture> mine, Optional<Notes> notes,
                                  Map<Fixture, PlayedSeries> watched, Texts texts, AvatarSet avatars,
                                  List<String> flagged, boolean building, IntFunction<String> names, Actions actions) {
        var code = texts.language().code();
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts.get(Msg.HUB_TITLE, TournamentTexts.name(cup.rules(), texts), run.finished().size() + 1),
                Attributes.NONE.id(TITLE).classes("home-title")));
        lines.add(new Text(TournamentTexts.rules(cup.rules(), texts), Attributes.NONE.classes("home-note")));
        lines.add(new Text(texts.get(Msg.HUB_SCORE, run.score()), Attributes.NONE.id(SCORE).classes("home-label")));
        collection(run, texts).ifPresent(lines::add);
        lines.addAll(modern(run, flagged, texts, names, actions));
        lines.addAll(bracket(cup, texts));
        if (!watched.isEmpty()) {
            lines.addAll(watchable(watched, texts, actions.watch()));
        }
        if (mine.isPresent()) {
            var opponent = PlayerSeries.opponent(mine.get());
            var decks = CharacterLineups.standard().of(opponent, cup.rules().format().lineup()).decks().stream()
                    .map(deck -> deck.name(code)).collect(Collectors.joining(", "));
            var next = new ArrayList<Widget>();
            next.add(new Text(texts.get(Msg.HUB_NEXT, opponent.name().in(code), opponent.tier().number(), decks),
                    Attributes.NONE.id(NEXT).classes("home-deck-name")));
            notes.ifPresent(found -> next.addAll(dossier(opponent.name().in(code), found, texts)));
            if (building) {
                next.add(new Text(texts.get(Msg.HUB_BUILDING, opponent.name().in(code)),
                        Attributes.NONE.id(BUILDING).classes("home-note")));
            }
            next.add(new Button(texts.get(Msg.HUB_PLAY), actions.play()).disabled(!flagged.isEmpty() || building)
                    .withAttributes(Attributes.NONE.id(PLAY).classes("primary")));
            var avatar = avatars.of(opponent);
            lines.add(avatar.isEmpty() ? new Column(next, Attributes.NONE.classes(NEXT_CLASS))
                    : new Row(List.of(AvatarView.of(avatar.get(), opponent.name().in(code), AVATAR, "home-avatar"),
                    new Column(next, Attributes.NONE.classes("home-character"))), Attributes.NONE.classes("home-avatar-row")));
        } else if (cup.over()) {
            lines.add(new Button(texts.get(Msg.HUB_RESULT), actions.result())
                    .withAttributes(Attributes.NONE.id(RESULT).classes("primary")));
        } else {
            if (out(cup)) {
                lines.add(new Text(texts.get(Msg.HUB_OUT), Attributes.NONE.id(OUT).classes("home-note")));
            }
            lines.add(new Text(texts.get(Msg.HUB_WAITING, cup.bracket().played().size(), total(cup)),
                    Attributes.NONE.id(WAITING).classes("home-note")));
        }
        lines.add(new Button(texts.get(Msg.HUB_SAVE_EXIT), actions.saveExit())
                .withAttributes(Attributes.NONE.id(SAVE_EXIT).classes("outlined")));
        return lines;
    }

    /// The next opponent's Dossier (game-flow 7.3: "the next opponent with Tier, Dossier and last known deck").
    static List<Widget> dossier(String name, Notes notes, Texts texts) {
        var code = texts.language().code();
        var lines = new ArrayList<Widget>();
        if (notes.matches() == 0) {
            lines.add(new Text(texts.get(Msg.HUB_DOSSIER_NONE, name), Attributes.NONE.id(DOSSIER).classes("home-note")));
            return lines;
        }
        lines.add(new Text(texts.get(Msg.HUB_DOSSIER, name, notes.matches()), Attributes.NONE.id(DOSSIER)
                .classes("home-note")));
        if (notes.last().isPresent()) {
            var last = notes.known().map(deck -> texts.get(Msg.HUB_LAST_DECK, deck.name(code)))
                    .orElse(texts.get(Msg.HUB_LAST_OWN));
            lines.add(new Text(last, Attributes.NONE.id(LAST_DECK).classes("home-note")));
        }
        if (!notes.lineup().isEmpty()) {
            var records = notes.lineup().stream().map(seen -> texts.get(Msg.HUB_RECORD, seen.deck().name(code),
                    seen.record().wins(), seen.record().matches())).collect(Collectors.joining(", "));
            lines.add(new Text(texts.get(Msg.HUB_RECORDS, records), Attributes.NONE.id(RECORDS).classes("home-note")));
        }
        return lines;
    }

    /// The Characters' Series played, the latest first, each with its result and Watch.
    static List<Widget> watchable(Map<Fixture, PlayedSeries> watched, Texts texts, Consumer<Fixture> watch) {
        var rows = new ArrayList<Widget>();
        new ArrayList<>(watched.entrySet()).reversed().forEach(entry -> {
            var fixture = entry.getKey();
            var series = entry.getValue().series();
            var line = texts.get(Msg.HUB_WATCH_LINE, TournamentTexts.name(fixture.a(), texts), series.wins(Side.A),
                    series.wins(Side.B), TournamentTexts.name(fixture.b(), texts));
            rows.add(new Row(List.of(
                    new Text(line, Attributes.NONE.id(watchId(fixture)).classes("home-note")),
                    new Button(texts.get(Msg.WATCH_PLAY), () -> watch.accept(fixture))
                            .withAttributes(Attributes.NONE.id(watchId(fixture) + "-play").classes("outlined"))),
                    Attributes.NONE.classes("home-row")));
        });
        return List.of(new Text(texts.get(Msg.HUB_WATCH), Attributes.NONE.classes("home-label")),
                new Scroll(rows, ScrollAxis.VERTICAL, Attributes.NONE.classes("home-runs")));
    }

    /// Whether the player has lost a Series of a knockout.
    static boolean out(Cup cup) {
        return cup.rules().bracket() == BracketKind.KNOCKOUT && cup.bracket().played().stream()
                .anyMatch(done -> done.fixture().has(Entrant.PLAYER)
                        && !done.fixture().entrant(done.outcome().winner()).equals(Entrant.PLAYER));
    }

    /// The Series the whole Cup plays.
    static int total(Cup cup) {
        int field = cup.rules().field();
        return cup.rules().bracket() == BracketKind.KNOCKOUT ? field - 1 : field * (field - 1) / 2;
    }

    private static List<Widget> bracket(Cup cup, Texts texts) {
        var lines = new ArrayList<Widget>();
        if (cup.bracket() instanceof League league) {
            var table = league.table();
            for (int i = 0; i < table.size(); i++) {
                var row = table.get(i);
                lines.add(new Text(texts.get(Msg.HUB_TABLE_ROW, i + 1, TournamentTexts.name(row.entrant(), texts),
                        row.series(), row.difference(), row.points()), Attributes.NONE.id(rowId(i + 1))
                        .classes(row.entrant().equals(Entrant.PLAYER) ? "home-label" : "home-note")));
            }
            return lines;
        }
        // A knockout's rounds side by side, so a field of sixteen fits a small window.
        var rounds = new ArrayList<Widget>();
        var column = new ArrayList<Widget>();
        int round = -1;
        for (var fixture : cup.bracket().fixtures()) {
            if (fixture.round() != round) {
                if (!column.isEmpty()) {
                    rounds.add(new Column(column, Attributes.NONE.classes(ROUND_CLASS)));
                    column = new ArrayList<>();
                }
                round = fixture.round();
                column.add(new Text(texts.get(Msg.HUB_ROUND, round + 1), Attributes.NONE.classes("home-label")));
            }
            var a = TournamentTexts.name(fixture.a(), texts);
            var b = TournamentTexts.name(fixture.b(), texts);
            var played = cup.bracket().played().stream().filter(done -> done.fixture().equals(fixture))
                    .map(Played::outcome).findFirst();
            var line = played.map(outcome -> texts.get(Msg.HUB_FIXTURE_PLAYED, a, b, outcome.winsA(), outcome.winsB()))
                    .orElse(texts.get(Msg.HUB_FIXTURE, a, b));
            column.add(new Text(line, Attributes.NONE.id(fixtureId(fixture)).classes(fixture.has(Entrant.PLAYER)
                    ? "home-label" : "home-note")));
        }
        rounds.add(new Column(column, Attributes.NONE.classes(ROUND_CLASS)));
        lines.add(new Row(rounds, Attributes.NONE.classes(BRACKET_CLASS)));
        return lines;
    }

    /// A Modern Run's line (ADR 0184): the player's Collection, its Bound and Unbound cards, and their
    /// allowance with what they have gained in the Cup so far; none in Classic.
    static Optional<Widget> collection(Run run, Texts texts) {
        return run.holdings().map(holdings -> {
            var collection = holdings.player().collection();
            return new Text(texts.get(Msg.HUB_COLLECTION, collection.all().size(), collection.bound().size(),
                    collection.unbound().size(), run.allowance(Entrant.PLAYER).orElseThrow()),
                    Attributes.NONE.id(COLLECTION).classes("home-note"));
        });
    }

    /// A Modern Cup's lines: the Pot, and the player's Lineup with Edit between Series, a deck that lost cards
    /// marked; none in Classic.
    static List<Widget> modern(Run run, List<String> flagged, Texts texts, IntFunction<String> names, Actions actions) {
        var current = run.current();
        if (run.holdings().isEmpty() || current.isEmpty()) {
            return List.of();
        }
        var lines = new ArrayList<Widget>();
        current.get().stakes().filter(stakes -> stakes.rules().on()).ifPresent(stakes -> {
            var pot = stakes.pot();
            var paid = Optional.ofNullable(pot.paid().get(Entrant.PLAYER.id()));
            lines.add(new Text(paid.map(stake -> texts.get(Msg.HUB_POT, pot.cards().size(), TournamentTexts.stake(stake, names)))
                    .orElse(texts.get(Msg.HUB_POT_NONE, pot.cards().size())), Attributes.NONE.id(POT).classes("home-note")));
        });
        boolean between = current.get().series().isEmpty();
        var code = texts.language().code();
        for (var deck : current.get().lineup().decks()) {
            boolean lost = flagged.contains(deck.id());
            lines.add(new Row(List.of(
                    new Text(texts.get(lost ? Msg.HUB_DECK_FLAGGED : Msg.HUB_DECK, deck.name(code)),
                            Attributes.NONE.id(deckId(deck.id())).classes(lost ? "home-warning" : "home-note")),
                    new Button(texts.get(Msg.HUB_EDIT_DECK), () -> actions.edit().accept(deck.id())).disabled(!between)
                            .withAttributes(Attributes.NONE.id(deckId(deck.id()) + "-edit").classes("outlined"))),
                    Attributes.NONE.classes("home-row")));
        }
        return lines;
    }
}
