package io.github.digitalsmile.gwent.host.match;

import io.github.digitalsmile.gwent.host.seat.PlayerOccupant;
import io.github.digitalsmile.gwent.host.seat.Prompt;
import io.github.digitalsmile.gwent.host.view.View;
import io.github.digitalsmile.gwent.rules.action.Action;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// A player who answers later, as the local player's clicks do: it keeps its Views and prompts.
final class WaitingPlayer implements PlayerOccupant {

    final List<View> views = new ArrayList<>();
    final List<Prompt> prompts = new ArrayList<>();

    @Override
    public void see(View view) {
        views.add(view);
    }

    @Override
    public Optional<Action> act(Prompt prompt) {
        prompts.add(prompt);
        return Optional.empty();
    }
}
