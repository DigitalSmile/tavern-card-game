package io.github.digitalsmile.tavern.ai.habit;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.Arrays;
import java.util.List;

/// The Habit score `H(a)` of game-flow 2.1: how much a deck's Habits like an action, in `0..1`.
///
/// A neutral action scores [#NEUTRAL]; every [Lean] that holds for it adds its weight, and the sum is
/// clamped to `0..1`. A [Move#EFFICIENT] lean scales its weight by the unit's points per provision
/// within the hand's playable units: the best gets all of it, the worst none.
///
/// The score reads only what the acting player may know: the cards the action names (its own hand,
/// the board) and the round.
///
/// @param leans every lean of the Habits, in order
public record Prior(List<Lean> leans) {

    /// The score of an action no Habit speaks of.
    public static final double NEUTRAL = 0.5;
    /// A deck without Habits: every action is neutral.
    public static final Prior NONE = new Prior(List.of());

    public Prior {
        leans = List.copyOf(leans);
    }

    /// The prior of `habits`, every lean of each.
    public static Prior of(List<Habit> habits) {
        return new Prior(habits.stream().flatMap(habit -> habit.leans().stream()).toList());
    }

    /// Whether every action scores [#NEUTRAL].
    public boolean neutral() {
        return leans.isEmpty();
    }

    /// The scores of `actions`, all legal for the player to act in `state`, in their order.
    public double[] scores(GameState state, List<Action> actions) {
        var scores = new double[actions.size()];
        if (leans.isEmpty()) {
            Arrays.fill(scores, NEUTRAL);
            return scores;
        }
        int me = state.activePlayer();
        boolean efficient = leans.stream().anyMatch(lean -> lean.move() == Move.EFFICIENT);
        var range = efficient ? efficiency(state, actions) : null;
        for (int i = 0; i < scores.length; i++) {
            double sum = NEUTRAL;
            for (var lean : leans) {
                if (lean.holdsIn(state.round())) {
                    sum += lean.weight() * share(lean, state, me, actions.get(i), range);
                }
            }
            scores[i] = Math.clamp(sum, 0, 1);
        }
        return scores;
    }

    /// How much of `lean`'s weight `action` takes: 0 or 1, or a fraction for an efficiency lean.
    private static double share(Lean lean, GameState state, int me, Action action, double[] range) {
        return switch (lean.move()) {
            case PLAY -> switch (action) {
                case PlayCard(int id, var _, int _) -> test(lean, state, id);
                case PlaySpecial(int id) -> test(lean, state, id);
                default -> 0;
            };
            case ORDER -> action instanceof UseOrder(int id) ? test(lean, state, id) : 0;
            case LEADER -> action instanceof UseLeader ? 1 : 0;
            case TARGET_ENEMY -> target(lean, state, me, action, true);
            case TARGET_ALLY -> target(lean, state, me, action, false);
            case PASS -> action instanceof Pass ? 1 : 0;
            case EFFICIENT -> {
                if (!(action instanceof PlayCard(int id, var _, int _)) || state.def(id).type() != CardType.UNIT
                        || range[1] <= range[0]) {
                    yield 0;
                }
                yield (efficiency(state, id) - range[0]) / (range[1] - range[0]);
            }
        };
    }

    private static double test(Lean lean, GameState state, int id) {
        return lean.card().matches(state.def(id)) ? 1 : 0;
    }

    private static double target(Lean lean, GameState state, int me, Action action, boolean enemy) {
        if (!(action instanceof Choose(var selection))
                || state.pendingChoice().map(PendingChoice::kind).orElse(null) != ChoiceKind.TARGET) {
            return 0;
        }
        for (int id : selection) {
            if (id >= 0 && id < state.instanceCount() && (state.sideOf(id) != me) == enemy
                    && lean.card().matches(state.def(id))) {
                return 1;
            }
        }
        return 0;
    }

    /// The lowest and highest points per provision of the units `actions` play.
    private static double[] efficiency(GameState state, List<Action> actions) {
        double low = Double.POSITIVE_INFINITY;
        double high = Double.NEGATIVE_INFINITY;
        for (var action : actions) {
            if (action instanceof PlayCard(int id, var _, int _) && state.def(id).type() == CardType.UNIT) {
                double value = efficiency(state, id);
                low = Math.min(low, value);
                high = Math.max(high, value);
            }
        }
        return new double[]{low, high};
    }

    private static double efficiency(GameState state, int id) {
        var def = state.def(id);
        return (double) (state.power(id) + state.armor(id)) / Math.max(1, def.provision());
    }
}
