package io.github.digitalsmile.tavern.tournament.series;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// A Series as it stands (game-flow 7.3, ADR 0166): the format, both Lineups, the Bans, the decks each
/// entrant has still to win with, and the Matches so far. A value: each step returns the next one.
///
/// Conquest: a deck that wins a Match is retired, and an entrant takes the Series when it has won with
/// every deck the Bans left it. A drawn Match retires nothing and is played again. Should a Series reach
/// its [SeriesFormat#maxMatches()] without a winner, the entrant with more Matches won takes it, else
/// entrant A, the one seeded higher.
///
/// @param format   how it is played
/// @param lineupA  entrant A's Lineup as registered
/// @param lineupB  entrant B's
/// @param bannedA  the deck of A's Lineup B banned, per Ban
/// @param bannedB  the deck of B's Lineup A banned
/// @param matches  the Matches so far, the first first
public record Series(SeriesFormat format, Lineup lineupA, Lineup lineupB, List<String> bannedA,
                     List<String> bannedB, List<SeriesMatch> matches) {

    public Series {
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(lineupA, "lineupA");
        Objects.requireNonNull(lineupB, "lineupB");
        bannedA = List.copyOf(bannedA);
        bannedB = List.copyOf(bannedB);
        matches = List.copyOf(matches);
        for (var lineup : List.of(lineupA, lineupB)) {
            if (lineup.size() != format.lineup()) {
                throw new IllegalArgumentException("the format asks for a Lineup of " + format.lineup() + ", not "
                        + lineup.size());
            }
        }
        if (bannedA.size() > format.bans() || bannedB.size() > format.bans()) {
            throw new IllegalArgumentException("more Bans than the format allows");
        }
    }

    /// A Series about to begin: no Ban made yet, no Match played.
    public static Series of(SeriesFormat format, Lineup lineupA, Lineup lineupB) {
        return new Series(format, lineupA, lineupB, List.of(), List.of(), List.of());
    }

    /// `side`'s Lineup as registered.
    public Lineup lineup(Side side) {
        return side == Side.A ? lineupA : lineupB;
    }

    /// The decks of `side`'s Lineup the other entrant banned.
    public List<String> banned(Side side) {
        return side == Side.A ? bannedA : bannedB;
    }

    /// Whether `side` still has a Ban to make.
    public boolean bansLeft(Side side) {
        return banned(side.other()).size() < format.bans();
    }

    /// Whether every Ban is made, so the Matches can begin.
    public boolean bansDone() {
        return !bansLeft(Side.A) && !bansLeft(Side.B);
    }

    /// `by` bans the deck `deck` of the other entrant's Lineup.
    ///
    /// @throws IllegalStateException    when `by` has no Ban left, or a Match was played
    /// @throws IllegalArgumentException when the other Lineup has no such deck, or it is banned already
    public Series ban(Side by, String deck) {
        if (!bansLeft(by) || !matches.isEmpty()) {
            throw new IllegalStateException(by + " has no Ban to make");
        }
        var target = by.other();
        if (lineup(target).find(deck).isEmpty() || banned(target).contains(deck)) {
            throw new IllegalArgumentException(deck + " cannot be banned from " + target + "'s Lineup");
        }
        var next = new ArrayList<>(banned(target));
        next.add(deck);
        return target == Side.A ? new Series(format, lineupA, lineupB, next, bannedB, matches)
                : new Series(format, lineupA, lineupB, bannedA, next, matches);
    }

    /// The decks `side` has still to win with: its Lineup less the Bans and the decks that won.
    public Lineup remaining(Side side) {
        var lineup = lineup(side);
        for (var deck : banned(side)) {
            lineup = lineup.without(deck);
        }
        for (var match : matches) {
            if (match.winner().equals(Optional.of(side)) && lineup.size() > 1) {
                lineup = lineup.without(match.deck(side));
            }
        }
        return lineup;
    }

    /// The Matches `side` has won.
    public int wins(Side side) {
        return (int) matches.stream().filter(match -> match.winner().equals(Optional.of(side))).count();
    }

    /// The entrant who took the Series, once it is over.
    public Optional<Side> winner() {
        for (var side : Side.values()) {
            if (wins(side) >= format.wins()) {
                return Optional.of(side);
            }
        }
        if (matches.size() >= format.maxMatches()) {
            return Optional.of(wins(Side.B) > wins(Side.A) ? Side.B : Side.A);
        }
        return Optional.empty();
    }

    public boolean over() {
        return winner().isPresent();
    }

    /// The Series with `match` played.
    ///
    /// @throws IllegalStateException    when it is over or a Ban is still to be made
    /// @throws IllegalArgumentException when an entrant played a deck it has not still to win with
    public Series play(SeriesMatch match) {
        if (over() || !bansDone()) {
            throw new IllegalStateException(over() ? "the Series is over" : "a Ban is still to be made");
        }
        for (var side : Side.values()) {
            if (remaining(side).find(match.deck(side)).isEmpty()) {
                throw new IllegalArgumentException(side + " has no deck " + match.deck(side) + " to play");
            }
        }
        var next = new ArrayList<>(matches);
        next.add(match);
        return new Series(format, lineupA, lineupB, bannedA, bannedB, next);
    }
}
