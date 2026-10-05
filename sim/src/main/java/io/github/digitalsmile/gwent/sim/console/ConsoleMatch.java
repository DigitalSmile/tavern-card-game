package io.github.digitalsmile.gwent.sim.console;

import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.IllegalActionException;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.hash.Fnv1a64;
import io.github.digitalsmile.gwent.rules.replay.ReplayFormat;
import io.github.digitalsmile.gwent.rules.replay.ReplayRecorder;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.ruleset.RuleVariant;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Outcome;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.sim.console.Command.Help;
import io.github.digitalsmile.gwent.sim.console.Command.Invalid;
import io.github.digitalsmile.gwent.sim.console.Command.Quit;
import io.github.digitalsmile.gwent.sim.console.Command.Show;
import io.github.digitalsmile.gwent.sim.console.Command.Submit;
import io.github.digitalsmile.gwent.sim.demo.DeckSet;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/// Console driver: a human (player 0, Northern Realms) against an AI (player 1, Nilfgaard), tier 1
/// (one-turn lookahead) by default or tier 0 (random), with the starter decks by default or one of
/// the demo deck sets. The application
/// main class of `:sim` (`./gradlew :sim:run`).
///
/// Input and output are injected, so tests can script a whole session. At the end the final
/// state hash is printed; with `--save <file>` the replay is written too, and replaying it
/// reproduces that hash (the M1 exit criterion).
///
/// Arguments: `[--seed <long>] [--save <file>] [--decks starter|scripted|vanilla|keywords|standard|utility] [--ai lookahead|random]
/// [--variants none|all|<label,…>]` (rule variants, ADR 0036; a saved replay must be run with the same ones).
public final class ConsoleMatch {

    /// Seat of the human player.
    public static final int HUMAN = 0;
    /// Seat of the AI.
    public static final int AI = 1;

    private final BufferedReader in;
    private final PrintStream out;
    private DeckSet decks;
    private Tier tier;
    private RuleSet rules = RuleSet.STANDARD;
    private Engine engine;
    private BoardView view;
    private EventNarrator narrator;

    /// Console on standard input and output with the starter decks.
    public ConsoleMatch() {
        this(new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)), System.out);
    }

    public ConsoleMatch(BufferedReader in, PrintStream out) {
        this(in, out, DeckSet.STARTER);
    }

    /// Console against a tier 1 opponent.
    public ConsoleMatch(BufferedReader in, PrintStream out, DeckSet decks) {
        this(in, out, decks, Tier.LOOKAHEAD);
    }

    public ConsoleMatch(BufferedReader in, PrintStream out, DeckSet decks, Tier tier) {
        this.in = Objects.requireNonNull(in, "in");
        this.out = Objects.requireNonNull(out, "out");
        this.tier = Objects.requireNonNull(tier, "tier");
        use(decks);
    }

    private void use(DeckSet decks) {
        this.decks = Objects.requireNonNull(decks, "decks");
        engine = decks.engine();
        view = new BoardView(decks::name, List.of("You", "Opponent"));
        narrator = new EventNarrator(decks::name, HUMAN);
    }

    void main(String[] args) {
        long seed = System.nanoTime();
        Path save = null;
        for (int i = 0; i + 1 < args.length; i += 2) {
            switch (args[i]) {
                case "--seed" -> seed = Long.parseLong(args[i + 1]);
                case "--save" -> save = Path.of(args[i + 1]);
                case "--decks" -> use(DeckSet.parse(args[i + 1]));
                case "--ai" -> tier = Tier.parse(args[i + 1]);
                case "--variants" -> rules = RuleSet.STANDARD.with(
                        RuleVariant.parseList(args[i + 1]).toArray(RuleVariant[]::new));
                default -> throw new IllegalArgumentException("unknown option " + args[i]);
            }
        }
        var session = play(seed, seed * 0x9E3779B97F4A7C15L + 1);
        if (save != null) {
            try {
                Files.writeString(save, ReplayFormat.write(session.replay()));
                out.println("Replay saved to " + save);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    /// Plays one match until it ends, the human quits or the input runs out.
    ///
    /// @param matchSeed  seed of the match PRNG
    /// @param agentSeed  seed of the opponent's PRNG (sampling or random choices)
    public ConsoleSession play(long matchSeed, long agentSeed) {
        var setup = new MatchSetup(rules, matchSeed, decks.deck0(), decks.deck1());
        Agent opponent = tier.create(engine, agentSeed);
        var recorder = new ReplayRecorder(setup);
        out.println("Gwent console (" + decks.name().toLowerCase(Locale.ROOT)
                + " decks) - you play Northern Realms against a tier " + tier.number() + " ("
                + tier.name().toLowerCase(Locale.ROOT) + ") Nilfgaard opponent.");
        out.println("Match seed " + matchSeed + ". Type 'help' for commands.");
        var match = engine.newMatch(setup);
        var state = match.state();
        narrate(match.events(), state);
        boolean showBoard = true;
        while (!state.isOver()) {
            if (state.activePlayer() == AI) {
                var action = opponent.choose(state.copy(), engine.legalActions(state));
                var events = engine.apply(state, action);
                recorder.record(action);
                narrate(events, state);
                showBoard = true;
                continue;
            }
            if (showBoard) {
                out.println(view.render(state, HUMAN));
                showBoard = false;
            }
            out.print(state.phase() == Phase.MULLIGAN ? "mulligan> "
                    : state.pendingChoice().isPresent() ? "choose> " : "your move> ");
            out.flush();
            String line = readLine();
            if (line == null) {
                out.println();
                out.println("Input closed; leaving the match.");
                return end(state, recorder, Optional.empty());
            }
            switch (CommandParser.parse(line, state, HUMAN)) {
                case Help _ -> out.println(CommandParser.HELP);
                case Show _ -> showBoard = true;
                case Quit _ -> {
                    out.println("You leave the match.");
                    return end(state, recorder, Optional.empty());
                }
                case Invalid(String message) -> out.println(message);
                case Submit(var action) -> {
                    try {
                        var events = engine.apply(state, action);
                        recorder.record(action);
                        narrate(events, state);
                        showBoard = true;
                    } catch (IllegalActionException e) {
                        out.println("Not allowed: " + e.reason() + ".");
                    }
                }
            }
        }
        out.println(view.render(state, HUMAN));
        return end(state, recorder, state.result());
    }

    private ConsoleSession end(GameState state, ReplayRecorder recorder, Optional<Outcome> result) {
        long hash = state.hash();
        out.println("Final state hash: " + Fnv1a64.hex(hash) + " after " + recorder.size() + " actions.");
        return new ConsoleSession(result, recorder.toReplay(), hash);
    }

    private void narrate(List<Event> events, GameState state) {
        for (var line : narrator.narrate(events, state)) {
            out.println(line);
        }
    }

    private String readLine() {
        try {
            return in.readLine();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
