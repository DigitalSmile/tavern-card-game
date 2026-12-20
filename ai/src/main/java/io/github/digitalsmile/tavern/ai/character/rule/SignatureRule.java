package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.ai.policy.ActionFilter;

/// A Signature rule (game-flow 2.1, ADR 0099): a hard rule the Character never breaks, as a filter on
/// its legal actions, kept at every own decision of the search. The rules that read card classes
/// (ADR 0105) are read from a file without them and learn them with [#knowing]; the two rules that
/// read the search's statistics are the search's `Conduct` instead.
public sealed interface SignatureRule extends ActionFilter
        permits AnswerEngines, BoostGraceFirst, DrawFirst, HoldBestGoldUntil, KeepAnswer, LockFirstEngine, NeverDryPass,
        NeverPassFirst, NoConcedeAfterGold, NoGoldIn, NoLeaderBefore, NoLeaderBeforeTheirGold, NoLossOnEvenCards,
        NotStrongestFirst, OpenWithStrongest, PassAtLead, PassWhenAheadAfterTheirPass, ProtectFirst, RisingProvision,
        RowEffectOn, Riposte, StopAtCardParity,
        NeverPassBehind, PassWhenAhead, WoundBeforePayoff, FinishWounded, FinisherLast, SpareGolds,
        AnswerDamage, BalanceRows, BleedToPassPoint, MoveFromFullestRow, NewCategoryFirst, NoBleed, NoCardDown,
        NoPassHolding, OpenWithEngine,
        PlayStrongest, NoPassBeforePlays, KeepForLastSay, ConsumeLargest, PassAtMargin, NoPassWhileEngines,
        HoldAnswerToTheirLast, BleedAfterWinning {

    /// This rule knowing what the cards do; the same rule if it needs no classes.
    default SignatureRule knowing(CardClasses classes) {
        return this;
    }
}
