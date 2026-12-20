package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.net.lobby.run.StakeView;
import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.Pair;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;
import io.github.digitalsmile.tavern.tournament.stake.ModernSeries;
import io.github.digitalsmile.tavern.tournament.stake.Stake;
import io.github.digitalsmile.tavern.tournament.stake.StakeChoices;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// The Stake step of a Series a person plays in a multiplayer `run` (game-flow 4.3, Stake per Series; ADR 0231).
///
/// - **The band** is the highest both entrants cover with the Unbound cards their Lineups hold; a person may not
///   pick a lower one, which single player alone allows. When they share none, the Series is played without
///   Stakes at full Score.
/// - **A Character** stakes at once, by its order: a card it won from this opponent, then its highest-rated.
/// - **A person** stakes one card of the band, or two of the band below, or declines: the Series is then played
///   without Stakes at half Score.
/// - **Both Stakes are shown** once both are in, before the first Match; the Series holds them until it ends.
///
/// Used on the lobby's thread only.
final class SeriesStakes {

    private final StakeChoices choices;
    private final Pair<CardStock> offered;
    private final Optional<Band> band;
    private final Map<Side, Stake> put = new EnumMap<>(Side.class);
    private Optional<Escrow> escrow = Optional.empty();

    /// @param offered    what each entrant may stake
    /// @param characters the Stake each Character side puts on a Series of a band, by side
    SeriesStakes(StakeChoices choices, Pair<CardStock> offered, Map<Side, StakeFor> characters) {
        this.choices = Objects.requireNonNull(choices, "choices");
        this.offered = Objects.requireNonNull(offered, "offered");
        var bands = choices.bands(offered.a(), offered.b());
        band = bands.stream().findFirst();
        if (band.isEmpty()) {
            escrow = Optional.of(new Escrow.Unstaked(Escrow.Why.NO_SHARED_BAND));
            return;
        }
        characters.forEach((side, stake) -> put(side, Optional.of(stake.at(band.get()))));
    }

    private SeriesStakes(StakeChoices choices, Escrow settled) {
        this.choices = Objects.requireNonNull(choices, "choices");
        offered = new Pair<>(CardStock.EMPTY, CardStock.EMPTY);
        band = settled instanceof Escrow.Held held ? Optional.of(held.band()) : Optional.empty();
        escrow = Optional.of(settled);
    }

    /// The Stake step of a Series taken up after a pause (ADR 0232), settled before it as `escrow`.
    static SeriesStakes settled(StakeChoices choices, Escrow escrow) {
        return new SeriesStakes(choices, escrow);
    }

    /// The Stake step of `fixture`'s Series on `lineups`, as `holdings` stand when it begins.
    static SeriesStakes open(ModernSeries modern, Holdings holdings, Fixture fixture, Pair<Lineup> lineups) {
        var characters = new EnumMap<Side, StakeFor>(Side.class);
        for (var side : Side.values()) {
            if (fixture.entrant(side) instanceof Entrant.Seated(var character)) {
                var opponent = fixture.entrant(side.other());
                characters.put(side, band -> modern.stake(holdings, character, lineups.get(side), opponent, band));
            }
        }
        return new SeriesStakes(modern.choices(), Pair.of(side -> modern.offered(holdings, fixture.entrant(side),
                lineups.get(side))), characters);
    }

    /// The Stake a Character puts on a Series of a band.
    @FunctionalInterface
    interface StakeFor {

        Stake at(Band band);
    }

    /// Whether the Series' Stakes are settled: both held, or none.
    boolean settled() {
        return escrow.isPresent();
    }

    /// What the Series is played for, once settled.
    Optional<Escrow> escrow() {
        return escrow;
    }

    /// Whether `side` has staked or declined.
    boolean chosen(Side side) {
        return settled() || put.containsKey(side);
    }

    /// `side` stakes `stake`, or declines when empty; false when it may not: the Stakes are settled, it has
    /// staked already, or `stake` is no Stake of the band out of what it offers.
    boolean put(Side side, Optional<Stake> stake) {
        if (chosen(side)) {
            return false;
        }
        if (stake.isEmpty()) {
            escrow = Optional.of(new Escrow.Unstaked(Escrow.Why.DECLINED));
            return true;
        }
        if (!choices.valid(stake.get(), band.orElseThrow(), offered.get(side))) {
            return false;
        }
        put.put(side, stake.get());
        if (put.size() == 2) {
            escrow = Optional.of(new Escrow.Held(band.get(), put.get(Side.A), put.get(Side.B)));
        }
        return true;
    }

    /// The time to stake ran out: whoever has not staked puts the cheapest Stake they may.
    void timeout() {
        for (var side : Side.values()) {
            if (!chosen(side)) {
                put(side, choices.cheapest(band.orElseThrow(), offered.get(side)));
            }
        }
    }

    /// The Stakes as `you` see them: the other's offer hidden, their Stake too until both are in.
    StakeView view(Side you) {
        var options = band.map(found -> choices.options(found, offered.get(you))).orElse(List.of());
        return new StakeView(band, offered.get(you), options, Optional.ofNullable(put.get(you)),
                Pair.of(this::chosen), escrow);
    }
}
