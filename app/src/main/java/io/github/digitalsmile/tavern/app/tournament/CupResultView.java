package io.github.digitalsmile.tavern.app.tournament;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.i18n.HubMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.widget.Css;
import io.github.digitalsmile.tavern.app.widget.Ui;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.run.FinishedCup;
import io.github.digitalsmile.tavern.tournament.run.Run;
import io.github.digitalsmile.tavern.tournament.stake.PotPayout;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

/// A Cup's result (game-flow 7.3, ADR 0169): the standings, where the player finished, their Cup bonus and
/// the Run's Score, then the next Cup or the Run's end.
public final class CupResultView {

    public static final String TITLE = "cup-title";
    public static final String PLACING = "cup-placing";
    public static final String BONUS = "cup-bonus";
    public static final String SCORE = "cup-score";
    public static final String NEXT = "cup-next";
    public static final String END = "cup-end";

    private CupResultView() {
    }

    /// What the page's buttons do.
    ///
    /// @param next enters the Run's next Cup
    /// @param end  ends the Run
    public record Actions(Runnable next, Runnable end) {
    }

    /// The id of the standings' line `place` (from 1).
    public static String standingId(int place) {
        return "cup-standing-" + place;
    }

    /// The id of a Modern Run's allowance line (ADR 0184).
    public static final String ALLOWANCE = "cup-result-allowance";

    /// The id of the Pot's payout line `index` (from 0), the winner's first (ADR 0186).
    public static String potId(int index) {
        return "cup-pot-" + index;
    }

    /// The result of `cup`, the last Cup `run` finished.
    public static List<Widget> of(FinishedCup cup, Run run, Texts texts, Actions actions) {
        return of(cup, run, texts, String::valueOf, actions);
    }

    /// The result of `cup`, the last Cup `run` finished, with its Pot's payout, the cards named by `names`.
    public static List<Widget> of(FinishedCup cup, Run run, Texts texts, IntFunction<String> names, Actions actions) {
        var lines = new ArrayList<Widget>();
        lines.add(Ui.title(texts.get(HubMsg.CUP_RESULT_TITLE, TournamentTexts.name(cup.rules(), texts)), TITLE));
        int place = cup.standings().indexOf(Entrant.PLAYER.id()) + 1;
        var placing = switch (cup.placing()) {
            case WINNER -> texts.get(HubMsg.CUP_PLACING_WINNER);
            case FINALIST -> texts.get(HubMsg.CUP_PLACING_FINALIST);
            case SEMIFINALIST -> texts.get(HubMsg.CUP_PLACING_SEMIFINALIST);
            case NONE -> texts.get(HubMsg.CUP_PLACING_NONE, place);
        };
        lines.add(Ui.label(placing, PLACING));
        for (int i = 0; i < cup.standings().size(); i++) {
            var id = cup.standings().get(i);
            lines.add(new Text(texts.get(HubMsg.CUP_STANDING, i + 1, TournamentTexts.entrant(id, texts)),
                    Attributes.NONE.id(standingId(i + 1))
                            .classes(id.equals(Entrant.PLAYER.id()) ? Css.HOME_LABEL : Css.HOME_NOTE)));
        }
        lines.add(Ui.label(texts.get(HubMsg.CUP_BONUS, cup.bonus()), BONUS));
        lines.add(Ui.label(texts.get(HubMsg.HUB_SCORE, run.score()), SCORE));
        run.allowance(Entrant.PLAYER).ifPresent(allowance -> lines.add(Ui.label(texts.get(HubMsg.CUP_RESULT_ALLOWANCE,
                allowance), ALLOWANCE)));
        int index = 0;
        for (var taken : PotPayout.taken(cup.pot()).entrySet()) {
            var line = taken.getKey().equals(Entrant.PLAYER.id())
                    ? texts.get(HubMsg.CUP_POT_YOURS, taken.getValue().stream().map(names::apply)
                    .collect(Collectors.joining(", ")))
                    : texts.get(HubMsg.CUP_POT_TAKES, TournamentTexts.entrant(taken.getKey(), texts),
                    taken.getValue().size());
            lines.add(Ui.note(line, potId(index++)));
        }
        lines.add(Ui.row(List.of(
                Ui.primary(texts.get(HubMsg.CUP_NEXT), actions.next(), NEXT),
                Ui.outlined(texts.get(HubMsg.CUP_END), actions.end(), END))));
        return lines;
    }
}
