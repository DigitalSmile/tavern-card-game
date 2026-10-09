package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// `CardScript.rowEffectBonus` (Eredin Bréacc Glas, slice 3d): while the card is on the board and not Locked,
/// each hit of a row effect's tick deals its bonus more; bonuses add up, other effects are left alone. Ids:
/// player 0's cards in the order added, then player 1's.
class RowEffectBonusTest {

    /// "Increase the damage dealt by Frost by 1."
    private static final CardDef KING = unit(991, 5);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            KING.id(), CardScript.builder().rowEffectBonus((_, _, effect) -> effect == RowEffect.FROST ? 1 : 0)
                    .build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(KING)));

    @Test
    void frostHitsHarderForEachBonusCard() {
        // p0: 0 king melee, 1 king ranged, 2 | p1: 3 (10) melee, 4 (10) ranged, 5
        var state = Given.state().melee(0, KING).ranged(0, KING).hand(0, unit(2, 1))
                .melee(1, unit(3, 10)).ranged(1, unit(4, 10)).hand(1, unit(5, 1)).build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 2);
        state.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FOG), 2);
        play(state, 2, Row.MELEE);
        assertEquals(10 - 2 - 2, state.power(3), "Frost by 2, and 1 per card");
        assertEquals(10 - 2, state.power(4), "Fog is not Frost");
    }

    @Test
    void aLockedCardAddsNothing() {
        // p0: 0 king melee, 1 | p1: 2 (10) melee, 3
        var state = Given.state().melee(0, KING).hand(0, unit(1, 1)).melee(1, unit(2, 10)).hand(1, unit(3, 1)).build();
        state.addStatus(0, Status.LOCK);
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 2);
        play(state, 1, Row.MELEE);
        assertEquals(10 - 2, state.power(2));
    }

    private void play(GameState state, int id, Row row) {
        engine.apply(state, new PlayCard(id, row, state.zoneSize(state.activePlayer(), row.zone())));
        InvariantChecker.requireValid(state);
    }
}
