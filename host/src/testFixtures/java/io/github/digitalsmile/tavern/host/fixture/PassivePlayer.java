package io.github.digitalsmile.tavern.host.fixture;

import io.github.digitalsmile.tavern.host.seat.PlayerOccupant;
import io.github.digitalsmile.tavern.host.seat.Prompt;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;

import java.util.Optional;

/// Keeps its hand and passes every round: none of its cards ever becomes public.
public final class PassivePlayer implements PlayerOccupant {

    @Override
    public void see(View view) {
    }

    @Override
    public Optional<Action> act(Prompt prompt) {
        var legal = prompt.legalActions();
        return legal.stream().filter(action -> action instanceof EndMulligan || action instanceof Pass
                || action instanceof EndTurn).findFirst().or(() -> Optional.of(legal.getFirst()));
    }
}
