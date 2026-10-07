package io.github.digitalsmile.gwent.ai.character.rule;

import io.github.digitalsmile.gwent.ai.policy.ActionFilter;

/// A Signature rule tier 1 can keep (game-flow 2.1, ADR 0099): a hard rule the Character never
/// breaks, as a filter on its legal actions. Rules that need targets, card classes or the search's
/// beliefs wait for M10 and have no record here.
public sealed interface SignatureRule extends ActionFilter
        permits HoldBestGoldUntil, NeverDryPass, NeverPassFirst, NoConcedeAfterGold, NoGoldIn, NoLeaderBefore,
        NoLeaderBeforeTheirGold, NoLossOnEvenCards, NotStrongestFirst, OpenWithStrongest, PassAtLead,
        PassWhenAheadAfterTheirPass, RisingProvision, StopAtCardParity {
}
