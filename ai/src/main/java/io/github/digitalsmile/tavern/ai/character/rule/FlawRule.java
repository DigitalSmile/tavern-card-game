package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.ai.policy.ActionFilter;

/// A Flaw that leaves actions out (game-flow 2.1: "an action it never considers", ADR 0105), kept
/// at every own decision of the search like a Signature rule.
public sealed interface FlawRule extends ActionFilter permits Grudge, ProtectLowest, WaitForTarget,
        NeverPassBehind, BiggestPlay,
        BuildOne, ReactiveRemoval, RemoveLowest,
        StackOneRow, RandomTargets, EngineOrder {

    /// This rule knowing what the cards do; the same rule if it needs no classes.
    default FlawRule knowing(CardClasses classes) {
        return this;
    }
}
