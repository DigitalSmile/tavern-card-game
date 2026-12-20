package io.github.digitalsmile.tavern.tournament.bracket;

import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.series.Side;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/// A league (game-flow 7.3): every pair plays one Series, round by round as the circle method schedules
/// them, and nobody is eliminated. The table orders by Series won, then Match difference, then Score, and
/// last by seed (ADR 0167).
///
/// A multiplayer league of an odd field has one [Entrant#BYE], seeded last (game-flow 7.5, ADR 0202): whoever
/// meets it rests that round. It has no row in the table.
///
/// @param seeded the entrants in seed order
/// @param played the Series played
public record League(List<Entrant> seeded, List<Played> played) implements Bracket {

    public League {
        seeded = List.copyOf(seeded);
        played = List.copyOf(played);
        if (seeded.size() < 2 || seeded.size() % 2 != 0) {
            throw new IllegalArgumentException("a league of an even number of entrants, not " + seeded.size());
        }
        if (seeded.subList(0, seeded.size() - 1).contains(Entrant.BYE)) {
            throw new IllegalArgumentException("one bye, seeded last");
        }
    }

    /// The entrants who play: all but the bye.
    private List<Entrant> playing() {
        return seeded.stream().filter(entrant -> !(entrant instanceof Entrant.Bye)).toList();
    }

    public static League of(List<Entrant> seeded) {
        return new League(seeded, List.of());
    }

    /// One line of the table.
    ///
    /// @param entrant    who
    /// @param series     the Series won
    /// @param difference the Matches won less the Matches lost
    /// @param points     the Score earned
    public record Row(Entrant entrant, int series, int difference, int points) {
    }

    @Override
    public List<Fixture> fixtures() {
        int size = seeded.size();
        var circle = new ArrayList<>(seeded);
        var fixtures = new ArrayList<Fixture>();
        for (int round = 0; round < size - 1; round++) {
            for (int slot = 0; slot < size / 2; slot++) {
                var one = circle.get(slot);
                var two = circle.get(size - 1 - slot);
                fixtures.add(seed(one) < seed(two) ? new Fixture(round, slot, one, two)
                        : new Fixture(round, slot, two, one));
            }
            circle.add(1, circle.removeLast());
        }
        return fixtures;
    }

    private boolean isPlayed(Fixture fixture) {
        return played.stream().anyMatch(done -> done.fixture().equals(fixture));
    }

    @Override
    public List<Fixture> pending() {
        var open = fixtures().stream().filter(fixture -> !fixture.bye() && !isPlayed(fixture)).toList();
        if (open.isEmpty()) {
            return open;
        }
        int round = open.getFirst().round();
        return open.stream().filter(fixture -> fixture.round() == round).toList();
    }

    @Override
    public League record(Fixture fixture, SeriesOutcome outcome) {
        if (!pending().contains(fixture)) {
            throw new IllegalArgumentException("not a pending Series: " + fixture);
        }
        var next = new ArrayList<>(played);
        next.add(new Played(fixture, outcome));
        return new League(seeded, next);
    }

    @Override
    public boolean over() {
        int size = playing().size();
        return played.size() == size * (size - 1) / 2;
    }

    /// The table as it stands.
    public List<Row> table() {
        var rows = new ArrayList<Row>();
        for (var entrant : playing()) {
            int series = 0;
            int difference = 0;
            int points = 0;
            for (var done : played) {
                if (!done.fixture().has(entrant)) {
                    continue;
                }
                var side = done.fixture().a().equals(entrant) ? Side.A : Side.B;
                series += done.outcome().winner() == side ? 1 : 0;
                difference += done.outcome().wins(side) - done.outcome().wins(side.other());
                points += done.outcome().points(side);
            }
            rows.add(new Row(entrant, series, difference, points));
        }
        rows.sort(Comparator.comparingInt(Row::series).reversed().thenComparing(Comparator.comparingInt(Row::difference)
                .reversed()).thenComparing(Comparator.comparingInt(Row::points).reversed())
                .thenComparingInt(row -> seed(row.entrant())));
        return rows;
    }

    @Override
    public List<Entrant> standings() {
        if (!over()) {
            throw new IllegalStateException("the league is not over");
        }
        return table().stream().map(Row::entrant).toList();
    }

    @Override
    public Placing placing(Entrant entrant) {
        return switch (standings().indexOf(entrant)) {
            case 0 -> Placing.WINNER;
            case 1 -> Placing.FINALIST;
            case 2, 3 -> Placing.SEMIFINALIST;
            default -> Placing.NONE;
        };
    }
}
