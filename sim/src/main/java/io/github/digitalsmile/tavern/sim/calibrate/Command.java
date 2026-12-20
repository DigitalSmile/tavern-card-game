package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.ai.tree.Budget;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.NeutralProfile;
import io.github.digitalsmile.tavern.roster.deck.DeckFile;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.sim.calibrate.inputs.DeckInputs;
import io.github.digitalsmile.tavern.sim.calibrate.progress.Progress;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.TreeMap;

/// A calibration command, as [CalibrationMain]'s arguments name it: [#parse(String[])] reads the
/// arguments into one record per subcommand, and [#run(Session)] plays it. The commands and their
/// arguments are listed on [CalibrationMain]; an argument left out takes its default (20 games per pair,
/// 8 games per deck, seed 1, 10 rounds, the files under `/tmp`).
sealed interface Command {

    /// What a command runs on: the cards, the engine, the roster's Characters, where progress goes, and
    /// when the run started ([System#nanoTime()]).
    record Session(CardData data, Engine engine, List<CharacterProfile> characters, Progress progress,
                   long started) {
    }

    /// The word that names it on the command line.
    String word();

    /// Runs it on `session`; a check that fails exits the process with status 1.
    void run(Session session) throws IOException;

    /// The command `args` give: the first argument names it (`measure` when there is none), the rest
    /// are its own.
    ///
    /// @throws IllegalArgumentException for an unknown command or a command short of arguments
    /// @throws NumberFormatException    for a count or a seed that is not a number
    static Command parse(String[] args) {
        var word = args.length > 0 ? args[0] : "measure";
        // the commands whose first argument is the games per pair
        boolean counted = switch (word) {
            case "tune", "measure", "decks", "all", "bench" -> true;
            default -> false;
        };
        int matches = counted && args.length > 1 ? Integer.parseInt(args[1]) : 20;
        return switch (word) {
            case "tune" -> new Tune(matches, longAt(args, 2, 1), intAt(args, 3, 10), pathAt(args, 4, "/tmp/tune.json"),
                    args.length > 5 ? Tune.Start.parse(args[5]) : new Tune.Tiers());
            case "apply" -> new Apply(pathAt(args, 1, "/tmp/tune.json"));
            case "ladder" -> new Climb(intAt(args, 1, 8), longAt(args, 2, 1), intAt(args, 3, 0),
                    intAt(args, 4, Ladder.RUNGS.size() - 1));
            case "probe" -> {
                if (args.length < 3) {
                    throw new IllegalArgumentException("probe a b [games per deck] [seed] [decks]");
                }
                yield new Mirror(BudgetSpec.parse(args[1]), BudgetSpec.parse(args[2]), intAt(args, 3, 8),
                        longAt(args, 4, 1),
                        args.length > 5 ? Optional.of(List.of(args[5].split(","))) : Optional.empty());
            }
            case "bench" -> {
                if (args.length < 5) {
                    throw new IllegalArgumentException("bench games seed ratings.json deck.json…");
                }
                yield new Bench(matches, Long.parseLong(args[2]), Path.of(args[3]),
                        Arrays.stream(args, 4, args.length).map(Path::of).toList());
            }
            case "measure" -> new Measure(matches, longAt(args, 2, 1), pathAt(args, 3, "/tmp/measure.json"),
                    args.length > 4 ? Optional.of(Path.of(args[4])) : Optional.empty());
            case "decks" -> new Decks(matches, longAt(args, 2, 1), pathAt(args, 3, "/tmp/decks.json"));
            case "check-decks" -> new CheckDecks(pathAt(args, 1, "/tmp/decks.json"));
            case "all" -> new All(matches, intAt(args, 2, matches), longAt(args, 3, 1),
                    pathAt(args, 4, "/tmp/calibration.json"),
                    args.length > 5 && !args[5].equals("-") ? Optional.of(Path.of(args[5])) : Optional.empty(),
                    args.length > 6 ? Optional.of(Path.of(args[6])) : Optional.empty());
            case "check" -> new Check();
            default -> throw new IllegalArgumentException("no calibration command " + word);
        };
    }

    private static int intAt(String[] args, int index, int fallback) {
        return args.length > index ? Integer.parseInt(args[index]) : fallback;
    }

    private static long longAt(String[] args, int index, long fallback) {
        return args.length > index ? Long.parseLong(args[index]) : fallback;
    }

    private static Path pathAt(String[] args, int index, String fallback) {
        return Path.of(args.length > index ? args[index] : fallback);
    }

    /// The session's Characters, thinking with the Budgets a `tune` wrote to `tuned` if given.
    private static List<CharacterProfile> players(Session session, Optional<Path> tuned) throws IOException {
        return tuned.isPresent()
                ? CalibrationMain.withTuned(session.characters(), CalibrationMain.tuned(JsonReader.read(tuned.get())))
                : session.characters();
    }

    /// `tune [matches] [seed] [rounds] [out] [start]`: moves the Characters along the [Ladder] until
    /// each sits on its aim inside its band, writing every round to `out` and a [Checkpoint] beside it
    /// (`out.checkpoint`).
    ///
    /// @param start where the Characters start
    record Tune(int matches, long seed, int rounds, Path out, Start start) implements Command {

        /// Where a tuning starts.
        sealed interface Start {

            /// `resume` or `more` ([CalibrationMain#lastRound]), a `decks` run's output (`….json`), or
            /// comma-separated rungs.
            ///
            /// @throws NumberFormatException for a rung that is not a number
            static Start parse(String text) {
                if (text.equals("resume") || text.equals("more")) {
                    return new Resume(text);
                }
                if (text.endsWith(".json")) {
                    return new FromDecks(Path.of(text));
                }
                return new Rungs(Arrays.stream(text.split(",")).map(Integer::valueOf).toList());
            }
        }

        /// From the rungs of the Characters' Tiers alone ([Tuner#start()]).
        record Tiers() implements Start {
        }

        /// From the given rungs, in the roster's order.
        record Rungs(List<Integer> levels) implements Start {

            public Rungs {
                levels = List.copyOf(levels);
            }
        }

        /// From rungs that allow for the decks' strengths a `decks` run wrote to `file`
        /// ([Tuner#start(java.util.Map)]).
        record FromDecks(Path file) implements Start {
        }

        /// From the checkpoint: up to the round `rounds` (`resume`) or `rounds` more (`more`).
        record Resume(String how) implements Start {
        }

        @Override
        public String word() {
            return "tune";
        }

        @Override
        public void run(Session session) throws IOException {
            var characters = session.characters();
            var tuner = new Tuner(session.engine(), session.data().pool(), characters, session.progress());
            var kept = out.resolveSibling(out.getFileName() + ".checkpoint");
            int[] levels;
            Tuner.Step last = null;
            int from = 0;
            int until = rounds;
            switch (start) {
                case Resume(var how) -> {
                    var checkpoint = Checkpoint.read(kept);
                    if (checkpoint.matches() != matches || checkpoint.seed() != seed) {
                        throw new IllegalArgumentException("the checkpoint played " + checkpoint.matches()
                                + " games per pair from seed " + checkpoint.seed());
                    }
                    last = tuner.step(checkpoint);
                    from = checkpoint.round();
                    until = CalibrationMain.lastRound(how, rounds, from);
                    levels = last.offAim(characters) == 0 ? last.levels() : tuner.next(last);
                    IO.println("resumed after round " + from + ", at most " + until + " rounds");
                }
                case FromDecks(var file) -> levels = tuner.start(CalibrationMain.deckRatings(file));
                case Rungs(var rungs) -> levels = rungs.stream().mapToInt(Integer::intValue).toArray();
                case Tiers() -> levels = tuner.start();
            }
            tuner.tune(levels, last, from, until, matches, seed, IO::println, (round, step) -> {
                try {
                    Tuner.checkpoint(round, matches, seed, step).write(kept);
                    CalibrationMain.write(out, CalibrationMain.characters(characters, step.levels(), step.elo(),
                            step.tally(), matches, seed));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        }
    }

    /// `apply [tune output]`: writes the Budgets a `tune` found into the roster's Character files
    /// ([BudgetFiles#characters()]).
    record Apply(Path tuned) implements Command {

        @Override
        public String word() {
            return "apply";
        }

        @Override
        public void run(Session session) throws IOException {
            var budgets = CalibrationMain.tuned(JsonReader.read(tuned));
            BudgetFiles.apply(BudgetFiles.characters(), budgets);
            IO.println("applied " + budgets.size() + " Budgets to " + BudgetFiles.characters());
        }
    }

    /// `ladder [games per deck] [seed] [from] [to]`: each rung of the [Ladder] from `from` to `to`
    /// against the one below it, in [Probe]s, and the Elo each then has, anchored at `from`'s.
    record Climb(int games, long seed, int from, int to) implements Command {

        @Override
        public String word() {
            return "ladder";
        }

        @Override
        public void run(Session session) {
            var probe = new Probe(session.engine(), session.data().pool(), DeckPool.standard().all(),
                    session.progress());
            double elo = Ladder.elo(from);
            IO.println(String.format(Locale.ROOT, "rung %2d %-30s %6.0f", from, BudgetSpec.format(Ladder.rung(from)),
                    elo));
            for (int level = from + 1; level <= to; level++) {
                var result = probe.run(Ladder.rung(level), Ladder.rung(level - 1), games, seed);
                elo += result.elo();
                IO.println(String.format(Locale.ROOT,
                        "rung %2d %-30s %6.0f   %+5.0f ± %.0f over the rung below, %d failed",
                        level, BudgetSpec.format(Ladder.rung(level)), elo, result.elo(), result.error(),
                        result.failures()));
            }
        }
    }

    /// `probe a b [games per deck] [seed] [decks]`: the neutral Profile with Budget `a` against itself
    /// with `b` ([BudgetSpec]) in mirror matches on every Predefined deck or the given ones.
    ///
    /// @param decks the ids of the decks played on; empty for every Predefined deck
    record Mirror(Budget a, Budget b, int games, long seed, Optional<List<String>> decks) implements Command {

        public Mirror {
            decks = decks.map(List::copyOf);
        }

        @Override
        public String word() {
            return "probe";
        }

        @Override
        public void run(Session session) {
            var played = decks.isPresent() ? decks.get().stream()
                    .map(id -> DeckPool.standard().find(id)
                            .orElseThrow(() -> new IllegalArgumentException("no deck " + id)))
                    .toList() : DeckPool.standard().all();
            var result = new Probe(session.engine(), session.data().pool(), played, session.progress())
                    .run(a, b, games, seed);
            IO.println(String.format(Locale.ROOT, "%s vs %s: %.3f (%+.0f ± %.0f Elo) in %d games, %d failed, %.0f s",
                    BudgetSpec.format(a), BudgetSpec.format(b), result.score(), result.elo(),
                    result.error(), result.games(), result.failures(),
                    (System.nanoTime() - session.started()) / 1e9));
        }
    }

    /// `bench games seed ratings.json deck.json…`: each deck file against the pool's decks
    /// ([DeckBench]), rated against the deck ratings a `decks` run wrote, with its cards' ratings.
    record Bench(int matches, long seed, Path ratings, List<Path> decks) implements Command {

        public Bench {
            decks = List.copyOf(decks);
        }

        @Override
        public String word() {
            return "bench";
        }

        @Override
        public void run(Session session) throws IOException {
            var rated = CalibrationMain.deckRatings(ratings);
            var variants = new ArrayList<DeckBench.Variant>();
            for (var file : decks) {
                var label = file.getFileName().toString().replace(".json", "");
                variants.add(new DeckBench.Variant(label, DeckFile.read(JsonReader.read(file))));
            }
            var bench = new DeckBench(session.engine(), session.data().pool(), DeckPool.standard().all(),
                    session.progress());
            for (var result : bench.run(variants, rated, NeutralProfile.BUDGET, matches, seed)) {
                var against = new StringBuilder();
                result.byDeck().forEach((id, score) -> against.append(String.format(Locale.ROOT, " %s:%.0f", id,
                        100 * score)));
                var cards = new StringBuilder();
                new TreeMap<>(result.cards()).forEach((card, rating) -> cards.append(String.format(Locale.ROOT,
                        " %d:%+.0f", card, rating)));
                IO.println(String.format(Locale.ROOT, "%-24s %5.0f  %5.1f%% of %d |%s%n  cards%s", result.label(),
                        result.rating(), 100 * result.points() / Math.max(1, result.games()), result.games(),
                        against, cards));
            }
            IO.println(String.format(Locale.ROOT, "%.0f s", (System.nanoTime() - session.started()) / 1e9));
        }
    }

    /// `measure [matches] [seed] [out] [tune output]`: one round-robin of the Characters at their own
    /// Budgets, or at those a `tune` wrote.
    record Measure(int matches, long seed, Path out, Optional<Path> tuned) implements Command {

        @Override
        public String word() {
            return "measure";
        }

        @Override
        public void run(Session session) throws IOException {
            var measured = players(session, tuned);
            CalibrationMain.write(out, CalibrationMain.measure(session.engine(), session.data(), measured, matches,
                    seed, session.progress()));
        }
    }

    /// `decks [matches] [seed] [out]`: one round-robin of a neutral Profile on every Predefined deck,
    /// with the [DeckInputs] it was played on.
    record Decks(int matches, long seed, Path out) implements Command {

        @Override
        public String word() {
            return "decks";
        }

        @Override
        public void run(Session session) throws IOException {
            CalibrationMain.write(out, CalibrationMain.decks(session.engine(), session.data(), matches, seed,
                    session.progress(), DeckInputs.current()));
        }
    }

    /// `check-decks [decks output]`: whether a `decks` run still stands for this dump, deck pool and
    /// code (ADR 0175); exits with 1 and says why when not.
    record CheckDecks(Path file) implements Command {

        @Override
        public String word() {
            return "check-decks";
        }

        @Override
        public void run(Session session) throws IOException {
            var stale = DeckInputs.stale(JsonReader.read(file), DeckInputs.current());
            if (stale.isPresent()) {
                IO.println(file + " cannot be used: " + stale.get());
                System.exit(1);
            }
            IO.println(file + " was played on these cards, decks and code");
        }
    }

    /// `all [matches] [deck matches] [seed] [out] [tune output | -] [decks output]`: `measure` and
    /// `decks`, written together as the roster's `calibration.json`; with a `decks` run's output its
    /// decks are taken from there instead of played again.
    record All(int matches, int deckMatches, long seed, Path out, Optional<Path> tuned, Optional<Path> decks)
            implements Command {

        @Override
        public String word() {
            return "all";
        }

        @Override
        public void run(Session session) throws IOException {
            var players = players(session, tuned);
            var played = decks.isPresent() ? Optional.of(CalibrationMain.playedDecks(decks.get()))
                    : Optional.<JsonObject>empty();
            var measured = CalibrationMain.measure(session.engine(), session.data(), players, matches, seed,
                    session.progress()).asObject();
            var deckRun = played.isPresent() ? played.get()
                    : CalibrationMain.decks(session.engine(), session.data(), deckMatches, seed, session.progress(),
                    DeckInputs.current()).asObject();
            CalibrationMain.write(out, CalibrationMain.all(measured, deckRun, matches, seed));
        }
    }

    /// `check`: whether the installed calibration meets M10's exit criterion ([CalibrationCheck]); lists
    /// the Characters outside their bands and exits with 1 when it does not.
    record Check() implements Command {

        @Override
        public String word() {
            return "check";
        }

        @Override
        public void run(Session session) {
            var check = CalibrationCheck.of(Calibration.standard(), session.characters(),
                    DeckPool.standard().all().stream().map(PredefinedDeck::id).toList());
            check.lines().forEach(IO::println);
            if (!check.passed()) {
                System.exit(1);
            }
        }
    }
}
