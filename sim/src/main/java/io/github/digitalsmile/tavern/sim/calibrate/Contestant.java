package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.ai.agent.AgentFactory;
import io.github.digitalsmile.tavern.ai.tree.Budget;
import io.github.digitalsmile.tavern.roster.character.NeutralProfile;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.sim.calibrate.schedule.GameCost;

import java.util.Objects;

/// One entrant of a round-robin: a Character on its deck, or a neutral Profile on a Predefined deck.
///
/// @param id     the Character's or the deck's id
/// @param deckId the Predefined deck it plays
/// @param deck   that deck's cards
/// @param agents its agent for each match
/// @param cost   what its games cost, roughly ([GameCost]): the round-robin plays the dearest first
public record Contestant(String id, String deckId, Deck deck, AgentFactory agents, double cost) {

    public Contestant {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(deckId, "deckId");
        Objects.requireNonNull(deck, "deck");
        Objects.requireNonNull(agents, "agents");
        if (!(cost > 0)) {
            throw new IllegalArgumentException("a cost must be positive: " + cost);
        }
    }

    /// An entrant whose cost is unknown ([GameCost#UNKNOWN]).
    public Contestant(String id, String deckId, Deck deck, AgentFactory agents) {
        this(id, deckId, deck, agents, GameCost.UNKNOWN);
    }

    /// `profile` on `deck` (its cards from `catalog`) thinking with `budget`, entered as `id`.
    public static Contestant neutral(NeutralProfile profile, CardCatalog catalog, PredefinedDeck deck, Budget budget,
                                     String id) {
        var persona = profile.persona(deck, budget);
        return new Contestant(id, deck.id(), deck.deck(catalog), persona::agent, GameCost.of(budget));
    }
}
