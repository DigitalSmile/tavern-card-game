package io.github.digitalsmile.tavern.app.tournament;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Row;
import io.github.digitalsmile.tavern.app.control.ChoiceBar;
import io.github.digitalsmile.tavern.app.i18n.SeriesMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.random.RandomGameView;
import io.github.digitalsmile.tavern.app.widget.Css;
import io.github.digitalsmile.tavern.app.widget.Ui;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.run.PlayerSeries;
import io.github.digitalsmile.tavern.tournament.series.Series;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;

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
        lines.add(Ui.title(texts.get(SeriesMsg.SERIES_TITLE, opponent.name().in(code)), TITLE));
        lines.add(Ui.note(texts.get(SeriesMsg.SERIES_FORMAT, series.format().length())));
        lines.add(Ui.label(texts.get(SeriesMsg.SERIES_YOURS, lineup(series, mine, texts)), YOURS));
        lines.add(Ui.label(texts.get(SeriesMsg.SERIES_THEIRS, lineup(series, mine.other(), texts)), THEIRS));
        for (int i = 0; i < series.matches().size(); i++) {
            var match = series.matches().get(i);
            var result = match.winner().map(side -> side == mine ? SeriesMsg.SERIES_WON : SeriesMsg.SERIES_LOST)
                    .orElse(SeriesMsg.SERIES_DRAWN);
            lines.add(Ui.note(texts.get(SeriesMsg.SERIES_MATCH, i + 1, name(match.deck(mine), decks, code),
                    name(match.deck(mine.other()), decks, code), texts.get(result)), matchId(i)));
        }
        stakesLine(stakes, mine, opponent.name().in(code), texts, names).ifPresent(lines::add);
        if (stakes.toSet() && !series.over()) {
            lines.addAll(stakeChoice(stakes, texts, names, actions));
            return lines;
        }
        if (series.over()) {
            boolean won = series.winner().equals(Optional.of(mine));
            lines.add(Ui.label(texts.get(won ? SeriesMsg.SERIES_OVER_WON : SeriesMsg.SERIES_OVER_LOST), OVER));
            lines.add(Ui.primary(texts.get(SeriesMsg.SERIES_BACK), actions.back(), BACK));
            return lines;
        }
        if (series.bansLeft(mine)) {
            lines.add(Ui.label(texts.get(SeriesMsg.SERIES_BAN)));
            var row = new ArrayList<Widget>();
            for (var deck : series.remaining(mine.other()).decks()) {
                row.add(Ui.outlined(RandomGameView.deckLabel(deck, calibration, texts),
                        () -> actions.ban().accept(deck.id()), banId(deck.id())));
            }
            lines.add(new Row(row, Attributes.NONE.classes(Css.HOME_LEADERS)));
            return lines;
        }
        lines.add(Ui.label(texts.get(SeriesMsg.SERIES_CHOOSE, series.matches().size() + 1)));
        var row = new ArrayList<Widget>();
        for (var deck : series.remaining(mine).decks()) {
            row.add(Ui.primary(RandomGameView.deckLabel(deck, calibration, texts), () -> actions.play().accept(deck),
                    playId(deck.id())));
        }
        lines.add(new Row(row, Attributes.NONE.classes(Css.HOME_LEADERS)));
        return lines;
    }

    /// What the Series is played for, once set; none for a Series without Stakes.
    private static Optional<Widget> stakesLine(SeriesStakes stakes, Side mine, String opponent, Texts texts,
                                               IntFunction<String> names) {
        return stakes.escrow().flatMap(escrow -> switch (escrow) {
            case Escrow.Held(var band, var a, var b) -> Optional.of(texts.get(SeriesMsg.SERIES_STAKES_HELD, band.name(),
                    TournamentTexts.stake(mine == Side.A ? a : b, names), opponent,
                    TournamentTexts.stake(mine == Side.A ? b : a, names)));
            case Escrow.Unstaked(var why) -> switch (why) {
                case NO_SHARED_BAND -> Optional.of(texts.get(SeriesMsg.SERIES_NO_BAND));
                case DECLINED -> Optional.of(texts.get(SeriesMsg.SERIES_DECLINED));
                case STAKES_OFF -> Optional.<String>empty();
            };
        }).map(line -> Ui.note(line, STAKES));
    }

    /// The Stake to set: the bands, the player's options at the band chosen, Stake it and Decline.
    private static List<Widget> stakeChoice(SeriesStakes stakes, Texts texts, IntFunction<String> names, Actions actions) {
        var lines = new ArrayList<Widget>();
        lines.add(Ui.label(texts.get(SeriesMsg.SERIES_STAKE)));
        lines.add(ChoiceBar.of(BANDS, ChoiceBar.choices(stakes.bands(), SeriesView::bandId, Band::name), stakes.band(),
                actions.band(), Css.CHOICE_BANDS));
        lines.add(Ui.label(texts.get(SeriesMsg.SERIES_STAKE_CARD)));
        var options = new ArrayList<Widget>();
        var chosen = stakes.chosen();
        for (int i = 0; i < stakes.options().size(); i++) {
            int at = i;
            var option = stakes.options().get(i);
            boolean on = chosen.equals(Optional.of(option));
            options.add(Ui.choice(TournamentTexts.stake(option, names), () -> actions.option().accept(at), optionId(i),
                    on));
        }
        lines.add(new Row(options, Attributes.NONE.classes(Css.HOME_LEADERS)));
        lines.add(Ui.row(List.of(
                Ui.primary(texts.get(SeriesMsg.SERIES_STAKE_GO), actions.stake(), STAKE).disabled(chosen.isEmpty()),
                Ui.outlined(texts.get(SeriesMsg.SERIES_DECLINE), actions.decline(), DECLINE))));
        return lines;
    }

    /// `side`'s Lineup: banned decks and decks that won marked.
    private static String lineup(Series series, Side side, Texts texts) {
        var code = texts.language().code();
        var left = series.remaining(side);
        return series.lineup(side).decks().stream().map(deck -> {
            var name = deck.name(code);
            if (series.banned(side).contains(deck.id())) {
                return texts.get(SeriesMsg.SERIES_BANNED, name);
            }
            return left.find(deck.id()).isPresent() && !won(series, side, deck.id()) ? name
                    : texts.get(SeriesMsg.SERIES_RETIRED, name);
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
