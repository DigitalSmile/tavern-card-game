package io.github.digitalsmile.gwent.tournament.run;

import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.tournament.control.Cup;
import io.github.digitalsmile.gwent.tournament.series.Lineup;
import io.github.digitalsmile.gwent.tournament.series.Series;
import io.github.digitalsmile.gwent.tournament.stake.CupStakes;
import io.github.digitalsmile.gwent.tournament.stake.Escrow;

import java.util.Objects;
import java.util.Optional;

/// The Cup a Run is in (ADR 0168): the Cup as it stands, the player's Lineup for it, the player's Series
/// being played with the Score each side has earned in it so far, and the Match being played, kept so
/// that a Run saved inside a Match goes on from it. A Modern Run's Cup has its `off-faction` value (ADR 0183)
/// and its Stakes (ADR 0185); a Classic Cup's is `none`, without Stakes.
///
/// @param cup            the Cup
/// @param lineup         the player's Lineup
/// @param series         the player's Series in progress, if one has begun
/// @param playerPoints   the Score the player has earned in that Series
/// @param opponentPoints the Score their opponent has earned in it
/// @param match          the Match in progress
/// @param offFaction     how the Cup's decks may mix factions
/// @param stakes         a Modern Cup's Stakes and Pot
public record CurrentCup(Cup cup, Lineup lineup, Optional<Series> series, int playerPoints, int opponentPoints,
                         Optional<MatchInProgress> match, OffFaction offFaction, Optional<CupStakes> stakes) {

    public CurrentCup {
        Objects.requireNonNull(cup, "cup");
        Objects.requireNonNull(offFaction, "offFaction");
        Objects.requireNonNull(stakes, "stakes");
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
        this(cup, lineup, series, playerPoints, opponentPoints, match, OffFaction.NONE, Optional.empty());
    }

    /// A Classic Cup just entered.
    public static CurrentCup entered(Cup cup, Lineup lineup) {
        return entered(cup, lineup, OffFaction.NONE);
    }

    /// A Cup just entered, played under `offFaction`, without Stakes.
    public static CurrentCup entered(Cup cup, Lineup lineup, OffFaction offFaction) {
        return new CurrentCup(cup, lineup, Optional.empty(), 0, 0, Optional.empty(), offFaction, Optional.empty());
    }

    /// A Modern Cup just entered, played under `offFaction` with `stakes`.
    public static CurrentCup entered(Cup cup, Lineup lineup, OffFaction offFaction, CupStakes stakes) {
        return new CurrentCup(cup, lineup, Optional.empty(), 0, 0, Optional.empty(), offFaction, Optional.of(stakes));
    }

    /// The Cup with the player's Lineup now `value`: decks repaired (ADR 0185).
    public CurrentCup withLineup(Lineup value) {
        return new CurrentCup(cup, value, series, playerPoints, opponentPoints, match, offFaction, stakes);
    }

    /// The Cup with the player's Series under way played for `value`.
    ///
    /// @throws IllegalStateException in a Cup without Stakes
    public CurrentCup withEscrow(Escrow value) {
        var found = stakes.orElseThrow(() -> new IllegalStateException("a Cup without Stakes"));
        return new CurrentCup(cup, lineup, series, playerPoints, opponentPoints, match, offFaction,
                Optional.of(found.withEscrow(Optional.of(value))));
    }

    /// What the player's Series under way is played for: none in a Cup without Stakes, empty until it is set.
    public Optional<Escrow> escrow() {
        return stakes.flatMap(CupStakes::escrow);
    }

    public CurrentCup withCup(Cup value) {
        return new CurrentCup(value, lineup, series, playerPoints, opponentPoints, match, offFaction, stakes);
    }

    /// The player's Series as it now stands, `player` and `opponent` more points earned in it.
    public CurrentCup withSeries(Series value, int player, int opponent) {
        return new CurrentCup(cup, lineup, Optional.of(value), playerPoints + player, opponentPoints + opponent,
                Optional.empty(), offFaction, stakes);
    }

    /// No Series of the player's in progress: the last one was recorded in the Cup.
    public CurrentCup withoutSeries() {
        return new CurrentCup(cup, lineup, Optional.empty(), 0, 0, Optional.empty(), offFaction,
                stakes.map(found -> found.withEscrow(Optional.empty())));
    }

    /// The Match in progress as it stands, or none.
    public CurrentCup withMatch(Optional<MatchInProgress> value) {
        return new CurrentCup(cup, lineup, series, playerPoints, opponentPoints, value, offFaction, stakes);
    }
}
