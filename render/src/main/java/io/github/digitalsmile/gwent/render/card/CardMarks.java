package io.github.digitalsmile.gwent.render.card;

import java.util.Objects;
import java.util.Set;

/// What changes on a card in play and is drawn on its face by the card shader (ADR 0053): its power
/// and armor in gwent.one's digits from the number sheet, and its statuses (ADR 0068; design system
/// 6.3): the Shield's golden ward, Lock's chains, Poison's film, Veil's shimmer, Doomed's edge, and
/// Spying's and Resilience's marks.
///
/// @param power    the power to draw, [#NONE] for none (a special, or the simple style, whose numbers
///                 the overlay paints)
/// @param tone     how the power reads against the printed value
/// @param armor    the armor to draw, 0 for none
/// @param statuses what it carries that shows on its surface
public record CardMarks(int power, Tone tone, int armor, Set<CardStatus> statuses) {

    /// No number on the face.
    public static final int NONE = -1;
    /// Nothing drawn: no numbers, no status.
    public static final CardMarks PLAIN = new CardMarks(NONE, Tone.BASE, 0, Set.of());
    /// What [#packedArmor] multiplies the statuses' bits by.
    static final int STATUS_STEP = 1000;

    /// A power at, above or below its printed value: white, green or red.
    public enum Tone {
        BASE,
        BOOSTED,
        DAMAGED;

        /// The tone of a power `delta` above (positive) or below (negative) the printed value.
        public static Tone of(int delta) {
            return delta > 0 ? BOOSTED : delta < 0 ? DAMAGED : BASE;
        }
    }

    public CardMarks {
        if (power < NONE || armor < 0 || armor >= STATUS_STEP) {
            throw new IllegalArgumentException("power " + power + ", armor " + armor);
        }
        Objects.requireNonNull(tone, "tone");
        statuses = Set.copyOf(statuses);
    }

    /// Marks with the Shield alone, or no status.
    public CardMarks(int power, Tone tone, int armor, boolean shield) {
        this(power, tone, armor, shield ? Set.of(CardStatus.SHIELD) : Set.of());
    }

    /// Whether the card is shielded.
    public boolean shield() {
        return statuses.contains(CardStatus.SHIELD);
    }

    /// The instance's third float: the power and its tone (`power + 1000 × tone`), -1 for none.
    public float packedPower() {
        return power == NONE ? -1 : power + 1000f * tone.ordinal();
    }

    /// The instance's fourth float: the armor, plus 1000 times the statuses' bits ([CardStatus#mask]):
    /// 1000 alone is the Shield, as before ADR 0068.
    public float packedArmor() {
        return armor + (float) STATUS_STEP * CardStatus.mask(statuses);
    }
}
