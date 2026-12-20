package io.github.digitalsmile.tavern.app.flow.page;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.flow.Flow;
import io.github.digitalsmile.tavern.app.flow.FlowIds;
import io.github.digitalsmile.tavern.app.i18n.HomeMsg;
import io.github.digitalsmile.tavern.app.i18n.RecordsMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.tournament.FinishedRunsView;
import io.github.digitalsmile.tavern.app.tournament.TournamentTexts;
import io.github.digitalsmile.tavern.app.widget.Css;
import io.github.digitalsmile.tavern.app.widget.Ui;
import io.github.digitalsmile.tavern.json.Words;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.save.SavedGame;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.tournament.run.Run;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// Load (ADR 0102, ADR 0170): the saved games, the Tournament's Run and the unfinished Random game, each with
/// Resume and Delete; and the Record (ADR 0100), with the ladders, the finished Runs and the Characters'
/// Dossiers.
public final class LoadPage extends Page {

    /// How the Saves tab says when a game was kept.
    static final DateTimeFormatter SAVED = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT);

    private final TournamentPages tournament;
    private final RandomGamePage random;

    /// The page on `host`; a Run resumes in `tournament`'s pages, a Random game as `random`'s does.
    public LoadPage(PageHost host, TournamentPages tournament, RandomGamePage random) {
        super(host);
        this.tournament = Objects.requireNonNull(tournament, "tournament");
        this.random = Objects.requireNonNull(random, "random");
    }

    /// Saved games, none kept yet, and the Record.
    public List<Widget> lines() {
        var lines = new ArrayList<Widget>();
        lines.add(title(HomeMsg.HOME_LOAD));
        lines.add(Ui.label(texts().get(HomeMsg.LOAD_SAVES)));
        lines.addAll(saves());
        lines.add(Ui.label(texts().get(HomeMsg.LOAD_RECORDS)));
        lines.addAll(records());
        lines.add(backButton());
        return lines;
    }

    /// The saved games: the Tournament's Run (ADR 0169) and the unfinished Random game (ADR 0102), each
    /// with Resume and Delete; a note when there is none.
    private List<Widget> saves() {
        var lines = new ArrayList<Widget>();
        var run = tournament.open() ? Optional.<Run>empty() : flow().run();
        run.ifPresent(found -> lines.addAll(savedRun(found)));
        var save = flow().save();
        if (save.isEmpty()) {
            if (run.isEmpty()) {
                lines.add(Ui.note(texts().get(HomeMsg.LOAD_NO_SAVES), FlowIds.SAVES));
            }
            flow().broken().ifPresent(reason -> lines.add(Ui.warning(texts().get(HomeMsg.LOAD_SAVE_BROKEN, reason),
                    FlowIds.BROKEN_SAVE)));
            return lines;
        }
        lines.addAll(savedRandomGame(save.get()));
        return lines;
    }

    /// The Run under way: where it stands, Resume (inside its Match, at the hub, or at the next Cup's
    /// setup) and Delete (given up, nothing booked).
    private List<Widget> savedRun(Run run) {
        boolean modern = run.mode() == Mode.MODERN;
        var line = run.current().map(current -> texts().get(modern ? HomeMsg.LOAD_RUN_MODERN : HomeMsg.LOAD_RUN,
                        TournamentTexts.name(current.cup().rules(), texts()), run.finished().size() + 1, run.score()))
                .orElse(texts().get(modern ? HomeMsg.LOAD_RUN_BETWEEN_MODERN : HomeMsg.LOAD_RUN_BETWEEN,
                        run.finished().size(), run.score()));
        return List.of(
                new Text(line, Attributes.NONE.id(FlowIds.SAVED_RUN).classes(Css.HOME_DECK_NAME)),
                Ui.row(List.of(
                        Ui.primary(texts().get(HomeMsg.LOAD_RESUME), () -> setState(() -> tournament.resume(run)),
                                FlowIds.RESUME_RUN),
                        Ui.outlined(texts().get(HomeMsg.LOAD_DELETE), () -> setState(flow()::giveUpRun),
                                FlowIds.DELETE_RUN))));
    }

    /// The unfinished Random game with Resume and Delete (ADR 0102).
    private List<Widget> savedRandomGame(SavedGame game) {
        var code = settings().language().code();
        var opponent = Roster.standard().find(game.opponent()).map(found -> found.name().in(code))
                .orElse(game.opponent());
        var deck = DeckPool.standard().find(game.deck()).map(found -> found.name(code)).orElse(game.deck());
        var when = SAVED.withLocale(settings().language().locale()).format(game.saved().atZone(ZoneId.systemDefault()));
        return List.of(
                new Text(texts().get(game.mode() == Mode.MODERN ? HomeMsg.LOAD_SAVE_MODERN : HomeMsg.LOAD_SAVE,
                        opponent, deck, when), Attributes.NONE.id(FlowIds.SAVES).classes(Css.HOME_DECK_NAME)),
                Ui.row(List.of(
                        Ui.primary(texts().get(HomeMsg.LOAD_RESUME), () -> setState(() -> flow().resume()
                                .ifPresent(start -> random.start(start, new Flow.Load()))), FlowIds.RESUME),
                        Ui.outlined(texts().get(HomeMsg.LOAD_DELETE), () -> setState(flow()::deleteSave),
                                FlowIds.DELETE_SAVE))));
    }

    /// The Record (ADR 0100): each Mode's ladder with its Rating, Classic per faction, the finished Runs
    /// (ADR 0173), and every Character's Dossier with a button that forgets it.
    private List<Widget> records() {
        var record = flow().record();
        var ladders = record.ladders();
        var lines = new ArrayList<Widget>();
        if (ladders.modes().isEmpty() && record.dossiers().isEmpty() && record.runs().isEmpty()) {
            lines.add(Ui.note(texts().get(HomeMsg.LOAD_NO_RECORDS), FlowIds.RECORDS));
            return lines;
        }
        for (var mode : Mode.values()) {
            var standing = ladders.of(mode);
            if (standing.matches() == 0) {
                continue;
            }
            var rating = ladders.rating(mode);
            var ladder = mode == Mode.CLASSIC ? RecordsMsg.RECORDS_CLASSIC : RecordsMsg.RECORDS_MODERN;
            lines.add(new Text(texts().get(ladder, standing.score(), standing.matches(), standing.wins(), rating.elo(),
                    rating.band().number()), Attributes.NONE.id(FlowIds.ladderId(mode)).classes(Css.HOME_DECK_NAME)));
            if (mode == Mode.CLASSIC) {
                ladders.classic().keySet().stream().sorted().forEach(faction -> {
                    var mine = ladders.classic(faction);
                    lines.add(Ui.label(texts().get(RecordsMsg.RECORDS_FACTION, faction(faction), mine.score(),
                            mine.matches(), mine.wins()), FlowIds.ladderId(mode) + "-" + Words.of(faction)));
                });
            }
        }
        lines.addAll(FinishedRunsView.of(record.runs(), texts(), ZoneId.systemDefault()));
        lines.add(Ui.label(texts().get(RecordsMsg.RECORDS_DOSSIERS)));
        var dossiers = new ArrayList<Widget>();
        var code = settings().language().code();
        for (var character : flow().characters()) {
            if (!record.dossiers().containsKey(character.id())) {
                continue;
            }
            var dossier = record.dossier(character.id());
            var remembered = String.join(", ", character.memory().stream()
                    .map(key -> texts().get(Texts.memory(key))).toList());
            dossiers.add(Ui.row(List.of(
                    Ui.note(texts().get(RecordsMsg.RECORDS_DOSSIER, character.name().in(code), dossier.matches(),
                            remembered), FlowIds.dossierId(character.id())),
                    Ui.outlined(texts().get(RecordsMsg.RECORDS_FORGET),
                            () -> setState(() -> flow().resetDossier(character.id())),
                            FlowIds.dossierId(character.id()) + "-forget"))));
        }
        if (dossiers.isEmpty()) {
            dossiers.add(Ui.note(texts().get(RecordsMsg.RECORDS_NO_DOSSIERS), FlowIds.DOSSIERS));
        }
        lines.add(new Scroll(dossiers, ScrollAxis.VERTICAL, Attributes.NONE.classes("home-free-decks")));
        problem().ifPresent(lines::add);
        return lines;
    }
}
