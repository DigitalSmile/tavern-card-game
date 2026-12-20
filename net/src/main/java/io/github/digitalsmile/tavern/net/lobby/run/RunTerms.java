package io.github.digitalsmile.tavern.net.lobby.run;

import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.collection.AllowanceRules;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.Payout;
import io.github.digitalsmile.tavern.tournament.stake.StakeRules;

import java.util.Objects;

/// What a multiplayer `run` plays for (game-flow 7.5, setup step 6: "for `run` also Stakes, Pot band, `payout`
/// and the allowance numbers"; ADR 0231). A game under `open` keeps them but plays for nothing.
///
/// @param stakes     whether cards are at risk, the Pot's band and how it is paid out
/// @param allowances the Provision allowance's numbers: where each entrant starts, what a Series and a Cup add
public record RunTerms(StakeRules stakes, AllowanceRules allowances) {

    /// Stakes on with a Pot of band I split three ways, and game-flow 4.4's allowances.
    public static final RunTerms STANDARD = standard(RuleSet.STANDARD);

    public RunTerms {
        Objects.requireNonNull(stakes, "stakes");
        Objects.requireNonNull(allowances, "allowances");
    }

    /// Stakes on with a Pot of band I split three ways, and game-flow 4.4's allowances from `rules`' base.
    public static RunTerms standard(RuleSet rules) {
        return new RunTerms(new StakeRules(true, Band.I, Payout.SPLIT), AllowanceRules.standard(rules));
    }

    public RunTerms withStakes(StakeRules value) {
        return new RunTerms(value, allowances);
    }

    public RunTerms withAllowances(AllowanceRules value) {
        return new RunTerms(stakes, value);
    }
}
