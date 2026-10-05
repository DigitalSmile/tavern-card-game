package io.github.digitalsmile.gwent.sim.batch;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.hash.Fnv1a64;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.random.Pcg32;
import io.github.digitalsmile.gwent.rules.replay.ReplayFormat;
import io.github.digitalsmile.gwent.rules.replay.ReplayRecorder;
import io.github.digitalsmile.gwent.rules.replay.ReplayRunner;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.ruleset.RuleVariant;
import io.github.digitalsmile.gwent.sim.demo.DeckSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.LongFunction;
import java.util.stream.IntStream;

/// Headless AI-vs-AI batches (plan sections 7 and 10: fuzzing and win rates through `:sim`).
///
/// Every match pits an agent of `tier0` (player 0) against one of `tier1` (player 1) and checks,
/// after the start and after every action, the state invariants. At the end the recorded replay
/// is written to text, parsed back and re-run; its final hash must equal the live match's hash.
/// Any exception, invariant violation, replay mismatch or a match exceeding [#MAX_ACTIONS]
/// counts as a failure.
///
/// Matches run in parallel; their seeds are drawn up front and the reports are aggregated in
/// match order, so a batch's summary depends only on its arguments.
///
/// Run with `java … io.github.digitalsmile.gwent.sim.batch.BatchRunner [matches] [seed] [starter|scripted|vanilla|keywords|standard|utility] [tier0] [tier1]`
/// (`./gradlew :sim:batch --args='10000 1'`, `--args='1000 1 scripted lookahead random'`).
public final class BatchRunner {

    /// Safety cap on actions per match; a vanilla match needs well under 100, a scripted one a few hundred.
    public static final int MAX_ACTIONS = 10_000;
    /// Failures listed in the summary; all are counted.
    public static final int MAX_REPORTED_FAILURES = 20;

    private final Engine engine;
    private final RuleSet rules;
    private final LongFunction<Deck> deck0;
    private final LongFunction<Deck> deck1;
    private final ReplayRunner replayRunner;
    private final Tier tier0;
    private final Tier tier1;

    /// Random-vs-random batch over the scripted demo decks under the standard ruleset.
    public BatchRunner() {
        this(DeckSet.SCRIPTED);
    }

    /// Random-vs-random batch over one of the demo deck sets under the standard ruleset.
    public BatchRunner(DeckSet decks) {
        this(decks, Tier.RANDOM, Tier.RANDOM);
    }

    /// Batch over one of the demo deck sets with the given AI tiers for players 0 and 1.
    public BatchRunner(DeckSet decks, Tier tier0, Tier tier1) {
        this(decks, tier0, tier1, RuleSet.STANDARD);
    }

    /// Batch over one of the demo deck sets with the given AI tiers under `rules` (rule variants, ADR 0036).
    public BatchRunner(DeckSet decks, Tier tier0, Tier tier1, RuleSet rules) {
        this(decks.engine(), rules, decks::deck0, decks::deck1, decks.catalog(), tier0, tier1);
    }

    public BatchRunner(Engine engine, RuleSet rules, Deck deck0, Deck deck1, CardCatalog catalog,
                       Tier tier0, Tier tier1) {
        this(engine, rules, fixed(deck0, "deck0"), fixed(deck1, "deck1"), catalog, tier0, tier1);
    }

    /// @param deck0 player 0's deck for a match seed (a deck set may rotate leader abilities)
    /// @param deck1 player 1's deck for a match seed
    public BatchRunner(Engine engine, RuleSet rules, LongFunction<Deck> deck0, LongFunction<Deck> deck1,
                       CardCatalog catalog, Tier tier0, Tier tier1) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.deck0 = Objects.requireNonNull(deck0, "deck0");
        this.deck1 = Objects.requireNonNull(deck1, "deck1");
        this.replayRunner = new ReplayRunner(engine, rules, catalog);
        this.tier0 = Objects.requireNonNull(tier0, "tier0");
        this.tier1 = Objects.requireNonNull(tier1, "tier1");
    }

    /// Entry point: `[matches = 1000] [seed = 1] [decks = scripted] [tier0 = random] [tier1 = random]
    /// [variants = none]` (`all` or a comma list such as `random-ties,halves-round-up`, [RuleVariant]);
    /// exits with status 1 on failures.
    static void main(String[] args) {
        int matches = args.length > 0 ? Integer.parseInt(args[0]) : 1000;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 1L;
        var decks = args.length > 2 ? DeckSet.parse(args[2]) : DeckSet.SCRIPTED;
        var tier0 = args.length > 3 ? Tier.parse(args[3]) : Tier.RANDOM;
        var tier1 = args.length > 4 ? Tier.parse(args[4]) : Tier.RANDOM;
        var variants = args.length > 5 ? RuleVariant.parseList(args[5]) : Set.<RuleVariant>of();
        var rules = RuleSet.STANDARD.with(variants.toArray(RuleVariant[]::new));
        IO.println(name(tier0) + " vs. " + name(tier1) + " (" + decks + " decks): " + matches
                + " matches, seed " + seed + (variants.isEmpty() ? "" : ", variants "
                + variants.stream().map(RuleVariant::label).toList()));
        var summary = new BatchRunner(decks, tier0, tier1, rules).run(matches, seed);
        IO.println(summary.format());
        if (!summary.ok()) {
            System.exit(1);
        }
    }

    private static LongFunction<Deck> fixed(Deck deck, String name) {
        Objects.requireNonNull(deck, name);
        return _ -> deck;
    }

    private static String name(Tier tier) {
        return "tier " + tier.number() + " (" + tier.name().toLowerCase(Locale.ROOT) + ")";
    }

    /// Plays `matches` matches in parallel; match and agent seeds are derived from `seed`.
    public BatchSummary run(int matches, long seed) {
        long start = System.nanoTime();
        var seeds = Pcg32.seeded(seed);
        long[] drawn = new long[3 * matches];
        for (int i = 0; i < drawn.length; i++) {
            drawn[i] = seeds.nextLong();
        }
        List<MatchReport> reports = IntStream.range(0, matches).parallel()
                .mapToObj(i -> playOne(drawn[3 * i], drawn[3 * i + 1], drawn[3 * i + 2]))
                .toList();
        int[] wins = new int[3];
        long actions = 0;
        long rounds = 0;
        int maxActions = 0;
        int failureCount = 0;
        var failures = new ArrayList<String>();
        for (int i = 0; i < matches; i++) {
            var report = reports.get(i);
            actions += report.actions();
            rounds += report.rounds();
            maxActions = Math.max(maxActions, report.actions());
            report.result().ifPresent(outcome -> wins[outcome.ordinal()]++);
            if (report.failure().isPresent()) {
                failureCount++;
                if (failures.size() < MAX_REPORTED_FAILURES) {
                    failures.add("match " + i + " (seed " + report.seed() + "): " + report.failure().get());
                }
            }
        }
        long elapsed = (System.nanoTime() - start) / 1_000_000;
        return new BatchSummary(matches, wins[0], wins[1], wins[2], actions, maxActions, rounds,
                failureCount, failures, elapsed);
    }

    /// Plays one match between the two tiers' agents and verifies it.
    public MatchReport playOne(long matchSeed, long agentSeed0, long agentSeed1) {
        var setup = new MatchSetup(rules, matchSeed, deck0.apply(matchSeed), deck1.apply(matchSeed));
        var agents = new Agent[]{tier0.create(engine, agentSeed0), tier1.create(engine, agentSeed1)};
        var recorder = new ReplayRecorder(setup);
        int applied = 0;
        int round = 0;
        try {
            var state = engine.newMatch(setup).state();
            InvariantChecker.requireValid(state);
            while (!state.isOver()) {
                if (applied >= MAX_ACTIONS) {
                    return new MatchReport(matchSeed, Optional.empty(), applied, state.round(),
                            Optional.of("no result after " + MAX_ACTIONS + " actions"));
                }
                var legal = engine.legalActions(state);
                var action = agents[state.activePlayer()].choose(state.copy(), legal);
                engine.apply(state, action);
                recorder.record(action);
                applied++;
                round = state.round();
                InvariantChecker.requireValid(state);
            }
            var replay = ReplayFormat.parse(ReplayFormat.write(recorder.toReplay()));
            long replayHash = replayRunner.run(replay).hash();
            if (replayHash != state.hash()) {
                return new MatchReport(matchSeed, state.result(), applied, round, Optional.of(
                        "replay hash " + Fnv1a64.hex(replayHash) + " != live hash " + Fnv1a64.hex(state.hash())));
            }
            return new MatchReport(matchSeed, state.result(), applied, round, Optional.empty());
        } catch (RuntimeException e) {
            return new MatchReport(matchSeed, Optional.empty(), applied, round, Optional.of(e.toString()));
        }
    }
}
