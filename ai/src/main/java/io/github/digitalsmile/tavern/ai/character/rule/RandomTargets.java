package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.random.SplitMix;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.GameState;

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

    /// SplitMix64's first value from `value`: neighbouring facts give unrelated picks.
    private static int scramble(long value) {
        return (int) SplitMix.at(value, 0);
    }
}
