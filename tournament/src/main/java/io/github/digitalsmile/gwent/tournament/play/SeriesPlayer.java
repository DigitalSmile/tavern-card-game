package io.github.digitalsmile.gwent.tournament.play;

import io.github.digitalsmile.gwent.host.match.MatchHost;
import io.github.digitalsmile.gwent.host.seat.CharacterOccupant;
import io.github.digitalsmile.gwent.host.seat.Seat;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.lineup.CharacterChoices;
import io.github.digitalsmile.gwent.tournament.lineup.LineupSource;
import io.github.digitalsmile.gwent.tournament.series.Lineup;
import io.github.digitalsmile.gwent.tournament.series.Series;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
import io.github.digitalsmile.gwent.tournament.series.SeriesMatch;
import io.github.digitalsmile.gwent.tournament.series.Side;

import java.util.ArrayList;
import java.util.Objects;
import java.util.Optional;
import java.util.function.LongSupplier;

/// Plays a Series between two Characters, headless (game-flow 7.3: "Other Series are really played",
/// ADR 0166). Each Character registers its Lineup (a [LineupSource]: its Predefined decks in Classic, rebuilt
/// from its Collection in a Modern Run, ADR 0183), the Bans are made, A first, and then each Match is played
/// on a Match Host with both Characters in Character Seats, each on the deck it chose ([CharacterChoices])
/// with its Values, Signature rules and Flaws. Entrant A sits in the first Seat in the first Match, and the
/// Seats change every Match. Everything follows from the Series' seed.
///
/// @param engine  the rules and the cards
/// @param lineups the Characters' Lineups
/// @param choices the Characters' Bans and decks
/// @param effort  the factor on the Characters' iterations: 1 as in a match against the player
/// @param clock   the clock the search keeps its time cap by; null for none (tests)
public record SeriesPlayer(Engine engine, LineupSource lineups, CharacterChoices choices, double effort,
                           LongSupplier clock) {

    /// The most actions a Match may take before it counts as broken (ADR 0147's games ended long before).
    static final int MAX_ACTIONS = 5_000;

    public SeriesPlayer {
        Objects.requireNonNull(engine, "engine");
        Objects.requireNonNull(lineups, "lineups");
        Objects.requireNonNull(choices, "choices");
        if (!(effort > 0)) {
            throw new IllegalArgumentException("effort must be positive: " + effort);
        }
    }

    /// This player with the Lineups of `value` (ADR 0183: a Modern Run's Cup).
    public SeriesPlayer withLineups(LineupSource value) {
        return new SeriesPlayer(engine, value, choices, effort, clock);
    }

    /// The Series of `format` between `a` (seeded higher) and `b`, from `seed`.
    ///
    /// @throws IllegalStateException when a Match does not end
    public PlayedSeries play(CharacterProfile a, CharacterProfile b, SeriesFormat format, long seed) {
        return play(a, b, lineups.of(a, format.lineup()), lineups.of(b, format.lineup()), format, seed);
    }

    /// The Series of `format` between `a` on `lineupA` and `b` on `lineupB`, from `seed` (ADR 0185: a Modern
    /// Cup's Lineups, built as its Characters hold cards when the Series begins).
    ///
    /// @throws IllegalStateException when a Match does not end
    public PlayedSeries play(CharacterProfile a, CharacterProfile b, Lineup lineupA, Lineup lineupB, SeriesFormat format,
                             long seed) {
        var series = Series.of(format, lineupA, lineupB);
        while (!series.bansDone()) {
            for (var side : Side.values()) {
                if (series.bansLeft(side)) {
                    series = series.ban(side, choices.ban(series.remaining(side.other())).id());
                }
            }
        }
        var replays = new ArrayList<Replay>();
        while (!series.over()) {
            int index = series.matches().size();
            long matchSeed = MatchSeeds.of(seed, index);
            var deckA = choices.play(a, series.remaining(Side.A));
            var deckB = choices.play(b, series.remaining(Side.B));
            var first = PlayedSeries.firstSeat(index);
            var host = host(first == Side.A ? a.withDeck(deckA) : b.withDeck(deckB),
                    first == Side.A ? b.withDeck(deckB) : a.withDeck(deckA),
                    first == Side.A ? deckA : deckB, first == Side.A ? deckB : deckA, matchSeed);
            host.run(MAX_ACTIONS);
            if (!host.over()) {
                throw new IllegalStateException("match " + index + " of the Series seeded " + seed + " between "
                        + a.id() + " and " + b.id() + " did not end");
            }
            int winner = host.result().orElseThrow().winner();
            Optional<Side> side = winner < 0 ? Optional.empty()
                    : Optional.of(Seat.of(winner) == Seat.FIRST ? first : first.other());
            series = series.play(new SeriesMatch(deckA.id(), deckB.id(), side));
            replays.add(host.replay());
        }
        return new PlayedSeries(series, replays);
    }

    private MatchHost host(CharacterProfile first, CharacterProfile second, PredefinedDeck firstDeck,
                           PredefinedDeck secondDeck, long seed) {
        var catalog = engine.catalog();
        var setup = new MatchSetup(RuleSet.STANDARD, seed, firstDeck.deck(catalog), secondDeck.deck(catalog));
        return MatchHost.builder(engine, setup)
                .seat(Seat.FIRST, new CharacterOccupant(first.agent(engine, seed * 31 + 1, Dossier.EMPTY, effort, clock)))
                .seat(Seat.SECOND, new CharacterOccupant(second.agent(engine, seed * 31 + 2, Dossier.EMPTY, effort, clock)))
                .start();
    }
}
