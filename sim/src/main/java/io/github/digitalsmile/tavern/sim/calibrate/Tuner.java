package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.ai.tree.Budget;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.sim.calibrate.progress.Progress;
import io.github.digitalsmile.tavern.sim.calibrate.schedule.GameCost;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.ToDoubleBiFunction;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;

/// Moves each Character along the [Ladder] until it sits in its Tier's band (game-flow 2.5: "Budget
/// and noise are tuned until each Character sits in its band", ADR 0107). A round plays the round-robin
/// at the current rungs (replaying only the pairs whose rungs changed), fits and shifts the ratings, and
/// moves every Character off the part of its band the tuning aims at ([Bands#offAim], ADR 0206) to the rung
/// whose estimated Elo ([Ladder.Rung#elo]) is as far above or below its own as the band's middle is from its
/// rating. Each round can be kept as a [Checkpoint], and a
/// run resumes from one, replaying only the pairs of a Character whose rung now stands for another
/// Budget.
public final class Tuner {


    private final Engine engine;
    private final CardCatalog catalog;
    private final List<CharacterProfile> characters;
    private final Progress progress;

    public Tuner(Engine engine, CardCatalog catalog, List<CharacterProfile> characters) {
        this(engine, catalog, characters, Progress.NONE);
    }

    /// A tuner whose round-robins tell `progress` how far they have got.
    public Tuner(Engine engine, CardCatalog catalog, List<CharacterProfile> characters, Progress progress) {
        this.progress = progress;
        this.engine = engine;
        this.catalog = catalog;
        this.characters = List.copyOf(characters);
    }

    /// One round's result.
    ///
    /// @param levels  the rungs played at
    /// @param budgets the Budgets those rungs stood for
    /// @param elo     the shifted ratings
    /// @param shift   the shift
    /// @param tally   the round-robin's games
    public record Step(int[] levels, List<Budget> budgets, double[] elo, double shift, Tally tally) {

        /// How many Characters lie outside their band.
        public int outside(List<CharacterProfile> characters) {
            return count(characters, (elo, tier) -> tier.outside(elo));
        }

        /// How many Characters lie off the part of their band the tuning aims at: outside it, or inside within
        /// [Bands#MARGIN] of an edge.
        public int offAim(List<CharacterProfile> characters) {
            return count(characters, Bands::offAim);
        }

        private int count(List<CharacterProfile> characters, ToDoubleBiFunction<Double, StrengthTier> distance) {
            int count = 0;
            for (int i = 0; i < elo.length; i++) {
                count += distance.applyAsDouble(elo[i], characters.get(i).tier()) > 0 ? 1 : 0;
            }
            return count;
        }
    }

    /// The Characters as entrants, each on the rung `levels` gives it.
    public List<Contestant> entrants(int[] levels) {
        var entrants = new ArrayList<Contestant>();
        for (int i = 0; i < characters.size(); i++) {
            var character = characters.get(i).withBudget(Ladder.rung(levels[i]));
            entrants.add(new Contestant(character.id(), character.deck().id(), character.deck().deck(catalog),
                    (match, seed) -> character.agent(match, seed), GameCost.of(character.budget())));
        }
        return entrants;
    }

    /// A round at `levels`, every pair played.
    public Step round(int[] levels, int matches, long seed, Consumer<String> log) {
        return round(levels, matches, seed, log, null);
    }

    /// A round at `levels` that plays only the pairs with a Character whose Budget differs from `last`'s
    /// and keeps `last`'s games for the others: a pair's games depend on its two Budgets alone.
    public Step round(int[] levels, int matches, long seed, Consumer<String> log, Step last) {
        var robin = new RoundRobin(engine, entrants(levels), progress);
        var budgets = budgets(levels);
        Tally tally;
        if (last == null) {
            tally = robin.run(matches, seed, _ -> {
            });
        } else {
            BiPredicate<Integer, Integer> changed = (i, j) -> !budgets.get(i).equals(last.budgets().get(i))
                    || !budgets.get(j).equals(last.budgets().get(j));
            tally = last.tally().merge(robin.run(matches, seed, _ -> {
            }, changed), changed);
        }
        var step = step(levels, budgets, tally);
        log.accept(table(step));
        return step;
    }

    /// The step `tally`'s games give, fitted and shifted.
    Step step(int[] levels, List<Budget> budgets, Tally tally) {
        var fitted = EloFit.fit(tally);
        var tiers = characters.stream().map(CharacterProfile::tier).toList();
        double shift = Bands.shift(fitted, tiers);
        double[] elo = new double[fitted.length];
        for (int i = 0; i < elo.length; i++) {
            elo[i] = fitted[i] + shift;
        }
        return new Step(levels.clone(), budgets, elo, shift, tally);
    }

    /// The step a checkpoint kept.
    ///
    /// @throws IllegalArgumentException when it is of other Characters
    public Step step(Checkpoint checkpoint) {
        if (!checkpoint.tally().names().equals(characters.stream().map(CharacterProfile::id).toList())) {
            throw new IllegalArgumentException("the checkpoint is of other Characters");
        }
        return step(checkpoint.levels(), checkpoint.budgets(), checkpoint.tally());
    }

    /// The Budgets of `levels`' rungs.
    static List<Budget> budgets(int[] levels) {
        return IntStream.of(levels).mapToObj(Ladder::rung).toList();
    }

    /// The rungs after `step` alone: each Character off its aim towards its band's middle.
    public int[] next(Step step) {
        var brackets = brackets();
        brackets.record(step.levels(), step.elo());
        return next(step, brackets);
    }

    /// The rungs after `step`: each Character off its aim towards its band's middle, within what
    /// `brackets` has learned of its rungs (ADR 0148).
    public int[] next(Step step, Brackets brackets) {
        int[] levels = step.levels().clone();
        for (int i = 0; i < levels.length; i++) {
            var tier = characters.get(i).tier();
            double elo = step.elo()[i];
            if (Bands.offAim(elo, tier) > 0) {
                levels[i] = brackets.narrow(i, Ladder.toward(levels[i], middle(tier) - elo));
            }
        }
        return levels;
    }

    /// No rung measured yet for these Characters.
    public Brackets brackets() {
        return new Brackets(characters.stream().map(CharacterProfile::tier).toList());
    }

    /// Up to `rounds` rounds from `levels`, stopping once every Character sits on its aim; every round.
    /// Each step stays within the rungs the rounds so far have bracketed ([Brackets]).
    public List<Step> tune(int[] levels, int rounds, int matches, long seed, Consumer<String> log) {
        return tune(levels, null, 0, rounds, matches, seed, log, (_, _) -> {
        });
    }

    /// Rounds `from + 1` to `rounds` from `levels`, keeping the games of `last` (`null` for none) whose
    /// Budgets did not change, stopping once every Character sits on its aim; `each` hears every round
    /// with its number. Returns every round played.
    public List<Step> tune(int[] levels, Step last, int from, int rounds, int matches, long seed, Consumer<String> log,
                           RoundListener each) {
        var steps = new ArrayList<Step>();
        int[] current = levels.clone();
        var previous = last;
        var brackets = brackets();
        if (last != null) {
            brackets.record(last.levels(), last.elo());
        }
        for (int round = from; round < rounds; round++) {
            log.accept("round " + (round + 1) + " of " + rounds);
            var step = round(current, matches, seed, log, previous);
            steps.add(step);
            each.played(round + 1, step);
            if (step.offAim(characters) == 0) {
                break;
            }
            brackets.record(step.levels(), step.elo());
            previous = step;
            current = next(step, brackets);
        }
        return steps;
    }

    /// Hears each round a [#tune] plays.
    @FunctionalInterface
    public interface RoundListener {

        /// Round `round` (from 1) gave `step`.
        void played(int round, Step step);
    }

    /// `step` kept as round `round` of a run of `matches` games per pair from `seed`.
    public static Checkpoint checkpoint(int round, int matches, long seed, Step step) {
        return new Checkpoint(round, matches, seed, step.levels(), step.budgets(), step.tally());
    }

    /// The step as lines: each Character's Tier, rung, rating, points and whether it is in its band (`in`),
    /// outside it (`OUT`), or inside it within [Bands#MARGIN] of an edge (`edge`).
    public String table(Step step) {
        var lines = new StringBuilder("shift " + Math.round(step.shift()) + ", failures " + step.tally().failures()
                + ", outside " + step.outside(characters) + ", near an edge "
                + (step.offAim(characters) - step.outside(characters)) + "\n");
        for (int i = 0; i < characters.size(); i++) {
            var character = characters.get(i);
            int games = step.tally().games(i);
            lines.append(String.format("  %-24s %s rung %2d  elo %6.0f  %5.1f%%  %s%n", character.id(), character.tier(),
                    step.levels()[i], step.elo()[i], games == 0 ? 0 : 100 * step.tally().points(i) / games,
                    place(step.elo()[i], character.tier())));
        }
        return lines.toString();
    }

    /// `OUT` outside `tier`'s band, `edge` inside it off the aim, `in` on the aim.
    static String place(double elo, StrengthTier tier) {
        if (tier.outside(elo) > 0) {
            return "OUT";
        }
        return Bands.offAim(elo, tier) > 0 ? "edge" : "in";
    }

    /// The rungs to start from: [Ladder#START] for the strongest Tier, and for each other Tier the rung as far
    /// below as its band's middle lies below the strongest's.
    public int[] start() {
        return start(Map.of());
    }

    /// The rungs to start from when the decks' strengths are known (`decks`, by deck id; 1500 the
    /// average): each Character as far below [Ladder#START] as its band's middle less its deck's strength lies
    /// below the highest such target, so a Character on a strong deck starts lower.
    public int[] start(Map<String, Double> decks) {
        double[] targets = characters.stream().mapToDouble(character -> middle(character.tier())
                - (decks.getOrDefault(character.deck().id(), 1500.0) - 1500)).toArray();
        double highest = DoubleStream.of(targets).max().orElseThrow();
        return DoubleStream.of(targets).mapToInt(target -> Ladder.toward(Ladder.START, target - highest)).toArray();
    }

    /// The middle of `tier`'s band; T5's open band is taken as wide as the others.
    static double middle(StrengthTier tier) {
        return (tier.low() + tier.high()) / 2.0;
    }
}
