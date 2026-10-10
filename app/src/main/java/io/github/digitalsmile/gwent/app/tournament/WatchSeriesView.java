package io.github.digitalsmile.gwent.app.tournament;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.tournament.bracket.Fixture;
import io.github.digitalsmile.gwent.tournament.play.PlayedSeries;
import io.github.digitalsmile.gwent.tournament.series.Side;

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
        lines.add(new Text(texts.get(Msg.WATCH_TITLE, a, b), Attributes.NONE.id(TITLE).classes("home-title")));
        var winner = series.winner().map(side -> side == Side.A ? a : b).orElse(a);
        lines.add(new Text(texts.get(Msg.WATCH_RESULT, winner, series.wins(Side.A), series.wins(Side.B)),
                Attributes.NONE.id(RESULT).classes("home-label")));
        for (int i = 0; i < matches.size(); i++) {
            var match = matches.get(i);
            var firstSide = PlayedSeries.firstSeat(i);
            var won = series.matches().get(i).winner().map(side -> {
                var who = side == firstSide ? match.first() : match.second();
                return texts.get(Msg.WATCH_WON_BY, who.name().in(code));
            }).orElse(texts.get(Msg.WATCH_DRAWN));
            var line = texts.get(Msg.WATCH_MATCH, i + 1, match.first().name().in(code), match.firstDeck().name(code),
                    match.second().name().in(code), match.secondDeck().name(code), won);
            lines.add(new Row(List.of(
                    new Text(line, Attributes.NONE.id(matchId(i)).classes("home-note")),
                    new Button(texts.get(Msg.WATCH_PLAY), () -> actions.watch().accept(match))
                            .withAttributes(Attributes.NONE.id(matchId(i) + "-play").classes("outlined"))),
                    Attributes.NONE.classes("home-row")));
        }
        lines.add(new Button(texts.get(Msg.WATCH_BACK), actions.back())
                .withAttributes(Attributes.NONE.id(BACK).classes("outlined")));
        return lines;
    }
}
