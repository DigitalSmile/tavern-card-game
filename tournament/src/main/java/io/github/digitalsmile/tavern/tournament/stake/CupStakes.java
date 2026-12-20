package io.github.digitalsmile.tavern.tournament.stake;

import java.util.Objects;
import java.util.Optional;

/// What a Modern Cup puts at risk as it stands (ADR 0185): its rules, its Pot, and the Escrow of the player's
/// Series under way, once both Stakes are set (or none).
///
/// @param rules  the Cup's Stakes
/// @param pot    the cards paid in
/// @param escrow what the player's Series under way is played for; empty until it is settled
public record CupStakes(StakeRules rules, Pot pot, Optional<Escrow> escrow) {

    public CupStakes {
        Objects.requireNonNull(rules, "rules");
        Objects.requireNonNull(pot, "pot");
        Objects.requireNonNull(escrow, "escrow");
    }

    /// A Cup just entered, its Pot paid.
    public static CupStakes entered(StakeRules rules, Pot pot) {
        return new CupStakes(rules, pot, Optional.empty());
    }

    public CupStakes withEscrow(Optional<Escrow> value) {
        return new CupStakes(rules, pot, value);
    }
}
