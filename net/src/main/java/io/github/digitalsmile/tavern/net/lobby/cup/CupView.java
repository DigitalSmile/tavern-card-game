package io.github.digitalsmile.tavern.net.lobby.cup;

import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// A multiplayer Cup as one client sees it (game-flow 7.5, ADR 0202): its entrants in seed order, every Series
/// scheduled so far, and the table. Sent on every change.
///
/// @param bracket  knockout or league
/// @param format   every Series' format
/// @param entrants the entrants in seed order, the byes left out
/// @param series   every Series scheduled so far, round by round; [CupSeries] numbers them for a spectator's
///                 `Watch`
/// @param table    the table: a league's order, a knockout's seeds, the standings once over
/// @param you      the client's entrant, −1 for a spectator
/// @param over     whether every Series is played
/// @param pot      in a `run` with Stakes, its Pot (ADR 0231)
public record CupView(BracketKind bracket, SeriesFormat format, List<CupEntrant> entrants, List<CupSeries> series,
                      List<CupRow> table, int you, boolean over, Optional<CupPot> pot) {

    public CupView {
        Objects.requireNonNull(bracket, "bracket");
        Objects.requireNonNull(format, "format");
        entrants = List.copyOf(entrants);
        series = List.copyOf(series);
        table = List.copyOf(table);
        Objects.requireNonNull(pot, "pot");
        if (you < -1 || you >= entrants.size()) {
            throw new IllegalArgumentException("entrant " + you + " of " + entrants.size());
        }
    }
}
