package io.github.digitalsmile.gwent.tournament.run;

import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.tournament.control.Cup;
import io.github.digitalsmile.gwent.tournament.series.Lineup;
import io.github.digitalsmile.gwent.tournament.series.Series;

import java.util.Objects;
import java.util.Optional;

/// The Cup a Run is in (ADR 0168): the Cup as it stands, the player's Lineup for it, the player's Series
/// being played with the Score each side has earned in it so far, and the Match being played, kept so
/// that a Run saved inside a Match goes on from it. A Modern Run's Cup has its `off-faction` value (ADR 0183);
/// a Classic Cup's is `none`.
///
/// @param cup            the Cup
/// @param lineup         the player's Lineup
/// @param series         the player's Series in progress, if one has begun
/// @param playerPoints   the Score the player has earned in that Series
/// @param opponentPoints the Score their opponent has earned in it
/// @param match          the Match in progress
/// @param offFaction     how the Cup's decks may mix factions
public record CurrentCup(Cup cup, Lineup lineup, Optional<Series> series, int playerPoints, int opponentPoints,
                         Optional<MatchInProgress> match, OffFaction offFaction) {

    public CurrentCup {
        Objects.requireNonNull(cup, "cup");
        Objects.requireNonNull(offFaction, "offFaction");
        Objects.requireNonNull(lineup, "lineup");
        Objects.requireNonNull(series, "series");
        Objects.requireNonNull(match, "match");
        if (lineup.size() != cup.rules().format().lineup()) {
            throw new IllegalArgumentException("the Cup asks for a Lineup of " + cup.rules().format().lineup()
                    + ", not " + lineup.size());
        }
    }

    /// A Classic Cup.
    public CurrentCup(Cup cup, Lineup lineup, Optional<Series> series, int playerPoints, int opponentPoints,
                      Optional<MatchInProgress> match) {
        this(cup, lineup, series, playerPoints, opponentPoints, match, OffFaction.NONE);
    }

    /// A Classic Cup just entered.
    public static CurrentCup entered(Cup cup, Lineup lineup) {
        return entered(cup, lineup, OffFaction.NONE);
    }

    /// A Cup just entered, played under `offFaction`.
    public static CurrentCup entered(Cup cup, Lineup lineup, OffFaction offFaction) {
        return new CurrentCup(cup, lineup, Optional.empty(), 0, 0, Optional.empty(), offFaction);
    }

    public CurrentCup withCup(Cup value) {
        return new CurrentCup(value, lineup, series, playerPoints, opponentPoints, match, offFaction);
    }

    /// The player's Series as it now stands, `player` and `opponent` more points earned in it.
    public CurrentCup withSeries(Series value, int player, int opponent) {
        return new CurrentCup(cup, lineup, Optional.of(value), playerPoints + player, opponentPoints + opponent,
                Optional.empty(), offFaction);
    }

    /// No Series of the player's in progress: the last one was recorded in the Cup.
    public CurrentCup withoutSeries() {
        return new CurrentCup(cup, lineup, Optional.empty(), 0, 0, Optional.empty(), offFaction);
    }

    /// The Match in progress as it stands, or none.
    public CurrentCup withMatch(Optional<MatchInProgress> value) {
        return new CurrentCup(cup, lineup, series, playerPoints, opponentPoints, value, offFaction);
    }
}
