package io.github.digitalsmile.tavern.roster.character;

import io.github.digitalsmile.tavern.ai.belief.Source;
import io.github.digitalsmile.tavern.ai.tree.Budget;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

/// A Character's strength band (game-flow 2.3): T1 Tavern to T5 Collector, with its default Budget and
/// belief.
/// The Profile names it; the calibration tunes each Character's Budget until its measured Elo sits in
/// the band (ADR 0107). Not the AI's `Tier`, which names the kind of agent.
public enum StrengthTier {
    /// Tavern.
    T1(1.0, 800, 1000, new Budget(150, 3.0, 0.9, 1, Optional.of(Duration.ofMillis(1500))), Source.FACTION, true),
    /// Local champion.
    T2(1.5, 1100, 1300, new Budget(800, 1.5, 0.7, 1, Optional.of(Duration.ofMillis(1500))), Source.ARCHETYPE,
            false),
    /// High stakes.
    T3(2.25, 1400, 1600, new Budget(4_000, 0.5, 0.45, 2, Optional.of(Duration.ofMillis(1500))), Source.ARCHETYPE,
            true),
    /// Master.
    T4(3.5, 1700, 1900, new Budget(15_000, 0, 0.25, 2, Optional.of(Duration.ofSeconds(3))), Source.REMEMBERED,
            true),
    /// Collector: the grand master; "time cap only", so its iterations are what 3 s allow on a fast
    /// machine, and a batch without a clock counts them.
    T5(5.0, 2000, 2200, new Budget(60_000, 0, 0, 2, Optional.of(Duration.ofSeconds(3))), Source.EXACT, true);

    private final double scoreFactor;
    private final int low;
    private final int high;
    private final Budget budget;
    private final Source source;
    private final boolean counting;

    StrengthTier(double scoreFactor, int low, int high, Budget budget, Source source, boolean counting) {
        this.scoreFactor = scoreFactor;
        this.low = low;
        this.high = high;
        this.budget = budget;
        this.source = source;
        this.counting = counting;
    }

    /// 1 to 5.
    public int number() {
        return ordinal() + 1;
    }

    /// Score's `T` against a Character of this Tier (game-flow 4.1).
    public double scoreFactor() {
        return scoreFactor;
    }

    /// The lowest Elo of the band (game-flow 2.5).
    public int low() {
        return low;
    }

    /// The highest Elo of the band; T5's is open, and this is where its middle is taken from.
    public int high() {
        return high;
    }

    /// Whether `elo` lies in the band, its ends included; T5's has no top (game-flow 2.5: "T5 2000 and up").
    public boolean contains(double elo) {
        return outside(elo) == 0;
    }

    /// How far `elo` lies outside the band; 0 inside it. T5's has no top.
    public double outside(double elo) {
        return outside(elo, 0);
    }

    /// How far `elo` lies outside the band less `margin` at each end; 0 inside it. T5's open top has no
    /// margin.
    public double outside(double elo, int margin) {
        double top = this == T5 ? Double.POSITIVE_INFINITY : high - margin;
        return Math.max(0, Math.max(low + margin - elo, elo - top));
    }

    /// The Budget a Character of this Tier thinks with unless its Profile says otherwise: game-flow
    /// 2.3's starting values (iterations, `σ`, `λ`, the time cap) and a depth (ADR 0103). The
    /// calibration writes its tuned Budgets into the Profiles (ADR 0107).
    public Budget budget() {
        return budget;
    }

    /// Where a Character of this Tier believes the opponent's unknown cards come from (game-flow 2.3,
    /// ADR 0104): the Home faction (T1), the archetype (T2, T3), the Dossier's list (T4), the mirror (T5).
    public Source source() {
        return source;
    }

    /// Whether its belief counts the cards seen out of it: all but T2 ("archetype inferred from cards
    /// seen", against T3's "plus exact card counting").
    public boolean counting() {
        return counting;
    }

    /// The Elo a Character of this Tier stands for when the calibration has not measured it: the band's
    /// middle (ADR 0165).
    public int placeholderElo() {
        return (low + high) / 2;
    }

    /// The rating band of `rating` (game-flow glossary): the Tier whose band contains it, or the band
    /// below when it falls between two; T1 below them all.
    public static StrengthTier ofRating(int rating) {
        var values = values();
        for (int i = values.length - 1; i > 0; i--) {
            if (rating >= values[i].low) {
                return values[i];
            }
        }
        return T1;
    }

    /// `T1` … `T5`.
    public static StrengthTier parse(String word) {
        return Arrays.stream(values()).filter(tier -> tier.name().equals(word)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no Tier " + word));
    }
}
