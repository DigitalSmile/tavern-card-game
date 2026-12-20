package io.github.digitalsmile.tavern.cards.script.neutral.shupe;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.neutral.shupe.ShupeCards.*;

/// One of the adventures Shupe's Day Off sends Shupe on: its special card and the five Shupe units
/// it offers, in the order of the dump's `related` list. The units of one adventure share the
/// adventure's name ("Shupe: Mage"), so they have no public card constants of their own.
public enum Adventure {
    MAGE(SHUPE_MAGE, MAGE_HANDS, MAGE_MOVE, MAGE_ROW_EFFECTS, MAGE_SPLIT, MAGE_SPAWN),
    HUNTER(SHUPE_HUNTER, HUNTER_PLAY, HUNTER_DAMAGE, HUNTER_ARTIFACT, HUNTER_DESTROY, HUNTER_ROW_EFFECT),
    KNIGHT(SHUPE_KNIGHT, KNIGHT_DAMAGE, KNIGHT_LOCK, KNIGHT_HAND_BOOST, KNIGHT_RESILIENCE, KNIGHT_BOOST);

    private final int card;
    private final int[] units;

    Adventure(int card, int... units) {
        this.card = card;
        this.units = units;
    }

    /// The adventure's special card ("Send Shupe to …").
    public int card() {
        return card;
    }

    /// The Shupe units the adventure offers.
    public List<Integer> units() {
        return Arrays.stream(units).boxed().toList();
    }

    int[] unitIds() {
        return units.clone();
    }

    /// The special cards of all adventures, the order Shupe's Day Off offers them in.
    public static int[] cards() {
        return Arrays.stream(values()).mapToInt(Adventure::card).toArray();
    }
}
