package io.github.digitalsmile.gwent.roster.build.search;

import io.github.digitalsmile.gwent.ai.belief.Belief;
import io.github.digitalsmile.gwent.ai.belief.Source;
import io.github.digitalsmile.gwent.ai.character.Persona;
import io.github.digitalsmile.gwent.ai.character.Values;
import io.github.digitalsmile.gwent.ai.eval.RoundPlan;
import io.github.digitalsmile.gwent.ai.tree.Budget;
import io.github.digitalsmile.gwent.ai.tree.Conduct;
import io.github.digitalsmile.gwent.roster.card.CardClassifier;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.deck.Plan;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/// Who plays the player's deck when a T4 chooses its tech slots against it (ADR 0187): a neutral Profile, as
/// game-flow 2.5's deck round-robin has it: neutral Values, no Signature rules or Flaws, the archetype's Plan
/// and Habits, the archetype belief with card counting, at the search's reduced Budget. The player is nobody's
/// Profile, so the test is of the deck, not of a Character's taste for it.
public final class StandIn {

    private final CardCatalog catalog;
    private final Belief belief;

    /// A stand-in believing what the standard decks of `catalog` tell.
    public StandIn(CardCatalog catalog) {
        this.catalog = catalog;
        this.belief = new Belief(Source.ARCHETYPE, DeckPool.standard().knowledge(catalog), Optional.empty(), true,
                Set.of());
    }

    /// The stand-in on `deck` (an archetype holding the player's list), thinking with `settings`' iterations.
    public Opponent on(PredefinedDeck deck, SearchSettings settings) {
        var persona = new Persona(Values.NEUTRAL, Set.of(), List.of(), deck.prior(),
                Optional.of(new Budget(settings.iterations(), 0, 0.5)), belief, CardClassifier.standard(),
                deck.plan().map(Plan::roundPlan).orElse(RoundPlan.EVEN), Conduct.PLAIN);
        return new Opponent("player", deck.deck(catalog), persona::agent);
    }
}
