package io.github.digitalsmile.tavern.app.tournament;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.i18n.RecordsMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.widget.Css;
import io.github.digitalsmile.tavern.app.widget.Ui;
import io.github.digitalsmile.tavern.profile.record.FinishedRun;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;

/// The finished Runs on the Records tab (game-flow 7.6: "finished Runs with final standings and Score",
/// ADR 0173): the latest first, each with the day it ended, its Matches and Score, and a line per Cup with
/// where the player finished, who won it and the Cup bonus.
public final class FinishedRunsView {

    /// The note when no Run has ended yet.
    public static final String NONE = "records-no-runs";
    /// How a Run's day is said.
    private static final DateTimeFormatter ENDED = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM);

    private FinishedRunsView() {
    }

    /// The id of the line of the `number`th Run ended (from 1, the first first).
    public static String runId(int number) {
        return "records-run-" + number;
    }

    /// The id of the line of the `cup`th Cup (from 1) of the `number`th Run.
    public static String cupId(int number, int cup) {
        return runId(number) + "-cup-" + cup;
    }

    /// The heading and the Runs of `runs` (the first first), their days in `zone`.
    public static List<Widget> of(List<FinishedRun> runs, Texts texts, ZoneId zone) {
        var lines = new ArrayList<Widget>();
        lines.add(Ui.label(texts.get(RecordsMsg.RECORDS_RUNS)));
        if (runs.isEmpty()) {
            lines.add(Ui.note(texts.get(RecordsMsg.RECORDS_NO_RUNS), NONE));
            return lines;
        }
        var day = ENDED.withLocale(texts.language().locale());
        var entries = new ArrayList<Widget>();
        for (int number = runs.size(); number >= 1; number--) {
            var run = runs.get(number - 1);
            entries.add(new Text(texts.get(RecordsMsg.RECORDS_RUN, day.format(run.ended().atZone(zone)), run.cups().size(),
                    run.matches().size(), run.wins(), run.score()), Attributes.NONE.id(runId(number))
                    .classes(Css.HOME_DECK_NAME)));
            for (int i = 0; i < run.cups().size(); i++) {
                var cup = run.cups().get(i);
                entries.add(Ui.note(texts.get(RecordsMsg.RECORDS_RUN_CUP, TournamentTexts.name(cup, texts), cup.place(),
                        cup.standings().size(), TournamentTexts.entrant(cup.winner(), texts), cup.bonus()),
                        cupId(number, i + 1)));
            }
        }
        lines.add(new Scroll(entries, ScrollAxis.VERTICAL, Attributes.NONE.classes(Css.HOME_RUNS)));
        return lines;
    }
}
