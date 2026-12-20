package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.ai.agent.AgentFactory;
import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;
import java.util.function.Function;

/// Tells decks apart by win rate (ADR 0187): [Trials] in the game.
@FunctionalInterface
public interface Scorer {

    /// The win rate of each of `decks`, each played by the agents `player` makes for it, over `matches` Matches
    /// against `gauntlet` seeded from `seed`.
    List<Double> scores(List<Deck> decks, Function<Deck, AgentFactory> player, List<Opponent> gauntlet, int matches,
                        long seed);
}
