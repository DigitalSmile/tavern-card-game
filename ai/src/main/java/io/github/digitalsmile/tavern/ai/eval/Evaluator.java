package io.github.digitalsmile.tavern.ai.eval;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.Objects;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// Static evaluation of a position reached by a line of play, from one player's point of view
/// (plan section 7, tier 1). Higher is better for `me`; the scale is board points.
///
/// - A finished match is worth [#WIN] or `-WIN` (0 for a draw).
/// - A line that ended the round counts round wins gained since `root` plus card advantage.
/// - Otherwise: score difference, card advantage and engine value (armor, Shield,
///   Vitality/Bleeding, unused Order and leader charges; a cooldown order counts as one charge,
///   minus the damage the row effects on the side's rows are still expected to deal) of each side.
/// - With a [Weights#hold], the provisions of the cards in `me`'s own hand while a later round can
///   still use them (ADR 0099: a Character's `finisher`).
/// - With a [Weights#answer], the removal cards in `me`'s own hand, by the [CardClasses] (ADR 0105:
///   `answers`).
/// - A [RoundPlan] weighs a round won and a card kept by the round the line starts in (the deck's
///   Plan, ADR 0105).
///
/// Only public information and `me`'s own hand are read (board, hand and deck sizes, round wins),
/// so the evaluation is the same on a sampled copy and on the real state.
public final class Evaluator {

    /// Value of winning the match; beyond any reachable board value.
    public static final double WIN = 1_000_000;

    private final Weights weights;
    private final CardClasses classes;
    private final RoundPlan plan;

    public Evaluator(Weights weights, CardClasses classes, RoundPlan plan) {
        this.weights = Objects.requireNonNull(weights, "weights");
        this.classes = Objects.requireNonNull(classes, "classes");
        this.plan = Objects.requireNonNull(plan, "plan");
    }

    public Evaluator(Weights weights) {
        this(weights, CardClasses.NONE, RoundPlan.EVEN);
    }

    public Evaluator() {
        this(Weights.DEFAULT);
    }

    public Weights weights() {
        return weights;
    }

    /// Value of `leaf` for `me`, reached from `root` within one turn.
    public double evaluate(GameState root, GameState leaf, int me) {
        int opp = opponent(me);
        if (leaf.result().isPresent()) {
            int winner = leaf.result().get().winner();
            return winner < 0 ? 0 : winner == me ? WIN : -WIN;
        }
        int round = root.round();
        double value = weights.card() * plan.cards(round) * (leaf.zoneSize(me, Zone.HAND) - leaf.zoneSize(opp, Zone.HAND))
                + held(leaf, me) + answers(leaf, me);
        if (leaf.round() != root.round()) {
            int gained = (leaf.roundWins(me) - root.roundWins(me)) - (leaf.roundWins(opp) - root.roundWins(opp));
            return value + weights.roundWin() * plan.roundWin(round) * gained;
        }
        return value + weights.tempo() * (leaf.score(me) - leaf.score(opp)) + engine(leaf, me) - engine(leaf, opp);
    }

    /// What `me`'s hand is worth kept for a later round: [Weights#hold] per provision point, unless
    /// the round is the last or losing it loses the match.
    double held(GameState state, int me) {
        if (weights.hold() == 0) {
            return 0;
        }
        var rules = state.rules();
        if (state.round() >= rules.maxRounds() || state.roundWins(opponent(me)) >= rules.roundsToWin() - 1) {
            return 0;
        }
        int provisions = 0;
        for (int id : state.cards(me, Zone.HAND)) {
            provisions += state.def(id).provision();
        }
        return weights.hold() * provisions;
    }

    /// What the removal in `me`'s hand is worth beyond its card: [Weights#answer] each.
    double answers(GameState state, int me) {
        if (weights.answer() == 0) {
            return 0;
        }
        int count = 0;
        for (int id : state.cards(me, Zone.HAND)) {
            if (classes.is(state.def(id), CardClass.REMOVAL)) {
                count++;
            }
        }
        return weights.answer() * count;
    }

    /// Points a side is expected to gain later from what is on its board and in its command zone.
    public double engine(GameState state, int side) {
        double value = 0;
        for (var row : Row.values()) {
            var zone = row.zone();
            for (int index = 0, size = state.zoneSize(side, zone); index < size; index++) {
                int id = state.cardAt(side, zone, index);
                value += weights.armor() * state.armor(id);
                if (state.hasStatus(id, Status.SHIELD)) {
                    value += weights.shield();
                }
                value += weights.vitality() * state.vitality(id);
                if (!state.hasStatus(id, Status.LOCK)) {
                    value += weights.charge() * usableCharges(state, id);
                }
            }
        }
        int leader = state.leaderInstance(side);
        if (leader >= 0 && state.zoneOf(leader) == Zone.COMMAND) {
            value += weights.charge() * usableCharges(state, leader);
        }
        for (var row : Row.values()) {
            var effect = state.rowEffect(side, row);
            if (effect.isPresent()) {
                value -= weights.hazard() * effect.get().expectedDamage(Board.row(state, side, row).size(),
                        state.rowEffectTurns(side, row));
            }
        }
        return value;
    }

    /// Charges left; an unlimited (cooldown) order counts as one, since using it costs nothing.
    private static int usableCharges(GameState state, int id) {
        int charges = state.charges(id);
        return charges < 0 ? 1 : charges;
    }
}
