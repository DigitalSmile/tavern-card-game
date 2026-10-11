package io.github.digitalsmile.gwent.net.fixture;

import io.github.digitalsmile.gwent.host.seat.PlayerOccupant;
import io.github.digitalsmile.gwent.host.seat.Prompt;
import io.github.digitalsmile.gwent.host.view.View;
import io.github.digitalsmile.gwent.rules.action.Action;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/// A player who answers later, as clicks do: a test takes its prompts and answers with the client.
public final class WaitingPlayer implements PlayerOccupant {

    public final List<View> views = new CopyOnWriteArrayList<>();
    private final BlockingQueue<Prompt> prompts = new LinkedBlockingQueue<>();

    @Override
    public void see(View view) {
        views.add(view);
    }

    @Override
    public Optional<Action> act(Prompt prompt) {
        prompts.add(prompt);
        return Optional.empty();
    }

    /// The next prompt, waiting for it.
    public Prompt nextPrompt() throws InterruptedException {
        var prompt = prompts.poll(Tables.SECONDS, TimeUnit.SECONDS);
        if (prompt == null) {
            throw new AssertionError("no prompt came");
        }
        return prompt;
    }
}
