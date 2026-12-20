package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.ai.tree.Budget;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.roster.store.RosterFiles;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The installed calibration belongs to the installed Character files (ADR 0107): each Character's Elo in
/// `calibration.json` was measured at the Budget its file holds now. A Budget edited by hand, or a run's
/// `calibration.json` installed without its `apply`, leaves the ratings and so `calibrate check` meaning
/// nothing. Whether the Characters sit in their bands is `calibrate check`'s question (ADR 0208): it waits on
/// the owner's runs, so no test asks it.
class InstalledCalibrationTest {

    /// `budget` without its time cap, which the calibration does not record.
    private static Budget uncapped(Budget budget) {
        return new Budget(budget.iterations(), budget.noise(), budget.prior(), budget.depth(), budget.slip(),
                budget.blunder(), Optional.empty());
    }

    @Test
    void everyCharacterWasMeasuredAtTheBudgetItsFileHolds() {
        // given: the roster's calibration and its Characters
        var measured = RosterFiles.read("calibration.json").asObject().object("characters");
        var differing = new ArrayList<String>();
        // when: each Character's measured Budget is set beside its file's
        for (var character : Roster.standard().all()) {
            var spec = measured.object(character.id()).string("budget");
            if (!uncapped(BudgetSpec.parse(spec)).equals(uncapped(character.budget()))) {
                differing.add(character.id() + " measured at " + spec + ", holds " + BudgetSpec.format(character.budget()));
            }
        }
        // then: none differs
        assertEquals(List.of(), differing);
    }

    @Test
    void everyCharacterIsMeasuredAndEveryDeckRated() {
        var check = CalibrationCheck.of(Calibration.standard(), Roster.standard().all(),
                DeckPool.standard().all().stream().map(PredefinedDeck::id).toList());

        assertEquals(List.of(), check.unmeasured());
        assertEquals(List.of(), check.decks());
        assertTrue(check.matches() >= CalibrationCheck.MIN_MATCHES, "games per pair: " + check.matches());
    }
}
