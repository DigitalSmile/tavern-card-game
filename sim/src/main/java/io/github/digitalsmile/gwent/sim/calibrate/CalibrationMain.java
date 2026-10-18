package io.github.digitalsmile.gwent.sim.calibrate;

import io.github.digitalsmile.gwent.ai.tree.Budget;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.data.DataFile;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.json.JsonNumber;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.json.io.JsonWriter;
import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckFile;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.roster.store.RosterFiles;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.sim.calibrate.inputs.DeckInputs;
import io.github.digitalsmile.gwent.sim.calibrate.progress.ConsoleProgress;
import io.github.digitalsmile.gwent.sim.calibrate.progress.Progress;
import io.github.digitalsmile.gwent.sim.calibrate.schedule.GameCost;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/// The calibration of game-flow 2.5 (ADR 0107), run with `./gradlew :sim:calibrate --args='…'`:
///
/// - `tune [matches] [seed] [rounds] [out] [rungs | decks.json | resume]`: moves the Characters along the
///   [Ladder] from the given rungs (comma-separated, in the roster's order), from rungs that allow for the
///   decks' strengths a `decks` run wrote ([Tuner#start(Map)]), or from the Tiers' alone, until
///   each sits on its aim inside its band ([Bands#offAim]), printing every round and writing it, with a
///   [Checkpoint] beside it (`out.checkpoint`); `resume` goes on from that checkpoint;
/// - `apply [tune output]`: writes the Budgets a `tune` found into the roster's Character files
///   ([BudgetFiles#characters()]);
/// - `ladder [games per deck] [seed] [from] [to]`: each rung of the [Ladder] from `from` to `to` against
///   the one below it, in [Probe]s, and the Elo each then has, anchored at `from`'s;
/// - `probe a b [games per deck] [seed] [decks]`: the neutral Profile with Budget `a` against itself with
///   `b` ([BudgetSpec]) in mirror matches on every Predefined deck or the comma-separated ones given;
/// - `bench games seed ratings.json deck.json…`: each deck file against the pool's decks ([DeckBench]),
///   rated against the deck ratings a `decks` run wrote, with its cards' ratings;
/// - `measure [matches] [seed] [out] [tune output]`: one round-robin of the Characters at their own
///   Budgets, or at those a `tune` wrote;
/// - `decks [matches] [seed] [out]`: one round-robin of a neutral Profile on every Predefined deck, for
///   the decks' strength and the card ratings per archetype, with the [DeckInputs] it was played on;
/// - `check-decks [decks output]`: whether a `decks` run still stands for this dump, deck pool and code
///   (ADR 0175); exits with 1 and says why when not;
/// - `all [matches] [deck matches] [seed] [out] [tune output | -] [decks output]`: `measure` and `decks`,
///   written together as the roster's `calibration.json`; with a `decks` run's output its decks are
///   taken from there, games per pair and seed included, instead of played again;
/// - `check`: whether the installed calibration meets M10's exit criterion ([CalibrationCheck]); lists the
///   Characters outside their bands and exits with 1 when it does not.
public final class CalibrationMain {

    private CalibrationMain() {
    }

    static void main(String[] args) throws IOException {
        var command = args.length > 0 ? args[0] : "measure";
        long started = System.nanoTime();
        header(args);
        var data = CardData.standard();
        var engine = new Engine(ScriptRegistry.standard(), data.pool());
        var characters = Roster.standard().all();
        var progress = new ConsoleProgress(IO::println);
        // the commands whose first argument is the games per pair
        boolean counted = switch (command) {
            case "tune", "measure", "decks", "all", "bench" -> true;
            default -> false;
        };
        int matches = counted && args.length > 1 ? Integer.parseInt(args[1]) : 20;
        switch (command) {
            case "tune" -> {
                long seed = args.length > 2 ? Long.parseLong(args[2]) : 1;
                int rounds = args.length > 3 ? Integer.parseInt(args[3]) : 10;
                var tuner = new Tuner(engine, data.pool(), characters, progress);
                var out = path(args, 4, "/tmp/tune.json");
                var kept = out.resolveSibling(out.getFileName() + ".checkpoint");
                int[] start;
                Tuner.Step last = null;
                int from = 0;
                if (args.length > 5 && (args[5].equals("resume") || args[5].equals("more"))) {
                    var checkpoint = Checkpoint.read(kept);
                    if (checkpoint.matches() != matches || checkpoint.seed() != seed) {
                        throw new IllegalArgumentException("the checkpoint played " + checkpoint.matches()
                                + " games per pair from seed " + checkpoint.seed());
                    }
                    last = tuner.step(checkpoint);
                    from = checkpoint.round();
                    rounds = lastRound(args[5], rounds, from);
                    start = last.offAim(characters) == 0 ? last.levels() : tuner.next(last);
                    IO.println("resumed after round " + from + ", at most " + rounds + " rounds");
                } else if (args.length > 5 && args[5].endsWith(".json")) {
                    start = tuner.start(deckRatings(Path.of(args[5])));
                } else {
                    start = args.length > 5 ? Arrays.stream(args[5].split(",")).mapToInt(Integer::parseInt).toArray()
                            : tuner.start();
                }
                tuner.tune(start, last, from, rounds, matches, seed, IO::println, (round, step) -> {
                    try {
                        Tuner.checkpoint(round, matches, seed, step).write(kept);
                        write(out, characters(characters, step.levels(), step.elo(), step.tally(), matches, seed));
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
            }
            case "apply" -> {
                var budgets = tuned(JsonReader.read(path(args, 1, "/tmp/tune.json")));
                BudgetFiles.apply(BudgetFiles.characters(), budgets);
                IO.println("applied " + budgets.size() + " Budgets to " + BudgetFiles.characters());
            }
            case "ladder" -> {
                int games = args.length > 1 ? Integer.parseInt(args[1]) : 8;
                long seed = args.length > 2 ? Long.parseLong(args[2]) : 1;
                int from = args.length > 3 ? Integer.parseInt(args[3]) : 0;
                int to = args.length > 4 ? Integer.parseInt(args[4]) : Ladder.RUNGS.size() - 1;
                var probe = new Probe(engine, data.pool(), DeckPool.standard().all(), progress);
                double elo = Ladder.elo(from);
                IO.println(String.format(Locale.ROOT, "rung %2d %-30s %6.0f", from, BudgetSpec.format(Ladder.rung(from)), elo));
                for (int level = from + 1; level <= to; level++) {
                    var result = probe.run(Ladder.rung(level), Ladder.rung(level - 1), games, seed);
                    elo += result.elo();
                    IO.println(String.format(Locale.ROOT, "rung %2d %-30s %6.0f   %+5.0f ± %.0f over the rung below, %d failed",
                            level, BudgetSpec.format(Ladder.rung(level)), elo, result.elo(), result.error(),
                            result.failures()));
                }
            }
            case "probe" -> {
                if (args.length < 3) {
                    throw new IllegalArgumentException("probe a b [games per deck] [seed] [decks]");
                }
                var a = BudgetSpec.parse(args[1]);
                var b = BudgetSpec.parse(args[2]);
                int games = args.length > 3 ? Integer.parseInt(args[3]) : 8;
                long seed = args.length > 4 ? Long.parseLong(args[4]) : 1;
                var decks = args.length > 5 ? Arrays.stream(args[5].split(","))
                        .map(id -> DeckPool.standard().find(id).orElseThrow(() -> new IllegalArgumentException("no deck " + id)))
                        .toList() : DeckPool.standard().all();
                var result = new Probe(engine, data.pool(), decks, progress).run(a, b, games, seed);
                IO.println(String.format(Locale.ROOT, "%s vs %s: %.3f (%+.0f ± %.0f Elo) in %d games, %d failed, %.0f s",
                        BudgetSpec.format(a), BudgetSpec.format(b), result.score(), result.elo(), result.error(),
                        result.games(), result.failures(), (System.nanoTime() - started) / 1e9));
            }
            case "bench" -> {
                if (args.length < 5) {
                    throw new IllegalArgumentException("bench games seed ratings.json deck.json…");
                }
                long seed = Long.parseLong(args[2]);
                var ratings = deckRatings(Path.of(args[3]));
                var variants = new ArrayList<DeckBench.Variant>();
                for (var file : Arrays.asList(args).subList(4, args.length)) {
                    var label = Path.of(file).getFileName().toString().replace(".json", "");
                    variants.add(new DeckBench.Variant(label, DeckFile.read(JsonReader.read(Path.of(file)))));
                }
                var bench = new DeckBench(engine, data.pool(), DeckPool.standard().all(), progress);
                for (var result : bench.run(variants, ratings, NeutralProfile.BUDGET, matches, seed)) {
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
                IO.println(String.format(Locale.ROOT, "%.0f s", (System.nanoTime() - started) / 1e9));
            }
            case "measure" -> {
                long seed = args.length > 2 ? Long.parseLong(args[2]) : 1;
                var measured = args.length > 4 ? withTuned(characters, tuned(JsonReader.read(Path.of(args[4]))))
                        : characters;
                write(path(args, 3, "/tmp/measure.json"), measure(engine, data, measured, matches, seed, progress));
            }
            case "decks" -> {
                long seed = args.length > 2 ? Long.parseLong(args[2]) : 1;
                write(path(args, 3, "/tmp/decks.json"), decks(engine, data, matches, seed, progress,
                        DeckInputs.current()));
            }
            case "check-decks" -> {
                var file = path(args, 1, "/tmp/decks.json");
                var stale = DeckInputs.stale(JsonReader.read(file), DeckInputs.current());
                if (stale.isPresent()) {
                    IO.println(file + " cannot be used: " + stale.get());
                    System.exit(1);
                }
                IO.println(file + " was played on these cards, decks and code");
            }
            case "all" -> {
                int deckMatches = args.length > 2 ? Integer.parseInt(args[2]) : matches;
                long seed = args.length > 3 ? Long.parseLong(args[3]) : 1;
                var players = args.length > 5 && !args[5].equals("-")
                        ? withTuned(characters, tuned(JsonReader.read(Path.of(args[5])))) : characters;
                var played = args.length > 6 ? Optional.of(playedDecks(Path.of(args[6]))) : Optional.<JsonObject>empty();
                var measured = measure(engine, data, players, matches, seed, progress).asObject();
                var decks = played.isPresent() ? played.get()
                        : decks(engine, data, deckMatches, seed, progress, DeckInputs.current()).asObject();
                write(path(args, 4, "/tmp/calibration.json"), all(measured, decks, matches, seed));
            }
            case "check" -> {
                var check = CalibrationCheck.of(Calibration.standard(), characters,
                        DeckPool.standard().all().stream().map(PredefinedDeck::id).toList());
                check.lines().forEach(IO::println);
                if (!check.passed()) {
                    System.exit(1);
                }
            }
            default -> throw new IllegalArgumentException("no calibration command " + command);
        }
        IO.println(String.format(Locale.ROOT, "%s done in %s", command, clock(System.nanoTime() - started)));
    }

    /// What runs, and on what: the command and its arguments, the machine and where the data comes from.
    private static void header(String[] args) {
        IO.println("calibration " + String.join(" ", args));
        IO.println(String.format(Locale.ROOT, "  Java %s, %d cores, %,d MB of heap at most", Runtime.version(),
                Runtime.getRuntime().availableProcessors(), Runtime.getRuntime().maxMemory() >> 20));
        IO.println("  cards from " + System.getProperty(DataFile.PROPERTY, "the default data.json"));
        IO.println("  roster from " + RosterFiles.directory().map(Path::toString).orElse("the game's resources"));
    }

    /// `nanos` as `h:mm:ss`.
    private static String clock(long nanos) {
        long seconds = nanos / 1_000_000_000L;
        return String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    /// Each pair's score as the first of the two took it, by entrant: `{"a": {"b": 0.550}}`; pairs that
    /// played no game are left out.
    static JsonObject pairs(Tally tally) {
        var byEntrant = JsonObject.builder();
        var names = tally.names();
        for (int i = 0; i < names.size(); i++) {
            var against = JsonObject.builder();
            for (int j = 0; j < names.size(); j++) {
                if (tally.games()[i][j] > 0) {
                    against.put(names.get(j), decimal(tally.points()[i][j] / tally.games()[i][j], "%.3f"));
                }
            }
            byEntrant.put(names.get(i), against.build());
        }
        return byEntrant.build();
    }

    /// The Budgets a `tune` run wrote in `json`, by Character id.
    static Map<String, Budget> tuned(JsonValue json) {
        var budgets = new TreeMap<String, Budget>();
        json.asObject().object("characters").members().forEach((id, entry) -> entry.asObject().find("budget")
                .ifPresent(spec -> budgets.put(id, BudgetSpec.parse(spec.asText()))));
        return budgets;
    }

    /// `characters` thinking with the Budgets of `budgets` where it has one, so a run can measure what a
    /// `tune` found before `apply` writes it into the Character files (and the game is built again).
    static List<CharacterProfile> withTuned(List<CharacterProfile> characters, Map<String, Budget> budgets) {
        return characters.stream()
                .map(character -> budgets.containsKey(character.id()) ? character.withBudget(budgets.get(character.id()))
                        : character)
                .toList();
    }

    /// The calibration of `measured`, a `measure` of `matches` games a pair from `seed`, and `decks`, a
    /// `decks` run whose own games per pair and seed are kept (`deck-matches`, `deck-seed`).
    static JsonObject all(JsonObject measured, JsonObject decks, int matches, long seed) {
        return JsonObject.builder().put("characters", measured.get("characters"))
                .put("decks", decks.get("decks")).put("cards", decks.get("cards"))
                .put("pairs", measured.get("pairs")).put("deck-pairs", decks.get("pairs"))
                .put("matches", matches).put("deck-matches", decks.get("matches")).put("seed", seed)
                .put("deck-seed", decks.get("seed")).put("shift", measured.get("shift")).build();
    }

    /// The `decks` run of `file`, checked against this process's [DeckInputs] (ADR 0175).
    ///
    /// @throws IllegalArgumentException when it was played on other cards, decks or code
    private static JsonObject playedDecks(Path file) throws IOException {
        var decks = JsonReader.read(file);
        var stale = DeckInputs.stale(decks, DeckInputs.current());
        if (stale.isPresent()) {
            throw new IllegalArgumentException(file + " cannot be used: " + stale.get());
        }
        var object = decks.asObject();
        IO.println(String.format(Locale.ROOT, "the decks from %s: %s games a pair, seed %s", file,
                object.get("matches").asText(), object.get("seed").asText()));
        return object;
    }

    /// The decks' strengths a `decks` or `all` run wrote to `file`, by deck id.
    private static Map<String, Double> deckRatings(Path file) throws IOException {
        var ratings = new TreeMap<String, Double>();
        JsonReader.read(file).asObject().object("decks").members()
                .forEach((id, rating) -> ratings.put(id, Double.parseDouble(rating.asText())));
        return ratings;
    }

    private static Path path(String[] args, int index, String fallback) {
        return Path.of(args.length > index ? args[index] : fallback);
    }

    private static void write(Path file, JsonValue value) throws IOException {
        JsonWriter.writeFile(file, value);
        IO.println("written " + file);
    }

    /// One round-robin of `characters` at their own Budgets.
    static JsonValue measure(Engine engine, CardData data, List<CharacterProfile> characters, int matches, long seed,
                             Progress progress) {
        var tuner = new Tuner(engine, data.pool(), characters);
        int[] levels = new int[characters.size()];
        var entrants = new ArrayList<Contestant>();
        for (var character : characters) {
            entrants.add(new Contestant(character.id(), character.deck().id(), character.deck().deck(data.pool()),
                    character::agent, GameCost.of(character.budget())));
        }
        var tally = new RoundRobin(engine, entrants, progress).run(matches, seed, _ -> {
        });
        var fitted = EloFit.fit(tally);
        double shift = Bands.shift(fitted, characters.stream().map(CharacterProfile::tier).toList());
        double[] elo = Arrays.stream(fitted).map(value -> value + shift).toArray();
        Arrays.fill(levels, -1);
        var budgets = characters.stream().map(CharacterProfile::budget).toList();
        IO.println(tuner.table(new Tuner.Step(levels, budgets, elo, shift, tally)));
        return characters(characters, levels, elo, tally, matches, seed);
    }

    /// The Characters' ratings as JSON, with the rungs they played at when tuned.
    static JsonValue characters(List<CharacterProfile> characters, int[] levels, double[] elo, Tally tally, int matches,
                                long seed) {
        var byId = JsonObject.builder();
        for (int i = 0; i < characters.size(); i++) {
            var entry = JsonObject.builder().put("elo", Math.round(elo[i]))
                    .put("score", decimal(tally.games(i) == 0 ? 0 : tally.points(i) / tally.games(i), "%.3f"));
            if (levels[i] >= 0) {
                entry.put("rung", levels[i]).put("budget", BudgetSpec.format(Ladder.rung(levels[i])));
            } else {
                entry.put("budget", BudgetSpec.format(characters.get(i).budget()));
            }
            byId.put(characters.get(i).id(), entry.build());
        }
        double shift = Arrays.stream(elo).sum() / elo.length;
        return JsonObject.builder().put("characters", byId.build()).put("pairs", pairs(tally)).put("matches", matches)
                .put("seed", seed).put("shift", Math.round(shift)).put("failures", tally.failures()).build();
    }

    /// The last round a resumed tuning plays: `rounds` itself after `resume`, `rounds` more after the
    /// checkpoint's `done` after `more`, which goes on with a finished tuning (ADR 0148).
    static int lastRound(String how, int rounds, int done) {
        return how.equals("more") ? done + rounds : rounds;
    }

    /// One round-robin of a neutral Profile on every Predefined deck, played on `inputs`.
    static JsonValue decks(Engine engine, CardData data, int matches, long seed, Progress progress,
                           DeckInputs inputs) {
        var profile = new NeutralProfile(data.pool());
        var entrants = new ArrayList<Contestant>();
        for (var deck : DeckPool.standard().all()) {
            entrants.add(profile.on(deck, NeutralProfile.BUDGET, deck.id()));
        }
        var tally = new RoundRobin(engine, entrants, progress).run(matches, seed, _ -> {
        });
        var elo = EloFit.fit(tally);
        var decks = JsonObject.builder();
        var cards = JsonObject.builder();
        for (int i = 0; i < entrants.size(); i++) {
            decks.put(entrants.get(i).id(), Math.round(1500 + elo[i]));
            var ratings = new TreeMap<Integer, Double>(ratings(tally.cards().get(i)));
            var byCard = JsonObject.builder();
            ratings.forEach((card, rating) -> byCard.put(String.valueOf(card), decimal(rating, "%.1f")));
            cards.put(entrants.get(i).id(), byCard.build());
            IO.println(String.format(Locale.ROOT, "  %-16s %5.0f  %5.1f%%", entrants.get(i).id(), 1500 + elo[i],
                    100 * tally.points(i) / Math.max(1, tally.games(i))));
        }
        return JsonObject.builder().put("decks", decks.build()).put("cards", cards.build()).put("pairs", pairs(tally))
                .put("matches", matches).put("seed", seed).put("failures", tally.failures())
                .put(DeckInputs.MEMBER, inputs.toJson()).build();
    }

    /// Each card's rating within its deck (game-flow 2.5): the Elo of the deck's score in the matches the
    /// card was played in, less that of its score in all of them, each with a win and a loss added.
    static Map<Integer, Double> ratings(Map<Integer, int[]> cards) {
        var all = cards.getOrDefault(0, new int[2]);
        double base = elo(all[1] / 2.0, all[0]);
        var ratings = new TreeMap<Integer, Double>();
        cards.forEach((card, counts) -> {
            if (card != 0) {
                ratings.put(card, elo(counts[1] / 2.0, counts[0]) - base);
            }
        });
        return ratings;
    }

    /// The Elo of `points` in `games`, a win and a loss added.
    static double elo(double points, int games) {
        double p = (points + 1) / (games + 2);
        return 400 * Math.log10(p / (1 - p));
    }

    private static JsonValue decimal(double value, String format) {
        return new JsonNumber(String.format(Locale.ROOT, format, value));
    }
}
