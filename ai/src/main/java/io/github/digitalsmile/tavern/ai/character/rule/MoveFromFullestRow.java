package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;

import java.util.List;
import java.util.Objects;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "Moves a unit out of the player's fullest row whenever he can" (Patrick Hazelnutt, ADR 0116): while
/// one of the opponent's rows holds more units than the other and he can play a card that moves units,
/// his card is one; when his moving card or Order asks for a target, an enemy unit on that row is
/// picked if one is offered, and when it asks for a row, that row.
///
/// @param classes what the cards do; with none it lets everything through
public record MoveFromFullestRow(CardClasses classes) implements SignatureRule {

    public MoveFromFullestRow {
        Objects.requireNonNull(classes, "classes");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        int enemy = opponent(me);
        var fullest = ScoiataelPlays.fullest(state, enemy);
        if (fullest.isEmpty()) {
            return legal;
        }
        Row row = fullest.get();
        var choice = state.pendingChoice();
        if (choice.isEmpty()) {
            return Plays.plays(legal, id -> moves(state, id)) ? Plays.onlyCards(legal, id -> moves(state, id)) : legal;
        }
        if (choice.get().kind() == ChoiceKind.TARGET) {
            return Plays.targets(state, me, legal, id -> moves(state, id),
                    id -> state.sideOf(id) == enemy && state.zoneOf(id) == row.zone());
        }
        int source = choice.get().source();
        if (choice.get().player() != me || choice.get().kind() != ChoiceKind.ROW || choice.get().placement()
                || source < 0 || !moves(state, source)) {
            return legal;
        }
        int wanted = new RowRef(enemy, row).code();
        var kept = legal.stream().filter(action -> !(action instanceof Choose(var picks))
                || picks.stream().allMatch(code -> code == wanted)).toList();
        return kept.stream().anyMatch(action -> action instanceof Choose) ? kept : legal;
    }

    @Override
    public SignatureRule knowing(CardClasses value) {
        return new MoveFromFullestRow(value);
    }

    private boolean moves(GameState state, int id) {
        return classes.is(state.def(id), CardClass.MOVE);
    }
}
