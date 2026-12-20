package io.github.digitalsmile.tavern.tournament.stake;

import io.github.digitalsmile.tavern.tournament.cup.CupPreset;
import io.github.digitalsmile.tavern.tournament.cup.CupRules;

import java.util.Objects;

/// A Modern Cup's Stakes (game-flow 7.3, step 3: "Stakes on or off, Pot band, `payout`"; ADR 0185). With Stakes
/// off no card is at risk: there is neither a Stake per Series nor a Pot.
///
/// @param on     whether cards are at risk
/// @param pot    the Pot's band
/// @param payout how the Pot is paid out
public record StakeRules(boolean on, Band pot, Payout payout) {

    /// No card at risk.
    public static final StakeRules OFF = new StakeRules(false, Band.I, Payout.SPLIT);

    public StakeRules {
        Objects.requireNonNull(pot, "pot");
        Objects.requireNonNull(payout, "payout");
    }

    /// The Stakes of a Cup of `rules`: on, split, the preset's Pot band (Tavern Cup I, High Stakes II, Masters
    /// III) or I for a custom Cup.
    public static StakeRules standard(CupRules rules) {
        var band = CupPreset.of(rules).map(preset -> switch (preset) {
            case TAVERN_CUP -> Band.I;
            case HIGH_STAKES -> Band.II;
            case MASTERS -> Band.III;
        }).orElse(Band.I);
        return new StakeRules(true, band, Payout.SPLIT);
    }

    public StakeRules withOn(boolean value) {
        return new StakeRules(value, pot, payout);
    }

    public StakeRules withPot(Band value) {
        return new StakeRules(on, value, payout);
    }

    public StakeRules withPayout(Payout value) {
        return new StakeRules(on, pot, value);
    }
}
