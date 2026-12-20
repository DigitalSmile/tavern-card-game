package io.github.digitalsmile.tavern.host.fixture;

import io.github.digitalsmile.tavern.host.seat.PlayerOccupant;
import io.github.digitalsmile.tavern.host.seat.Prompt;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.rules.action.Action;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/// A player who answers later, as clicks do: it keeps its Views and prompts, and a test answers for it,
/// on the host or with a client.
public final class WaitingPlayer implements PlayerOccupant {

    public final List<View> views = new CopyOnWriteArrayList<>();
    /// Every prompt it was given, in order.
    public final List<Prompt> prompts = new CopyOnWriteArrayList<>();
    /// The prompts [#nextPrompt] has not taken yet.
    private final BlockingQueue<Prompt> waiting = new LinkedBlockingQueue<>();

    @Override
    public void see(View view) {
        views.add(view);
    }

    @Override
    public Optional<Action> act(Prompt prompt) {
        prompts.add(prompt);
        waiting.add(prompt);
        return Optional.empty();
    }

    /// The next prompt not taken yet, waiting for it up to [Eventually#LIMIT].
    public Prompt nextPrompt() throws InterruptedException {
        var prompt = waiting.poll(Eventually.LIMIT.toSeconds(), TimeUnit.SECONDS);
        if (prompt == null) {
            throw new AssertionError("no prompt came");
        }
        return prompt;
    }
}
