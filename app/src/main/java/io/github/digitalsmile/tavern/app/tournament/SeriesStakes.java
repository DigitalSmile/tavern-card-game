package io.github.digitalsmile.tavern.app.tournament;

import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;
import io.github.digitalsmile.tavern.tournament.stake.Stake;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// The Stakes of the player's Series as its page shows them (ADR 0186): the bands still to choose from and the
/// player's choice, or what the Series is played for once that is set.
///
/// @param bands   the bands both cover, the highest first; empty once the Stakes are set or when there are none
/// @param band    the band chosen
/// @param options the Stakes the player may put at that band
/// @param option  the one chosen, by its place in `options`
/// @param escrow  what the Series is played for, once set
public record SeriesStakes(List<Band> bands, Band band, List<Stake> options, int option, Optional<Escrow> escrow) {

    /// A Series without Stakes to show: a Classic one.
    public static final SeriesStakes NONE = new SeriesStakes(List.of(), Band.I, List.of(), 0, Optional.empty());

    public SeriesStakes {
        bands = List.copyOf(bands);
        Objects.requireNonNull(band, "band");
        options = List.copyOf(options);
        Objects.requireNonNull(escrow, "escrow");
    }

    /// Whether the player has a Stake to set before the first Match.
    public boolean toSet() {
        return !bands.isEmpty() && escrow.isEmpty();
    }

    /// The Stake chosen; empty without options.
    public Optional<Stake> chosen() {
        return options.isEmpty() ? Optional.empty() : Optional.of(options.get(Math.floorMod(option, options.size())));
    }
}
