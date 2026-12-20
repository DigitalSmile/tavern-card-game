package io.github.digitalsmile.tavern.app.card.face;

import java.util.OptionalInt;

/// The numbers the inspect view's portrait shows (ADR 0055): the card's power and armor now, in
/// the card database's digits on its frame.
///
/// @param power the power, [#NONE] for none (not a unit)
/// @param tint  the power's colour (opaque ARGB) above or below the printed value; empty at it
/// @param armor the armor, 0 for none
public record PortraitMarks(int power, OptionalInt tint, int armor) {

    /// No power on the face.
    public static final int NONE = -1;
    /// The printed face: no numbers that change in play.
    public static final PortraitMarks PRINTED = new PortraitMarks(NONE, OptionalInt.empty(), 0);

    public PortraitMarks {
        if (power < NONE || armor < 0) {
            throw new IllegalArgumentException("power " + power + ", armor " + armor);
        }
        if (tint == null) {
            throw new IllegalArgumentException("no tint");
        }
    }
}
