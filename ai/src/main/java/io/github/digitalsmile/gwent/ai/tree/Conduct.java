package io.github.digitalsmile.gwent.ai.tree;

/// How a Character takes its search's answer, beyond the most visited action (ADR 0105): rules of
/// Signature and Flaws that read the search's statistics rather than filter actions.
///
/// @param worstCase within this many points of the best line, the line of the best worst case
///                  (Barnabas-Basil Foulty: 2); 0 for none
/// @param safePass  pass once the search puts the round won after a pass at this chance or more
///                  (Raymond Maarloeve: 0.8, "the player's winning reply under 20 %"); 0 for none
/// @param tilt      risk gained per gold of its own lost to a graveyard or banished (Zyvik: 0.25)
public record Conduct(double worstCase, double safePass, double tilt) {

    /// The most visited action, risk as the Values say.
    public static final Conduct PLAIN = new Conduct(0, 0, 0);

    public Conduct {
        if (!(worstCase >= 0) || !(safePass >= 0 && safePass <= 1) || !(tilt >= 0 && tilt <= 1)) {
            throw new IllegalArgumentException("a conduct out of range: " + worstCase + ", " + safePass + ", " + tilt);
        }
    }

    /// This conduct and `other`'s, each taking the stronger.
    public Conduct and(Conduct other) {
        return new Conduct(Math.max(worstCase, other.worstCase), Math.max(safePass, other.safePass),
                Math.max(tilt, other.tilt));
    }
}
