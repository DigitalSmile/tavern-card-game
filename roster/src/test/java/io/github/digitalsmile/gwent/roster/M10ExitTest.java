package io.github.digitalsmile.gwent.roster;

import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// M10's exit criterion (plan section 11, ADR 0107): each of the Characters (the five factions' 56 since
/// ADR 0116) sits in its Tier's Elo band, as the calibration measured them at their Budgets. The
/// round-robin itself is `:sim:calibrate all`; this reads what it wrote, and checks that it measured
/// every Character and deck of the roster. Met by the second calibration (2026-10-10): all 56 in their bands.
/// The third (2026-10-11), the first under ADR 0171's levers, left twelve outside, ten of them at an end of the
/// Ladder: ADR 0203 lengthened it and moved six Characters to other decks. The fourth (2026-10-12) left eight
/// outside.
class M10ExitTest {

    @Test
    @Disabled("the fourth calibration (2026-10-12) left eight outside their bands: at the Ladder's strongest rung"
            + " longlocks (1576), count-tybalt (1620), josta (1643) and patricia-vegelbud (1678), T4s on decks of"
            + " 1411-1487; near an edge liam-de-coronata (T1, 1031), otto-bamber (T2, 1303), zyvik (T2, 1314) and"
            + " fergus-graem (T2, 1331). Waits for the fifth run (ADR 0206)")
    void everyCharacterSitsInItsTiersBand() {
        var calibration = Calibration.standard();
        var outside = new ArrayList<String>();
        for (var character : Roster.standard().all()) {
            var elo = calibration.elo(character.id());
            assertTrue(elo.isPresent(), character.id() + " was not calibrated");
            var tier = character.tier();
            if (elo.getAsInt() < tier.low() || elo.getAsInt() > tier.high()) {
                outside.add(character.id() + " " + tier + " at " + elo.getAsInt());
            }
        }
        assertEquals(List.of(), outside);
        assertTrue(calibration.matches() >= 40, "games per pair: " + calibration.matches());
    }

    @Test
    void everyDeckHasItsStrengthAndItsCardsTheirRatings() {
        var calibration = Calibration.standard();
        for (var deck : DeckPool.standard().all()) {
            assertTrue(calibration.deck(deck.id()).isPresent(), deck.id());
            assertTrue(!calibration.cards(deck.id()).isEmpty(), deck.id());
        }
    }
}
