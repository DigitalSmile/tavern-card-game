package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;

import java.util.List;
import java.util.Objects;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// "Frost goes on the player's fullest row" (Wham-a-Wham), "Rain goes on the row the player played to
/// last" (Uve Jabberjaw), ADR 0116: at a row question of the Character's own card or leader ability, an
/// enemy row picked is the row `aim` names. Rows of its own side stay open (a boon is not aimed), and so
/// does every enemy row when the aim names none or both.
///
/// @param aim which enemy row
public record RowEffectOn(Aim aim) implements SignatureRule {

    /// Which enemy row a row effect goes on.
    public enum Aim {
        /// The row with the most units.
        FULLEST,
        /// The row of the unit that entered the board last ([GameState#enteredTurn]).
        LATEST
    }

    public RowEffectOn {
        Objects.requireNonNull(aim, "aim");
    }

    @Override
    public List<Action> allow(GameState state, int me, List<Action> legal) {
        var choice = state.pendingChoice();
        if (choice.isEmpty() || choice.get().player() != me || choice.get().kind() != ChoiceKind.ROW
                || choice.get().step() == PendingChoice.PLACE_ROW || choice.get().source() < 0) {
            return legal;
        }
        int enemy = opponent(me);
        var wanted = wanted(state, enemy);
        if (wanted == null) {
            return legal;
        }
        var kept = legal.stream().filter(action -> !(action instanceof Choose(var picks)) || picks.stream()
                .allMatch(code -> code < 0 || RowRef.of(code).side() != enemy || RowRef.of(code).row() == wanted))
                .toList();
        return kept.stream().anyMatch(action -> action instanceof Choose) ? kept : legal;
    }

    /// The enemy row aimed at; `null` when no row stands out.
    private Row wanted(GameState state, int enemy) {
        int melee = score(state, enemy, Row.MELEE);
        int ranged = score(state, enemy, Row.RANGED);
        return melee == ranged ? null : melee > ranged ? Row.MELEE : Row.RANGED;
    }

    private int score(GameState state, int enemy, Row row) {
        var units = state.cards(enemy, row.zone());
        return switch (aim) {
            case FULLEST -> units.length;
            case LATEST -> {
                int latest = 0;
                for (int id : units) {
                    latest = Math.max(latest, state.enteredTurn(id));
                }
                yield latest;
            }
        };
    }
}
