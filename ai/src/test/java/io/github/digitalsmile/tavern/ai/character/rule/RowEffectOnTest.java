package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.character.rule.RowEffectOn.Aim;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestScripts;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Wham-a-Wham's and Uve Jabberjaw's row effects (ADR 0116), at the row question of a card of player 0's.
class RowEffectOnTest {

    private static final Action ENEMY_MELEE = new Choose(List.of(new RowRef(1, Row.MELEE).code()));
    private static final Action ENEMY_RANGED = new Choose(List.of(new RowRef(1, Row.RANGED).code()));
    private static final Action OWN_MELEE = new Choose(List.of(new RowRef(0, Row.MELEE).code()));

    private final Engine engine = TestScripts.engine();

    /// Player 0 plays the special `card`; the enemy holds two units on melee (entered on turn 1) and one
    /// on ranged (entered on turn 3).
    private GameState asking(CardDef card) {
        var state = Given.state().hand(0, card, unit(9, 1)).melee(1, unit(10, 2), unit(11, 2))
                .ranged(1, unit(12, 2)).hand(1, unit(13, 1)).build();
        for (int id : state.cards(1, Zone.MELEE)) {
            state.setEnteredTurn(id, 1);
        }
        state.setEnteredTurn(state.cards(1, Zone.RANGED)[0], 3);
        engine.apply(state, new PlaySpecial(state.cards(0, Zone.HAND)[0]));
        return state;
    }

    @Test
    void frostGoesOnTheFullestRow() {
        var state = asking(TestScripts.FROSTER);
        var legal = engine.legalActions(state);
        assertEquals(List.of(ENEMY_MELEE, ENEMY_RANGED), legal);
        assertEquals(List.of(ENEMY_MELEE), new RowEffectOn(Aim.FULLEST).allow(state, 0, legal));
    }

    @Test
    void rainGoesOnTheRowPlayedToLast() {
        var state = asking(TestScripts.FROSTER);
        assertEquals(List.of(ENEMY_RANGED), new RowEffectOn(Aim.LATEST).allow(state, 0, engine.legalActions(state)));
    }

    @Test
    void ownRowsStayOpen() {
        var state = asking(TestScripts.SQUALL);
        var legal = engine.legalActions(state);
        var kept = new RowEffectOn(Aim.FULLEST).allow(state, 0, legal);
        assertEquals(legal.size() - 1, kept.size(), "the enemy's ranged row is out");
        assertTrue(kept.contains(OWN_MELEE));
        assertFalse(kept.contains(ENEMY_RANGED));
    }

    @Test
    void noRowStandsOutAndOutsideARowQuestionNothingChanges() {
        var state = Given.state().hand(0, TestScripts.FROSTER).melee(1, unit(10, 2)).ranged(1, unit(12, 2))
                .hand(1, unit(13, 1)).build();
        var legal = engine.legalActions(state);
        assertEquals(legal, new RowEffectOn(Aim.FULLEST).allow(state, 0, legal), "no question");
        engine.apply(state, new PlaySpecial(state.cards(0, Zone.HAND)[0]));
        legal = engine.legalActions(state);
        assertEquals(legal, new RowEffectOn(Aim.FULLEST).allow(state, 0, legal), "one unit a row");
    }
}
