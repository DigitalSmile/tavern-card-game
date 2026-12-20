package io.github.digitalsmile.tavern.ai.tree;

import io.github.digitalsmile.tavern.ai.tree.TreeSearch.Result;
import io.github.digitalsmile.tavern.ai.tree.TreeSearch.Visit;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/// How a search takes its answer from the root's statistics (game-flow 2.1, ADR 0105): the root
/// action of the most visits, or with [Risk] the best `Q + WEIGHT · risk · spread` within half of
/// them; then the [Conduct]'s rules, which may take the best worst case among lines of about the same
/// value, a unit over a special card of about the same value, or a pass once the round looks won.
final class RootChoice {

    private final Conduct conduct;

    RootChoice(Conduct conduct) {
        this.conduct = conduct;
    }

    /// The outcome of `iterations` iterations from `root`: the chosen action among the real root
    /// actions `real` (by edge, in [Branching][io.github.digitalsmile.tavern.ai.search.Branching]'s
    /// order) that have a visited child, the first of `legal` when none has.
    Result result(Node root, LinkedHashMap<ActionKey, Action> real, List<Action> legal, int iterations, Risk risk) {
        var visits = new ArrayList<Visit>();
        var nodes = new ArrayList<Node>();
        real.forEach((key, action) -> {
            var child = root.children.get(key);
            if (child != null && child.visits > 0) {
                visits.add(new Visit(action, child.visits, child.mean()));
                nodes.add(child);
            }
        });
        if (visits.isEmpty()) {
            return new Result(legal.getFirst(), iterations, List.of());
        }
        int pick = pick(visits, nodes, risk);
        var chosen = visits.get(pick).action();
        visits.sort((a, b) -> Integer.compare(b.visits(), a.visits()));
        return new Result(chosen, iterations, List.copyOf(visits));
    }

    /// The index of the root action to take of `visits` (their nodes in `nodes`): the most visited, or
    /// with `risk` the best `Q + WEIGHT · risk · spread` within half of it, then the [Conduct]'s worst
    /// case, units first and safe pass.
    int pick(List<Visit> visits, List<Node> nodes, Risk risk) {
        int most = visits.stream().mapToInt(Visit::visits).max().orElseThrow();
        int pick = -1;
        double best = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < visits.size(); i++) {
            var visit = visits.get(i);
            if (!risk.considers(visit.visits(), most)) {
                continue;
            }
            double score = risk.score(visit.mean(), nodes.get(i));
            if (score > best) {
                best = score;
                pick = i;
            }
        }
        if (conduct.worstCase() > 0) {
            pick = worstCase(visits, nodes, most);
        }
        if (conduct.unitsFirst() > 0 && visits.get(pick).action() instanceof PlaySpecial) {
            pick = unitsFirst(visits, nodes, most, pick);
        }
        if (conduct.safePass() > 0) {
            for (int i = 0; i < visits.size(); i++) {
                var node = nodes.get(i);
                if (visits.get(i).action() instanceof Pass && 4 * node.visits >= most
                        && node.roundRate() >= conduct.safePass()) {
                    pick = i;
                }
            }
        }
        return pick;
    }

    /// Among the actions within half of the most visits whose mean is within [Conduct#worstCase] points
    /// of the best mean, the one whose worst line is the best.
    private int worstCase(List<Visit> visits, List<Node> nodes, int most) {
        double best = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < visits.size(); i++) {
            if (2 * visits.get(i).visits() >= most) {
                best = Math.max(best, points(nodes.get(i).mean()));
            }
        }
        int pick = -1;
        double safest = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < visits.size(); i++) {
            var node = nodes.get(i);
            if (2 * visits.get(i).visits() >= most && points(node.mean()) >= best - conduct.worstCase()
                    && node.worst > safest) {
                safest = node.worst;
                pick = i;
            }
        }
        return pick;
    }

    /// For a special card picked at `pick`: the best unit played among the actions within half of the
    /// most visits whose mean is within [Conduct#unitsFirst] points of the special's; the special
    /// without one.
    private int unitsFirst(List<Visit> visits, List<Node> nodes, int most, int pick) {
        double floor = points(nodes.get(pick).mean()) - conduct.unitsFirst();
        int unit = pick;
        double best = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < visits.size(); i++) {
            double mean = points(nodes.get(i).mean());
            if (visits.get(i).action() instanceof PlayCard && 2 * visits.get(i).visits() >= most && mean >= floor
                    && mean > best) {
                best = mean;
                unit = i;
            }
        }
        return unit;
    }

    /// A value back in points: the inverse of the search's squashing by [TreeSearch#SCALE].
    static double points(double value) {
        double x = Math.clamp(2 * value - 1, -0.999_999, 0.999_999);
        return TreeSearch.SCALE * 0.5 * Math.log((1 + x) / (1 - x));
    }
}
