package io.github.digitalsmile.tavern.ai.tree;

/// How a Character takes its search's answer, beyond the most visited action (ADR 0105): rules of
/// Signature and Flaws that read the search's statistics rather than filter actions, and the risk a
/// Flaw makes rise during a match (ADR 0116).
///
/// @param worstCase  within this many points of the best line, the line of the best worst case
///                   (Barnabas-Basil Foulty: 2); 0 for none
/// @param safePass   pass once the search puts the round won after a pass at this chance or more
///                   (Raymond Maarloeve: 0.8, "the player's winning reply under 20 %"); 0 for none
/// @param tilt       risk gained per gold of its own lost to a graveyard or banished (Zyvik: 0.25)
/// @param unitsFirst within this many points, a unit played over a special card (Seherim: 2); 0 for none
/// @param hunger     risk gained after [#HUNGRY] of its own card plays without a Consume (Vetala); 0 for none
/// @param gamble     risk gained per round it has lost (Patrick Hazelnutt); 0 for none
public record Conduct(double worstCase, double safePass, double tilt, double unitsFirst, double hunger,
                      double gamble) {

    /// The most visited action, risk as the Values say.
    public static final Conduct PLAIN = new Conduct(0, 0, 0);
    /// The own card plays without a Consume after which a hungry Character's risk rises.
    public static final int HUNGRY = 2;

    public Conduct {
        if (!(worstCase >= 0) || !(safePass >= 0 && safePass <= 1) || !(tilt >= 0 && tilt <= 1)
                || !(unitsFirst >= 0) || !(hunger >= 0 && hunger <= 1) || !(gamble >= 0 && gamble <= 1)) {
            throw new IllegalArgumentException("a conduct out of range: " + worstCase + ", " + safePass + ", " + tilt
                    + ", " + unitsFirst + ", " + hunger + ", " + gamble);
        }
    }

    /// A conduct of the first release's three kinds (ADR 0105).
    public Conduct(double worstCase, double safePass, double tilt) {
        this(worstCase, safePass, tilt, 0, 0, 0);
    }

    /// This conduct with `value` as [#unitsFirst].
    public Conduct withUnitsFirst(double value) {
        return new Conduct(worstCase, safePass, tilt, value, hunger, gamble);
    }

    /// This conduct with `value` as [#hunger].
    public Conduct withHunger(double value) {
        return new Conduct(worstCase, safePass, tilt, unitsFirst, value, gamble);
    }

    /// This conduct with `value` as [#gamble].
    public Conduct withGamble(double value) {
        return new Conduct(worstCase, safePass, tilt, unitsFirst, hunger, value);
    }

    /// Whether the risk it takes changes during a match.
    public boolean movesRisk() {
        return tilt > 0 || hunger > 0 || gamble > 0;
    }

    /// This conduct and `other`'s, each taking the stronger.
    public Conduct and(Conduct other) {
        return new Conduct(Math.max(worstCase, other.worstCase), Math.max(safePass, other.safePass),
                Math.max(tilt, other.tilt), Math.max(unitsFirst, other.unitsFirst), Math.max(hunger, other.hunger),
                Math.max(gamble, other.gamble));
    }
}
