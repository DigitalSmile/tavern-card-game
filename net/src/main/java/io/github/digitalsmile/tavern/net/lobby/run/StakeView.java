package io.github.digitalsmile.tavern.net.lobby.run;

import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.tournament.series.Pair;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;
import io.github.digitalsmile.tavern.tournament.stake.Stake;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// The Stake of a Series of a multiplayer `run` as one of its people sees it (game-flow 4.3, Stake per Series:
/// "Both Stakes are shown before the first coin toss and held in escrow"; ADR 0231). The band is the highest both
/// entrants cover; what the other offers stays hidden, and their Stake until both are in.
///
/// @param band    the band of the Stakes; empty when the two share none, and the Series has no Stake
/// @param offered the cards the viewer may stake: their Unbound cards a deck of their Lineup holds
/// @param options the Stakes the viewer may put, the cheapest first
/// @param yours   the viewer's Stake once put
/// @param chosen  whether each entrant has staked or declined
/// @param escrow  what the Series is played for, once settled
public record StakeView(Optional<Band> band, CardStock offered, List<Stake> options, Optional<Stake> yours,
                        Pair<Boolean> chosen, Optional<Escrow> escrow) {

    public StakeView {
        Objects.requireNonNull(band, "band");
        Objects.requireNonNull(offered, "offered");
        options = List.copyOf(options);
        Objects.requireNonNull(yours, "yours");
        Objects.requireNonNull(chosen, "chosen");
        Objects.requireNonNull(escrow, "escrow");
    }
}
