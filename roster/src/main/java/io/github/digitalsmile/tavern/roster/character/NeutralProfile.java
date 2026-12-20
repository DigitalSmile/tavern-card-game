package io.github.digitalsmile.tavern.roster.character;

import io.github.digitalsmile.tavern.ai.belief.Belief;
import io.github.digitalsmile.tavern.ai.belief.Source;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.ai.character.Persona;
import io.github.digitalsmile.tavern.ai.character.Values;
import io.github.digitalsmile.tavern.ai.eval.RoundPlan;
import io.github.digitalsmile.tavern.ai.tree.Budget;
import io.github.digitalsmile.tavern.ai.tree.Conduct;
import io.github.digitalsmile.tavern.roster.card.CardClassifier;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.Plan;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/// The neutral Profile of game-flow 2.5's deck round-robin (ADR 0107): neutral Values, no Signature rules or
/// Flaws, the deck's Habits and Plan, the archetype belief with card counting, and a given Budget. It is
/// nobody's Profile, so what it measures is the deck, not a Character's taste for it: the calibration's deck
/// round-robin and probes play it, and so does the Deck builder's stand-in for the player (ADR 0187).
public final class NeutralProfile {

    /// The deck round-robin's Budget: the plain search, two turns deep.
    public static final Budget BUDGET = new Budget(800, 0, 0.5).withDepth(2);

    private final Belief belief;
    private final CardClasses classes;

    /// A neutral Profile believing what the standard decks of `catalog` tell.
    public NeutralProfile(CardCatalog catalog) {
        this.belief = new Belief(Source.ARCHETYPE, DeckPool.standard().knowledge(catalog), Optional.empty(), true,
                Set.of());
        this.classes = CardClassifier.standard();
    }

    /// The Profile on `deck` thinking with `budget`: the deck's Habits, and its Plan's round plan (an even
    /// one when it has no Plan).
    public Persona persona(PredefinedDeck deck, Budget budget) {
        return new Persona(Values.NEUTRAL, Set.of(), List.of(), deck.prior(), budget, belief, classes,
                deck.plan().map(Plan::roundPlan).orElse(RoundPlan.EVEN), Conduct.PLAIN);
    }
}
