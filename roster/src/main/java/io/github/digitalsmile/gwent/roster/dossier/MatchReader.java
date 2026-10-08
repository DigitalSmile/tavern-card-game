package io.github.digitalsmile.gwent.roster.dossier;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Mulligan;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.Passed;
import io.github.digitalsmile.gwent.rules.event.Event.RoundEnded;
import io.github.digitalsmile.gwent.rules.event.Event.TurnEnded;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.TreeMap;

import static io.github.digitalsmile.gwent.rules.state.GameState.opponent;

/// Reads a finished match from one player's side (game-flow 2.4, ADR 0100): it plays the replay again
/// and notes, action by action, what the Dossier keys ask for.
///
/// - **Pass point:** the player's hand when they pass, per round.
/// - **Bleed:** the cards the player plays in a round they begin a round win up.
/// - **Burst:** the gain of the player's lead over one of their turns: from their first action to the
///   end of the turn, their pass, or the opponent's decision; when the round ends in it, the round's
///   final scores count.
/// - **Rows:** the rows their units are played to.
/// - **Engines:** the player's three tallest units on the board when a round ends.
/// - **Mulligans:** the cards they send back.
public final class MatchReader {

    /// How many of the player's tallest units a round's end notes.
    static final int ENGINES_PER_ROUND = 3;

    private final Engine engine;
    private final CardCatalog catalog;

    public MatchReader(Engine engine, CardCatalog catalog) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    /// The finished match of `replay`, read from `player`'s side.
    ///
    /// @throws IllegalArgumentException when the replay does not reach the match's end
    public MatchRead read(Replay replay, int player) {
        if (player != 0 && player != 1) {
            throw new IllegalArgumentException("no player " + player);
        }
        var state = engine.newMatch(replay.setup(catalog)).state();
        var reading = new Reading(state, player);
        for (var action : replay.actions()) {
            reading.before(action);
            reading.after(engine.apply(state, action));
        }
        if (replay.conceded().isPresent()) {
            engine.concede(state, replay.conceded().getAsInt());
        }
        var result = state.result().orElseThrow(() -> new IllegalArgumentException("the match is not over"));
        var deck = player == 0 ? replay.deck0() : replay.deck1();
        var observation = new Observation(deck, reading.passHands, reading.bleed(), reading.maxBurst, reading.rows,
                reading.engines, reading.mulligans);
        return new MatchRead(player, result, state.roundWins(player), state.roundWins(opponent(player)),
                reading.margin, observation);
    }

    /// The notes taken while the replay plays.
    private static final class Reading {

        private final GameState state;
        private final int player;
        private final Map<Integer, Integer> passHands = new TreeMap<>();
        private final Map<Row, Integer> rows = new EnumMap<>(Row.class);
        private final Map<Integer, Integer> engines = new HashMap<>();
        private final List<Integer> mulligans = new ArrayList<>();
        private int bleedRound = -1;
        private int bleedCards;
        private int maxBurst;
        private int margin;
        /// The player's lead when their current run of actions began; null outside one.
        private Integer runStart;
        private boolean acting;
        private List<int[]> board = List.of();

        Reading(GameState state, int player) {
            this.state = state;
            this.player = player;
        }

        void before(Action action) {
            acting = state.phase() == Phase.PLAYING && state.activePlayer() == player;
            if (state.phase() == Phase.MULLIGAN && state.activePlayer() == player && action instanceof Mulligan(int id)) {
                mulligans.add(state.def(id).id());
            }
            if (!acting) {
                return;
            }
            if (runStart == null) {
                runStart = lead();
            }
            if (bleedRound < 0 && state.roundWins(player) > state.roundWins(opponent(player))) {
                bleedRound = state.round();
            }
            switch (action) {
                case Pass _ -> passHands.putIfAbsent(state.round(), state.zoneSize(player, Zone.HAND));
                case PlayCard(int _, Row row, int _) -> {
                    rows.merge(row, 1, Integer::sum);
                    countBleed();
                }
                case PlaySpecial _ -> countBleed();
                default -> {
                }
            }
            board = units();
        }

        void after(List<Event> events) {
            RoundEnded ended = null;
            boolean turnOver = false;
            for (var event : events) {
                switch (event) {
                    case RoundEnded round -> ended = round;
                    case TurnEnded(int who) when who == player -> turnOver = true;
                    case Passed(int who, boolean _) when who == player -> turnOver = true;
                    default -> {
                    }
                }
            }
            if (ended != null) {
                int own = player == 0 ? ended.score0() : ended.score1();
                int other = player == 0 ? ended.score1() : ended.score0();
                if (ended.outcome().winner() == player) {
                    margin += own - other;
                }
                board.stream().sorted(Comparator.comparingInt((int[] unit) -> -unit[1])).limit(ENGINES_PER_ROUND)
                        .forEach(unit -> engines.merge(unit[0], unit[1], Integer::sum));
            }
            if (!acting || runStart == null) {
                return;
            }
            boolean runEnds = turnOver || ended != null || state.isOver() || state.phase() != Phase.PLAYING
                    || state.activePlayer() != player;
            if (runEnds) {
                int end = ended != null ? (player == 0 ? ended.score0() - ended.score1() : ended.score1() - ended.score0())
                        : lead();
                maxBurst = Math.max(maxBurst, end - runStart);
                runStart = null;
            }
        }

        OptionalInt bleed() {
            return bleedRound < 0 ? OptionalInt.empty() : OptionalInt.of(bleedCards);
        }

        private void countBleed() {
            if (state.round() == bleedRound) {
                bleedCards++;
            }
        }

        /// The player's units on their rows: card id and power.
        private List<int[]> units() {
            var units = new ArrayList<int[]>();
            for (var zone : List.of(Zone.MELEE, Zone.RANGED)) {
                for (int id : state.cards(player, zone)) {
                    units.add(new int[]{state.def(id).id(), state.power(id)});
                }
            }
            return units;
        }

        private int lead() {
            return state.score(player) - state.score(opponent(player));
        }
    }
}
