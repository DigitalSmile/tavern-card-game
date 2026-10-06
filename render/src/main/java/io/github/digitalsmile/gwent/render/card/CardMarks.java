package io.github.digitalsmile.gwent.render.card;

/// What changes on a card in play and is drawn on its face by the card shader (ADR 0053): its power
/// and armor in gwent.one's digits from the number sheet, and the Shield status as a golden ward.
///
/// @param power  the power to draw, [#NONE] for none (a special, or the simple style, whose numbers
///               the overlay paints)
/// @param tone   how the power reads against the printed value
/// @param armor  the armor to draw, 0 for none
/// @param shield whether the card is shielded
public record CardMarks(int power, Tone tone, int armor, boolean shield) {

    /// No number on the face.
    public static final int NONE = -1;
    /// Nothing drawn: no numbers, no shield.
    public static final CardMarks PLAIN = new CardMarks(NONE, Tone.BASE, 0, false);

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
        if (power < NONE || armor < 0) {
            throw new IllegalArgumentException("power " + power + ", armor " + armor);
        }
        if (tone == null) {
            throw new IllegalArgumentException("no tone");
        }
    }

    /// The instance's third float: the power and its tone (`power + 1000 × tone`), -1 for none.
    public float packedPower() {
        return power == NONE ? -1 : power + 1000f * tone.ordinal();
    }

    /// The instance's fourth float: the armor, plus 1000 when shielded.
    public float packedArmor() {
        return armor + (shield ? 1000f : 0);
    }
}
