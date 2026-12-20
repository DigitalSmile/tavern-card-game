package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.ai.agent.AgentFactory;
import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.Objects;

/// One player a deck is tested against (ADR 0187): a Character of the gauntlet on its Predefined deck, or a
/// stand-in on the player's known deck.
///
/// @param id     who it is, for messages
/// @param deck   the deck it plays
/// @param agents its agent in each Match
public record Opponent(String id, Deck deck, AgentFactory agents) {

    public Opponent {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(deck, "deck");
        Objects.requireNonNull(agents, "agents");
    }
}
