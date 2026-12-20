package io.github.digitalsmile.tavern.app.tournament;

import dev.goldberry.widget.Widget;
import io.github.digitalsmile.tavern.app.i18n.HubMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.widget.Ui;
import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.play.PlayedSeries;
import io.github.digitalsmile.tavern.tournament.series.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/// A Characters' Series to watch (game-flow 7.3, ADR 0179): who played whom and how it ended, then each Match
/// with the decks, its winner and a button that plays it back on the table.
public final class WatchSeriesView {

    public static final String TITLE = "watch-title";
    public static final String RESULT = "watch-result";
    public static final String BACK = "watch-back";

    private WatchSeriesView() {
    }

    /// What the page's buttons do.
    ///
    /// @param watch plays a Match back
    /// @param back  goes back to the hub
    public record Actions(Consumer<WatchedMatch> watch, Runnable back) {
    }

    /// The id of Match `index`'s line (from 0); its button adds `-play`.
    public static String matchId(int index) {
        return "watch-match-" + index;
    }

    /// The page of `played`, the Series of `fixture`, its Matches `matches`.
    public static List<Widget> of(Fixture fixture, PlayedSeries played, List<WatchedMatch> matches, Texts texts,
                                  Actions actions) {
        var code = texts.language().code();
        var a = TournamentTexts.name(fixture.a(), texts);
        var b = TournamentTexts.name(fixture.b(), texts);
        var series = played.series();
        var lines = new ArrayList<Widget>();
        lines.add(Ui.title(texts.get(HubMsg.WATCH_TITLE, a, b), TITLE));
        var winner = series.winner().map(side -> side == Side.A ? a : b).orElse(a);
        lines.add(Ui.label(texts.get(HubMsg.WATCH_RESULT, winner, series.wins(Side.A), series.wins(Side.B)), RESULT));
        for (int i = 0; i < matches.size(); i++) {
            var match = matches.get(i);
            var firstSide = PlayedSeries.firstSeat(i);
            var won = series.matches().get(i).winner().map(side -> {
                var who = side == firstSide ? match.first() : match.second();
                return texts.get(HubMsg.WATCH_WON_BY, who.name().in(code));
            }).orElse(texts.get(HubMsg.WATCH_DRAWN));
            var line = texts.get(HubMsg.WATCH_MATCH, i + 1, match.first().name().in(code), match.firstDeck().name(code),
                    match.second().name().in(code), match.secondDeck().name(code), won);
            lines.add(Ui.row(List.of(
                    Ui.note(line, matchId(i)),
                    Ui.outlined(texts.get(HubMsg.WATCH_PLAY), () -> actions.watch().accept(match),
                            matchId(i) + "-play"))));
        }
        lines.add(Ui.outlined(texts.get(HubMsg.WATCH_BACK), actions.back(), BACK));
        return lines;
    }
}
