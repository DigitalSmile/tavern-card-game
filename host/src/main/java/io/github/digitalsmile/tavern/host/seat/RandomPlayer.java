package io.github.digitalsmile.tavern.host.seat;

import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.rules.action.Action;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// Tier 0 played from Views: a random legal action of the prompt, as [RandomAgent] picks it. The
/// sim fuzzes the Intent path with it, since its actions only ever name aliases (ADR 0093).
public final class RandomPlayer implements PlayerOccupant {

    private final RandomAgent random;
    private final List<View> views = new ArrayList<>();

    /// @param seed seed of the player's own generator
    public RandomPlayer(long seed) {
        random = new RandomAgent(seed);
    }

    @Override
    public void see(View view) {
        views.add(view);
    }

    @Override
    public Optional<Action> act(Prompt prompt) {
        return Optional.of(random.pick(prompt.legalActions()));
    }

    /// Every View seen so far, in order.
    public List<View> views() {
        return List.copyOf(views);
    }
}
