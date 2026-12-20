package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.Objects;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "Locks the first engine the player plays each Round" (Mererid, ADR 0105): while no enemy unit is
/// Locked and an enemy engine stands, she plays a lock card if she can, on that engine.
///
/// @param classes what the cards do; with none it lets everything through
public record LockFirstEngine(CardClasses classes) implements SignatureRule {

    /// The dump's keyword of a card that locks.
    static final String LOCK = "lock";

    public LockFirstEngine {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        int opp = opponent(me);
        var engines = Plays.units(state, opp, id -> classes.is(state.def(id), CardClass.ENGINE)
                && !state.hasStatus(id, Status.LOCK));
        if (state.pendingChoice().isPresent()) {
            return Plays.targets(state, me, legal, id -> state.def(id).keywords().contains(LOCK), engines::contains);
        }
        if (engines.isEmpty() || !Plays.units(state, opp, id -> state.hasStatus(id, Status.LOCK)).isEmpty()
                || !Plays.plays(legal, id -> state.def(id).keywords().contains(LOCK))) {
            return legal;
        }
        return Plays.onlyCards(legal, id -> state.def(id).keywords().contains(LOCK));
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new LockFirstEngine(value);
    }
}
