package io.github.digitalsmile.tavern.tournament.bracket;

import io.github.digitalsmile.tavern.tournament.cup.Entrant;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/// A knockout (game-flow 7.3): the first round pairs the seeds as a standard bracket does (1 against the
/// last, and the top two seeds on opposite halves), each round pairs the winners of neighbouring Series,
/// and losing a Series ends the Cup for that entrant.
///
/// Empty slots of a multiplayer knockout are [Entrant#BYE]s (game-flow 7.5, ADR 0202), seeded last: whoever
/// meets one goes through the first round without a Series. At most half the slots are byes, so two never meet.
///
/// @param seeded the entrants in seed order
/// @param played the Series played
public record Knockout(List<Entrant> seeded, List<Played> played) implements Bracket {

    public Knockout {
        seeded = List.copyOf(seeded);
        played = List.copyOf(played);
        int size = seeded.size();
        if (size < 2 || Integer.bitCount(size) != 1) {
            throw new IllegalArgumentException("a knockout of a power of two entrants, not " + size);
        }
        int byes = byes(seeded);
        if (byes > size / 2) {
            throw new IllegalArgumentException(byes + " byes in a knockout of " + size);
        }
        if (seeded.subList(size - byes, size).stream().anyMatch(entrant -> !(entrant instanceof Entrant.Bye))) {
            throw new IllegalArgumentException("the byes are seeded last");
        }
    }

    private static int byes(List<Entrant> seeded) {
        return (int) seeded.stream().filter(entrant -> entrant instanceof Entrant.Bye).count();
    }

    public static Knockout of(List<Entrant> seeded) {
        return new Knockout(seeded, List.of());
    }

    /// The seed positions (from 1) of a standard bracket of `size`, in bracket order: neighbours meet
    /// first, and seed `s` meets `size + 1 − s` in the first round.
    static List<Integer> order(int size) {
        var order = List.of(1);
        for (int width = 2; width <= size; width *= 2) {
            var next = new ArrayList<Integer>();
            for (int seed : order) {
                next.add(seed);
                next.add(width + 1 - seed);
            }
            order = next;
        }
        return order;
    }

    @Override
    public List<Fixture> fixtures() {
        var fixtures = new ArrayList<Fixture>();
        var standing = order(seeded.size()).stream().map(seed -> seeded.get(seed - 1)).toList();
        for (int round = 0; standing.size() > 1; round++) {
            var winners = new ArrayList<Entrant>();
            boolean complete = true;
            for (int slot = 0; slot < standing.size() / 2; slot++) {
                var fixture = fixture(round, slot, standing.get(2 * slot), standing.get(2 * slot + 1));
                fixtures.add(fixture);
                var winner = winner(fixture);
                if (winner.isPresent()) {
                    winners.add(winner.get());
                } else {
                    complete = false;
                }
            }
            if (!complete) {
                break;
            }
            standing = winners;
        }
        return fixtures;
    }

    private Fixture fixture(int round, int slot, Entrant one, Entrant two) {
        return seed(one) < seed(two) ? new Fixture(round, slot, one, two) : new Fixture(round, slot, two, one);
    }

    private Optional<SeriesOutcome> outcome(Fixture fixture) {
        return played.stream().filter(done -> done.fixture().equals(fixture)).map(Played::outcome).findFirst();
    }

    /// Who went through `fixture`: whoever met the bye, else its Series' winner once played.
    private Optional<Entrant> winner(Fixture fixture) {
        if (fixture.b() instanceof Entrant.Bye) {
            return Optional.of(fixture.a());
        }
        return outcome(fixture).map(outcome -> fixture.entrant(outcome.winner()));
    }

    @Override
    public List<Fixture> pending() {
        return fixtures().stream().filter(fixture -> winner(fixture).isEmpty()).toList();
    }

    @Override
    public Knockout record(Fixture fixture, SeriesOutcome outcome) {
        if (!pending().contains(fixture)) {
            throw new IllegalArgumentException("not a pending Series: " + fixture);
        }
        var next = new ArrayList<>(played);
        next.add(new Played(fixture, outcome));
        return new Knockout(seeded, next);
    }

    /// The rounds: 1 for two entrants, 4 for sixteen.
    int rounds() {
        return Integer.numberOfTrailingZeros(seeded.size());
    }

    @Override
    public boolean over() {
        return played.size() == seeded.size() - 1 - byes(seeded);
    }

    /// The round `entrant` lost in, or the number of rounds for the winner.
    private int reached(Entrant entrant) {
        return played.stream().filter(done -> done.fixture().has(entrant)
                        && !done.fixture().entrant(done.outcome().winner()).equals(entrant))
                .mapToInt(done -> done.fixture().round()).findFirst().orElse(rounds());
    }

    @Override
    public List<Entrant> standings() {
        requireOver();
        return seeded.stream().filter(entrant -> !(entrant instanceof Entrant.Bye))
                .sorted(Comparator.comparingInt((Entrant entrant) -> reached(entrant)).reversed()
                        .thenComparingInt(this::seed)).toList();
    }

    @Override
    public Placing placing(Entrant entrant) {
        requireOver();
        int lostIn = reached(entrant);
        int rounds = rounds();
        if (lostIn == rounds) {
            return Placing.WINNER;
        }
        if (lostIn == rounds - 1) {
            return Placing.FINALIST;
        }
        return lostIn == rounds - 2 ? Placing.SEMIFINALIST : Placing.NONE;
    }

    private void requireOver() {
        if (!over()) {
            throw new IllegalStateException("the knockout is not over");
        }
    }
}
