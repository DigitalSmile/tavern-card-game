package io.github.digitalsmile.gwent.ai.character.rule;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.resolution.ChoiceKind;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
import io.github.digitalsmile.gwent.rules.state.GameState;

import java.util.Comparator;
import java.util.List;

/// "Targets at random among legal targets" (Dodger, ADR 0116): at a target or row question he answers,
/// one pick is kept, the others are never considered. The pick is a mix of public facts (the round,
/// the turn, the asking card, the number of options and the picks left), so every sample of the search
/// sees the same one and the search cannot steer it. Declining stays only when it is the one answer.
public record RandomTargets() implements FlawRule {

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        var choice = state.pendingChoice();
        if (choice.isEmpty() || choice.get().player() != me || choice.get().source() < 0
                || !asksForTarget(choice.get())) {
            return legal;
        }
        var picks = legal.stream().filter(action -> action instanceof Choose(var selection)
                        && !selection.isEmpty() && !selection.contains(PendingChoice.DECLINE))
                .map(Choose.class::cast).sorted(Comparator.comparing(RandomTargets::key)).toList();
        if (picks.size() <= 1) {
            return picks.isEmpty() ? legal : List.copyOf(picks);
        }
        var asked = choice.get();
        long mix = state.round();
        mix = mix * 31 + state.turn();
        mix = mix * 31 + asked.source();
        mix = mix * 31 + asked.options().size();
        mix = mix * 31 + asked.remaining();
        return List.of(picks.get(Math.floorMod(scramble(mix), picks.size())));
    }

    private static boolean asksForTarget(PendingChoice choice) {
        return choice.kind() == ChoiceKind.TARGET || choice.kind() == ChoiceKind.ROW && !choice.placement();
    }

    private static int key(Choose choose) {
        return choose.selection().getFirst();
    }

    /// SplitMix64's finaliser: neighbouring facts give unrelated picks.
    private static int scramble(long value) {
        long z = value + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return (int) (z ^ (z >>> 31));
    }
}
