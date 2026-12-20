package io.github.digitalsmile.tavern.app.match.overlay;

import io.github.digitalsmile.tavern.app.match.view.TableSide;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// What the [Announcements] show at one instant (ADR 0046): the banner up, if any, and how far the
/// short clips have got, each as progress from 0 (just fired) to 1 (done, or never fired).
///
/// @param banner the banner and its opacity
/// @param stamps per seat, its pass plaque being stamped
/// @param coin   the coin turning over to a new turn
/// @param ignite per seat, its newest crown lighting up
/// @param compare per seat, its medallion swelling as the round's winner (ADR 0059)
public record Moment(Optional<Shown> banner, Map<TableSide, Double> stamps, double coin, Map<TableSide, Double> ignite,
                     Map<TableSide, Double> compare) {

    /// Nothing announced: every clip done.
    public static final Moment QUIET = new Moment(Optional.empty(), Map.of(), 1, Map.of());

    /// A banner and how opaque it is.
    public record Shown(Banner banner, double alpha) {
        public Shown {
            Objects.requireNonNull(banner, "banner");
        }
    }

    public Moment {
        Objects.requireNonNull(banner, "banner");
        stamps = Map.copyOf(stamps);
        ignite = Map.copyOf(ignite);
        compare = Map.copyOf(compare);
    }

    /// A moment with no medallion swelling.
    public Moment(Optional<Shown> banner, Map<TableSide, Double> stamps, double coin, Map<TableSide, Double> ignite) {
        this(banner, stamps, coin, ignite, Map.of());
    }

    public double compare(TableSide seat) {
        return compare.getOrDefault(seat, 1.0);
    }

    public double stamp(TableSide seat) {
        return stamps.getOrDefault(seat, 1.0);
    }

    public double ignite(TableSide seat) {
        return ignite.getOrDefault(seat, 1.0);
    }
}
