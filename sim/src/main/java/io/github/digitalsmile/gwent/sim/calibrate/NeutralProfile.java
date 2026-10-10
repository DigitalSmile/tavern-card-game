package io.github.digitalsmile.gwent.sim.calibrate;

import io.github.digitalsmile.gwent.ai.belief.Belief;
import io.github.digitalsmile.gwent.ai.belief.Source;
import io.github.digitalsmile.gwent.ai.card.CardClasses;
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
import io.github.digitalsmile.gwent.sim.calibrate.schedule.GameCost;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/// The neutral Profile of game-flow 2.5's deck round-robin (ADR 0107): neutral Values, no Signature
/// rules or Flaws, the deck's Habits and Plan, the archetype belief with card counting, and a given
/// Budget. The deck round-robin and the [Probe] play it.
public final class NeutralProfile {

    /// The deck round-robin's Budget: the plain search, two turns deep.
    public static final Budget BUDGET = new Budget(800, 0, 0.5).withDepth(2);

    private final CardCatalog catalog;
    private final Belief belief;
    private final CardClasses classes;

    /// A neutral Profile believing what the standard decks of `catalog` tell.
    public NeutralProfile(CardCatalog catalog) {
        this.catalog = catalog;
        this.belief = new Belief(Source.ARCHETYPE, DeckPool.standard().knowledge(catalog), Optional.empty(), true,
                Set.of());
        this.classes = CardClassifier.standard();
    }

    /// The Profile on `deck` thinking with `budget`, entered as `id`.
    public Contestant on(PredefinedDeck deck, Budget budget, String id) {
        var persona = new Persona(Values.NEUTRAL, Set.of(), List.of(), deck.prior(), Optional.of(budget), belief, classes,
                deck.plan().map(Plan::roundPlan).orElse(RoundPlan.EVEN), Conduct.PLAIN);
        return new Contestant(id, deck.id(), deck.deck(catalog), persona::agent, GameCost.of(budget));
    }
}
