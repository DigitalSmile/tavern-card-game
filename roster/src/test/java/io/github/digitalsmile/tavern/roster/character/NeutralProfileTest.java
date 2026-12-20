package io.github.digitalsmile.tavern.roster.character;

import io.github.digitalsmile.tavern.ai.belief.Source;
import io.github.digitalsmile.tavern.ai.character.Values;
import io.github.digitalsmile.tavern.ai.eval.RoundPlan;
import io.github.digitalsmile.tavern.ai.tree.Budget;
import io.github.digitalsmile.tavern.ai.tree.Conduct;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.roster.card.CardClassifier;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.Plan;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class NeutralProfileTest {

    @Test
    void itIsNobodysProfileOnTheDecksHabitsAndPlan() {
        var profile = new NeutralProfile(CardData.standard().pool());
        for (var deck : DeckPool.standard().all()) {
            var budget = new Budget(120, 0, 0.5);
            var persona = profile.persona(deck, budget);
            assertEquals(Values.NEUTRAL, persona.values());
            assertTrue(persona.masked().isEmpty(), "no Flaws");
            assertTrue(persona.filters().isEmpty(), "no Signature rules");
            assertEquals(deck.prior(), persona.prior());
            assertEquals(budget, persona.budget());
            assertEquals(deck.plan().map(Plan::roundPlan).orElse(RoundPlan.EVEN), persona.plan(), deck.id());
            assertEquals(Conduct.PLAIN, persona.conduct());
            assertSame(CardClassifier.standard(), persona.classes());
        }
    }

    @Test
    void itBelievesTheArchetypeAndCountsTheCards() {
        var belief = new NeutralProfile(CardData.standard().pool())
                .persona(DeckPool.standard().all().getFirst(), NeutralProfile.BUDGET).belief();
        assertEquals(Source.ARCHETYPE, belief.source());
        assertTrue(belief.counting());
        assertTrue(belief.remembered().isEmpty());
    }

    @Test
    void theDeckRoundRobinThinksTwoTurnsDeep() {
        assertEquals(new Budget(800, 0, 0.5).withDepth(2), NeutralProfile.BUDGET);
    }
}
