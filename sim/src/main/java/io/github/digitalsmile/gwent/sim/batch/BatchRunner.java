package io.github.digitalsmile.gwent.sim.batch;

import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.host.match.MatchHost;
import io.github.digitalsmile.gwent.host.seat.Seat;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.hash.Fnv1a64;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.random.Pcg32;
import io.github.digitalsmile.gwent.rules.replay.ReplayFormat;
import io.github.digitalsmile.gwent.rules.replay.ReplayRunner;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.ruleset.RuleVariant;
import io.github.digitalsmile.gwent.sim.demo.DeckSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.LongFunction;
import java.util.stream.IntStream;

/// Headless AI-vs-AI batches (plan sections 7 and 10: fuzzing and win rates through `:sim`).
///
/// Every match runs on a [MatchHost] (ADR 0093) and pits a [Contender] at the first Seat (player 0)
/// against one at the second (player 1). After the start and after every action the host checks the
/// state invariants and that its Views still follow every card. At the end the host's replay is
/// written to text, parsed back and re-run; its final hash must equal the live match's hash. Any
/// exception, invariant violation, lost card, replay mismatch or a match exceeding [#MAX_ACTIONS]
/// counts as a failure.
///
/// Matches run in parallel; their seeds are drawn up front and the reports are aggregated in
/// match order, so a batch's summary depends only on its arguments.
///
/// Run with `java … io.github.digitalsmile.gwent.sim.batch.BatchRunner [matches] [seed] [deck set] [seat0] [seat1]
/// [variants]`
/// (`./gradlew :sim:batch --args='10000 1'`, `--args='1000 1 scripted lookahead random'`,
/// `--args='1000 1 scripted view random'`).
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
    private final Contender seat0;
    private final Contender seat1;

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
        this(decks, Contender.of(tier0), Contender.of(tier1), rules);
    }

    /// Batch over one of the demo deck sets with the given contenders under `rules`.
    public BatchRunner(DeckSet decks, Contender seat0, Contender seat1, RuleSet rules) {
        this(decks.engine(), rules, decks::deck0, decks::deck1, decks.catalog(), seat0, seat1);
    }

    public BatchRunner(Engine engine, RuleSet rules, Deck deck0, Deck deck1, CardCatalog catalog,
                       Tier tier0, Tier tier1) {
        this(engine, rules, fixed(deck0, "deck0"), fixed(deck1, "deck1"), catalog, Contender.of(tier0),
                Contender.of(tier1));
    }

    /// @param deck0 player 0's deck for a match seed (a deck set may rotate leader abilities)
    /// @param deck1 player 1's deck for a match seed
    public BatchRunner(Engine engine, RuleSet rules, LongFunction<Deck> deck0, LongFunction<Deck> deck1,
                       CardCatalog catalog, Contender seat0, Contender seat1) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.deck0 = Objects.requireNonNull(deck0, "deck0");
        this.deck1 = Objects.requireNonNull(deck1, "deck1");
        this.replayRunner = new ReplayRunner(engine, catalog);
        this.seat0 = Objects.requireNonNull(seat0, "seat0");
        this.seat1 = Objects.requireNonNull(seat1, "seat1");
    }

    /// Entry point: `[matches = 1000] [seed = 1] [decks = scripted] [seat0 = random] [seat1 = random]
    /// [variants = none]`; a deck set is a [DeckSet], a seat an AI tier or `view` ([Contender]), the variants
    /// `none`, `all` or a comma list such as `random-ties,halves-round-up` ([RuleVariant]); exits with status 1
    /// on failures.
    static void main(String[] args) {
        int matches = args.length > 0 ? Integer.parseInt(args[0]) : 1000;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 1L;
        var decks = args.length > 2 ? DeckSet.parse(args[2]) : DeckSet.SCRIPTED;
        var seat0 = args.length > 3 ? Contender.parse(args[3]) : Contender.RANDOM;
        var seat1 = args.length > 4 ? Contender.parse(args[4]) : Contender.RANDOM;
        var variants = args.length > 5 ? RuleVariant.parseList(args[5]) : Set.<RuleVariant>of();
        var rules = RuleSet.STANDARD.with(variants.toArray(RuleVariant[]::new));
        IO.println(seat0.label() + " vs. " + seat1.label() + " (" + decks + " decks): " + matches
                + " matches, seed " + seed + (variants.isEmpty() ? "" : ", variants "
                + variants.stream().map(RuleVariant::label).toList()));
        var summary = new BatchRunner(decks, seat0, seat1, rules).run(matches, seed);
        IO.println(summary.format());
        if (!summary.ok()) {
            System.exit(1);
        }
    }

    private static LongFunction<Deck> fixed(Deck deck, String name) {
        Objects.requireNonNull(deck, name);
        return _ -> deck;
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

    /// Plays one match between the two contenders on a host and verifies it; the agent seeds also
    /// seed the View aliases.
    public MatchReport playOne(long matchSeed, long agentSeed0, long agentSeed1) {
        var setup = new MatchSetup(rules, matchSeed, deck0.apply(matchSeed), deck1.apply(matchSeed));
        MatchHost host = null;
        try {
            host = MatchHost.builder(engine, setup)
                    .seat(Seat.FIRST, seat0.occupant(engine, agentSeed0))
                    .seat(Seat.SECOND, seat1.occupant(engine, agentSeed1))
                    .viewSeed(agentSeed0 ^ agentSeed1)
                    .audit(InvariantChecker::requireValid)
                    .verifyViews(true)
                    .start();
            host.run(MAX_ACTIONS);
            if (!host.over()) {
                return new MatchReport(matchSeed, Optional.empty(), host.applied(), host.round(),
                        Optional.of(host.applied() < MAX_ACTIONS ? "a player stopped answering"
                                : "no result after " + MAX_ACTIONS + " actions"));
            }
            var replay = ReplayFormat.parse(ReplayFormat.write(host.replay()));
            long replayHash = replayRunner.run(replay).hash();
            if (replayHash != host.hash()) {
                return new MatchReport(matchSeed, host.result(), host.applied(), host.round(), Optional.of(
                        "replay hash " + Fnv1a64.hex(replayHash) + " != live hash " + Fnv1a64.hex(host.hash())));
            }
            return new MatchReport(matchSeed, host.result(), host.applied(), host.round(), Optional.empty());
        } catch (RuntimeException e) {
            int applied = host == null ? 0 : host.applied();
            int round = host == null ? 0 : host.round();
            return new MatchReport(matchSeed, Optional.empty(), applied, round, Optional.of(e.toString()));
        }
    }
}
