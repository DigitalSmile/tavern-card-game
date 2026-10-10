package io.github.digitalsmile.gwent.app.tournament;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.random.RandomGameView;
import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.tournament.bracket.Fixture;
import io.github.digitalsmile.gwent.tournament.run.PlayerSeries;
import io.github.digitalsmile.gwent.tournament.series.Series;
import io.github.digitalsmile.gwent.tournament.series.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/// The player's Series (game-flow 7.3, ADR 0169): both Lineups with the decks banned and the decks that
/// won marked, the Matches so far, and what comes next: a Ban, the deck for the next Match (a press starts
/// it), or the Series' end and the way back to the hub.
public final class SeriesView {

    public static final String TITLE = "series-title";
    public static final String YOURS = "series-yours";
    public static final String THEIRS = "series-theirs";
    public static final String OVER = "series-over";
    public static final String BACK = "series-back";

    private SeriesView() {
    }

    /// What the page's buttons do.
    ///
    /// @param ban  bans a deck of the Character's
    /// @param play starts the next Match with one of the player's decks
    /// @param back goes back to the hub
    public record Actions(Consumer<String> ban, Consumer<PredefinedDeck> play, Runnable back) {
    }

    /// The id of the button that bans the deck `id`.
    public static String banId(String id) {
        return "series-ban-" + id;
    }

    /// The id of the button that plays the next Match with the deck `id`.
    public static String playId(String id) {
        return "series-play-" + id;
    }

    /// The id of the line of Match `index` (from 0).
    public static String matchId(int index) {
        return "series-match-" + index;
    }

    /// The page of the player's `series` in `fixture`.
    public static List<Widget> of(Series series, Fixture fixture, DeckPool decks, Calibration calibration, Texts texts,
                                  Actions actions) {
        var code = texts.language().code();
        var mine = PlayerSeries.side(fixture);
        var opponent = PlayerSeries.opponent(fixture);
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts.get(Msg.SERIES_TITLE, opponent.name().in(code)),
                Attributes.NONE.id(TITLE).classes("home-title")));
        lines.add(new Text(texts.get(Msg.SERIES_FORMAT, series.format().length()), Attributes.NONE.classes("home-note")));
        lines.add(new Text(texts.get(Msg.SERIES_YOURS, lineup(series, mine, texts)),
                Attributes.NONE.id(YOURS).classes("home-label")));
        lines.add(new Text(texts.get(Msg.SERIES_THEIRS, lineup(series, mine.other(), texts)),
                Attributes.NONE.id(THEIRS).classes("home-label")));
        for (int i = 0; i < series.matches().size(); i++) {
            var match = series.matches().get(i);
            var result = match.winner().map(side -> side == mine ? Msg.SERIES_WON : Msg.SERIES_LOST)
                    .orElse(Msg.SERIES_DRAWN);
            lines.add(new Text(texts.get(Msg.SERIES_MATCH, i + 1, name(match.deck(mine), decks, code),
                    name(match.deck(mine.other()), decks, code), texts.get(result)),
                    Attributes.NONE.id(matchId(i)).classes("home-note")));
        }
        if (series.over()) {
            boolean won = series.winner().equals(Optional.of(mine));
            lines.add(new Text(texts.get(won ? Msg.SERIES_OVER_WON : Msg.SERIES_OVER_LOST),
                    Attributes.NONE.id(OVER).classes("home-label")));
            lines.add(new Button(texts.get(Msg.SERIES_BACK), actions.back())
                    .withAttributes(Attributes.NONE.id(BACK).classes("primary")));
            return lines;
        }
        if (series.bansLeft(mine)) {
            lines.add(new Text(texts.get(Msg.SERIES_BAN), Attributes.NONE.classes("home-label")));
            var row = new ArrayList<Widget>();
            for (var deck : series.remaining(mine.other()).decks()) {
                row.add(new Button(RandomGameView.deckLabel(deck, calibration, texts), () -> actions.ban().accept(deck.id()))
                        .withAttributes(Attributes.NONE.id(banId(deck.id())).classes("outlined")));
            }
            lines.add(new Row(row, Attributes.NONE.classes("home-leaders")));
            return lines;
        }
        lines.add(new Text(texts.get(Msg.SERIES_CHOOSE, series.matches().size() + 1), Attributes.NONE.classes("home-label")));
        var row = new ArrayList<Widget>();
        for (var deck : series.remaining(mine).decks()) {
            row.add(new Button(RandomGameView.deckLabel(deck, calibration, texts), () -> actions.play().accept(deck))
                    .withAttributes(Attributes.NONE.id(playId(deck.id())).classes("primary")));
        }
        lines.add(new Row(row, Attributes.NONE.classes("home-leaders")));
        return lines;
    }

    /// `side`'s Lineup: banned decks and decks that won marked.
    private static String lineup(Series series, Side side, Texts texts) {
        var code = texts.language().code();
        var left = series.remaining(side);
        return series.lineup(side).decks().stream().map(deck -> {
            var name = deck.name(code);
            if (series.banned(side).contains(deck.id())) {
                return texts.get(Msg.SERIES_BANNED, name);
            }
            return left.find(deck.id()).isPresent() && !won(series, side, deck.id()) ? name
                    : texts.get(Msg.SERIES_RETIRED, name);
        }).collect(Collectors.joining(", "));
    }

    private static boolean won(Series series, Side side, String deck) {
        return series.matches().stream().anyMatch(match -> match.deck(side).equals(deck)
                && match.winner().equals(Optional.of(side)));
    }

    private static String name(String id, DeckPool decks, String code) {
        return decks.find(id).map(deck -> deck.name(code)).orElse(id);
    }
}
