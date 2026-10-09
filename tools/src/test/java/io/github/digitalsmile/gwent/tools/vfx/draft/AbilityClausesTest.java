package io.github.digitalsmile.gwent.tools.vfx.draft;

import io.github.digitalsmile.gwent.render.vfx.card.CardMoment;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbilityClausesTest {

    private static final String ARACHAS_QUEEN = "Deploy: Consume an allied unit. Order: Spawn and play Arachas Nest. "
            + "Deathwish: Spawn a base copy of the Consumed unit on this row.";

    @Test
    void eachMomentHasItsSentences() {
        var clauses = AbilityClauses.of(ARACHAS_QUEEN);
        assertEquals("Deploy: Consume an allied unit.", clauses.clause(CardMoment.DEPLOY));
        assertEquals("Order: Spawn and play Arachas Nest.", clauses.clause(CardMoment.ORDER));
        assertEquals("Deathwish: Spawn a base copy of the Consumed unit on this row.", clauses.clause(CardMoment.DEATHWISH));
        assertTrue(clauses.has(CardMoment.DEPLOY));
        assertFalse(clauses.has(CardMoment.TICK));
    }

    @Test
    void anUnmarkedSentenceGoesOnWithTheOneBeforeIt() {
        var clauses = AbilityClauses.of("Thrive.\nDeploy: Consume an allied unit. Bonded: Also Spawn a Harpy Egg on this row.");
        assertEquals("Deploy: Consume an allied unit. Bonded: Also Spawn a Harpy Egg on this row.",
                clauses.clause(CardMoment.DEPLOY));
    }

    @Test
    void aMomentWithoutSentencesReadsTheWholeText() {
        var clauses = AbilityClauses.of("Damage a unit by 4. Bloodthirst 2: Damage by 6 instead.");
        assertEquals("Damage a unit by 4. Bloodthirst 2: Damage by 6 instead.", clauses.clause(CardMoment.DEPLOY));
    }

    @Test
    void aScenariosDeployIsItsPrologue() {
        var clauses = AbilityClauses.of("Doomed.\nScenario: Progress whenever you play a Pirate.\n"
                + "Prologue: Spawn Bjorn's Drakkar on this row.\nChapter 1: Whenever your opponent plays a unit, Infuse it.");
        assertEquals("Prologue: Spawn Bjorn's Drakkar on this row.", clauses.clause(CardMoment.DEPLOY));
    }

    @Test
    void aTurnsEndOrATimerIsATick() {
        assertEquals(Optional.of(CardMoment.TICK), AbilityClauses.marker("Bloodthirst 1: At the end of your turn, boost self by 1."));
        assertEquals(Optional.of(CardMoment.TICK), AbilityClauses.marker("Timer 3: Summon Old Speartip."));
        assertEquals(Optional.of(CardMoment.DEATHWISH), AbilityClauses.marker("Deathwish: Repeat the Deploy ability."),
                "a Deathwish that names a Deploy is a Deathwish");
        assertEquals(Optional.empty(), AbilityClauses.marker("Zeal."));
    }
}
