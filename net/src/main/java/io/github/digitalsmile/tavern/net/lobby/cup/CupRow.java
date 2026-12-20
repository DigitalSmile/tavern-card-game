package io.github.digitalsmile.tavern.net.lobby.cup;

import io.github.digitalsmile.tavern.tournament.bracket.Placing;

import java.util.Objects;
import java.util.Optional;

/// One line of a multiplayer Cup's table (game-flow scenario 5: "The table lists Score and Cup bonus for people
/// and Characters alike"; ADR 0202).
///
/// @param entrant    an index of [CupView#entrants]
/// @param series     the Series won
/// @param difference the Matches won less the Matches lost
/// @param points     the Score earned in the Cup's Series
/// @param placing    where they finished, once the Cup is over
/// @param bonus      their Cup bonus, once the Cup is over
public record CupRow(int entrant, int series, int difference, int points, Optional<Placing> placing, int bonus) {

    public CupRow {
        Objects.requireNonNull(placing, "placing");
    }
}
