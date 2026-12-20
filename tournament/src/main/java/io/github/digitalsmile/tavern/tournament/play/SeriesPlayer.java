package io.github.digitalsmile.tavern.tournament.play;

import io.github.digitalsmile.tavern.ai.match.HeadlessMatch;
import io.github.digitalsmile.tavern.ai.match.HeadlessMatch.Options;
import io.github.digitalsmile.tavern.ai.match.HeadlessMatch.Played;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterChoices;
import io.github.digitalsmile.tavern.tournament.lineup.LineupSource;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.Series;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.SeriesMatch;
import io.github.digitalsmile.tavern.tournament.series.SeriesRules;
import io.github.digitalsmile.tavern.tournament.series.Side;

import java.util.ArrayList;
import java.util.Objects;
import java.util.function.LongSupplier;

/// Plays a Series between two Characters, headless (game-flow 7.3: "Other Series are really played",
/// ADR 0166). Each Character registers its Lineup (a [LineupSource]: its Predefined decks in Classic, rebuilt
/// from its Collection in a Modern Run, ADR 0183), each makes its Bans ([SeriesRules#bans]), and then each
/// Match is played headless ([HeadlessMatch]) as on a Match Host with both Characters in Character Seats: each
/// chooses on a copy of the state, on the deck it chose ([CharacterChoices]), as the agent `agents` makes for
/// its Seat ([MatchSeeds#agent] seeds it). Entrant A sits in the first Seat in the first Match, and the Seats
/// change every Match. Everything follows from the Series' seed.
///
/// @param engine  the rules and the cards
/// @param lineups the Characters' Lineups
/// @param choices the Characters' Bans and decks
/// @param agents  who plays each Character's Seat: in the game, the Character itself ([SeatAgents#characters])
public record SeriesPlayer(Engine engine, LineupSource lineups, CharacterChoices choices, SeatAgents agents) {

    /// The most actions a Match may take before it counts as broken (ADR 0147's games ended long before).
    static final int MAX_ACTIONS = 5_000;

    public SeriesPlayer {
        Objects.requireNonNull(engine, "engine");
        Objects.requireNonNull(lineups, "lineups");
        Objects.requireNonNull(choices, "choices");
        Objects.requireNonNull(agents, "agents");
    }

    /// The Characters playing themselves ([SeatAgents#characters]), their iterations times `effort` (1 as in a
    /// match against the player).
    ///
    /// @param clock the clock the search keeps its time cap by; null for none (tests)
    public SeriesPlayer(Engine engine, LineupSource lineups, CharacterChoices choices, double effort,
                        LongSupplier clock) {
        this(engine, lineups, choices, SeatAgents.characters(engine, effort, clock));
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
        for (var side : Side.values()) {
            series = SeriesRules.bans(series, side, choices::ban);
        }
        var replays = new ArrayList<Replay>();
        while (!series.over()) {
            int index = series.matches().size();
            long matchSeed = MatchSeeds.of(seed, index);
            var deckA = choices.play(a, series.remaining(Side.A));
            var deckB = choices.play(b, series.remaining(Side.B));
            var first = PlayedSeries.firstSeat(index);
            var played = match(first == Side.A ? a.withDeck(deckA) : b.withDeck(deckB),
                    first == Side.A ? b.withDeck(deckB) : a.withDeck(deckA),
                    first == Side.A ? deckA : deckB, first == Side.A ? deckB : deckA, matchSeed);
            if (!played.over()) {
                throw new IllegalStateException("match " + index + " of the Series seeded " + seed + " between "
                        + a.id() + " and " + b.id() + " did not end");
            }
            var winner = SeriesRules.winner(played.winner().orElseThrow(), first);
            series = series.play(new SeriesMatch(deckA.id(), deckB.id(), winner));
            replays.add(played.replay());
        }
        return new PlayedSeries(series, replays);
    }

    private Played match(CharacterProfile first, CharacterProfile second, PredefinedDeck firstDeck,
                         PredefinedDeck secondDeck, long seed) {
        var catalog = engine.catalog();
        var setup = new MatchSetup(RuleSet.STANDARD, seed, firstDeck.deck(catalog), secondDeck.deck(catalog));
        var firstAgent = agents.agent(first, MatchSeeds.agent(seed, Seat.FIRST), Seat.FIRST);
        var secondAgent = agents.agent(second, MatchSeeds.agent(seed, Seat.SECOND), Seat.SECOND);
        return HeadlessMatch.play(engine, setup, firstAgent, secondAgent, Options.onCopies(MAX_ACTIONS));
    }
}
