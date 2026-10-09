package io.github.digitalsmile.gwent.sim.calibrate;

import io.github.digitalsmile.gwent.ai.agent.AgentFactory;
import io.github.digitalsmile.gwent.rules.deck.Deck;

import java.util.Objects;

/// One entrant of a round-robin: a Character on its deck, or a neutral Profile on a Predefined deck.
///
/// @param id     the Character's or the deck's id
/// @param deckId the Predefined deck it plays
/// @param deck   that deck's cards
/// @param agents its agent for each match
public record Contestant(String id, String deckId, Deck deck, AgentFactory agents) {

    public Contestant {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(deckId, "deckId");
        Objects.requireNonNull(deck, "deck");
        Objects.requireNonNull(agents, "agents");
    }
}
