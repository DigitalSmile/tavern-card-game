package io.github.digitalsmile.gwent.app.tournament;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.control.ChoiceBar;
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
import io.github.digitalsmile.gwent.tournament.stake.Band;
import io.github.digitalsmile.gwent.tournament.stake.Escrow;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

/// The player's Series (game-flow 7.3, ADR 0169): both Lineups with the decks banned and the decks that
/// won marked, the Matches so far, and what comes next: a Ban, the deck for the next Match (a press starts
/// it), or the Series' end and the way back to the hub. In a Modern Cup with Stakes (ADR 0186) the Stake comes
/// first: a band both cover, the player's card for it, and Stake it or Decline; then what both staked.
public final class SeriesView {

    public static final String TITLE = "series-title";
    public static final String YOURS = "series-yours";
    public static final String THEIRS = "series-theirs";
    public static final String OVER = "series-over";
    public static final String BACK = "series-back";
    /// The Stakes' line: what is held, or that there are none (ADR 0186).
    public static final String STAKES = "series-stakes";
    public static final String STAKE = "series-stake";
    public static final String DECLINE = "series-decline";

    private SeriesView() {
    }

    /// What the page's buttons do.
    ///
    /// @param ban  bans a deck of the Character's
    /// @param play starts the next Match with one of the player's decks
    /// @param back goes back to the hub
    /// @param band    chooses the Stake's band
    /// @param option  chooses the player's Stake by its place among the options
    /// @param stake   stakes the card chosen
    /// @param decline declines the Stake
    public record Actions(Consumer<String> ban, Consumer<PredefinedDeck> play, Runnable back, Consumer<Band> band,
                          IntConsumer option, Runnable stake, Runnable decline) {

        /// A Classic Series' actions: no Stake.
        public Actions(Consumer<String> ban, Consumer<PredefinedDeck> play, Runnable back) {
            this(ban, play, back, _ -> {
            }, _ -> {
            }, () -> {
            }, () -> {
            });
        }
    }

    /// The bar of the Stake's bands (ADR 0189).
    public static final String BANDS = "series-stake-bands";

    /// The id of the Stake band's segment.
    public static String bandId(Band band) {
        return "series-band-" + band.name().toLowerCase(Locale.ROOT);
    }

    /// The id of the Stake option's button `index` (from 0).
    public static String optionId(int index) {
        return "series-option-" + index;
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

    /// The page of the player's `series` in `fixture`, without Stakes.
    public static List<Widget> of(Series series, Fixture fixture, DeckPool decks, Calibration calibration, Texts texts,
                                  Actions actions) {
        return of(series, fixture, decks, calibration, texts, SeriesStakes.NONE, String::valueOf, actions);
    }

    /// The page of the player's `series` in `fixture` with its `stakes`, the cards named by `names`.
    public static List<Widget> of(Series series, Fixture fixture, DeckPool decks, Calibration calibration, Texts texts,
                                  SeriesStakes stakes, IntFunction<String> names, Actions actions) {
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
        stakesLine(stakes, mine, opponent.name().in(code), texts, names).ifPresent(lines::add);
        if (stakes.toSet() && !series.over()) {
            lines.addAll(stakeChoice(stakes, texts, names, actions));
            return lines;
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

    /// What the Series is played for, once set; none for a Series without Stakes.
    private static Optional<Widget> stakesLine(SeriesStakes stakes, Side mine, String opponent, Texts texts,
                                               IntFunction<String> names) {
        return stakes.escrow().flatMap(escrow -> switch (escrow) {
            case Escrow.Held(var band, var a, var b) -> Optional.of(texts.get(Msg.SERIES_STAKES_HELD, band.name(),
                    TournamentTexts.stake(mine == Side.A ? a : b, names), opponent,
                    TournamentTexts.stake(mine == Side.A ? b : a, names)));
            case Escrow.Unstaked(var why) -> switch (why) {
                case NO_SHARED_BAND -> Optional.of(texts.get(Msg.SERIES_NO_BAND));
                case DECLINED -> Optional.of(texts.get(Msg.SERIES_DECLINED));
                case STAKES_OFF -> Optional.<String>empty();
            };
        }).map(line -> new Text(line, Attributes.NONE.id(STAKES).classes("home-note")));
    }

    /// The Stake to set: the bands, the player's options at the band chosen, Stake it and Decline.
    private static List<Widget> stakeChoice(SeriesStakes stakes, Texts texts, IntFunction<String> names, Actions actions) {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts.get(Msg.SERIES_STAKE), Attributes.NONE.classes("home-label")));
        lines.add(ChoiceBar.of(BANDS, ChoiceBar.choices(stakes.bands(), SeriesView::bandId, Band::name), stakes.band(),
                actions.band(), "choice-bands"));
        lines.add(new Text(texts.get(Msg.SERIES_STAKE_CARD), Attributes.NONE.classes("home-label")));
        var options = new ArrayList<Widget>();
        var chosen = stakes.chosen();
        for (int i = 0; i < stakes.options().size(); i++) {
            int at = i;
            var option = stakes.options().get(i);
            boolean on = chosen.equals(Optional.of(option));
            options.add(new Button(TournamentTexts.stake(option, names), () -> actions.option().accept(at)).disabled(on)
                    .withAttributes(Attributes.NONE.id(optionId(i)).classes(on ? "primary" : "outlined")));
        }
        lines.add(new Row(options, Attributes.NONE.classes("home-leaders")));
        lines.add(new Row(List.of(
                new Button(texts.get(Msg.SERIES_STAKE_GO), actions.stake()).disabled(chosen.isEmpty())
                        .withAttributes(Attributes.NONE.id(STAKE).classes("primary")),
                new Button(texts.get(Msg.SERIES_DECLINE), actions.decline())
                        .withAttributes(Attributes.NONE.id(DECLINE).classes("outlined"))),
                Attributes.NONE.classes("home-row")));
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
