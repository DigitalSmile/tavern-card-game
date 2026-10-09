package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect.Damage;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// `Reaction.DAMAGED_BY_CARD` (slice 3e): damage from a card's ability that takes armor or power is reported with
/// the damaging instance and the damage dealt; a Shield's block and damage from nobody (a row effect) are not.
/// Ids: player 0's cards in the order added, then player 1's.
class DamagedByCardTest {

    /// "Deploy: Damage every enemy unit by 3."
    private static final CardDef STRIKER = unit(991, 1);
    /// "Whenever a card damages a unit, boost self by 100 times the source's id plus the damage dealt."
    private static final CardDef WATCHER = unit(992, 1);

    private static final int SOURCE_WEIGHT = 100;

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            STRIKER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.enemyUnits().forEach(id -> ctx.damage(id, 3)))
                    .build(),
            WATCHER.id(), CardScript.builder()
                    .whenever(Reaction.DAMAGED_BY_CARD, (ctx, _, _, packed) -> ctx.boost(ctx.self(),
                            SOURCE_WEIGHT * Damage.sourceOf(packed) + Damage.dealtOf(packed)))
                    .build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(STRIKER, WATCHER)));

    @Test
    void armorAndPowerCountAKillTooAShieldNot() {
        // p0: 0 watcher ranged, 1 striker, 2 | p1: 3 (5) melee, 4 (5) melee armor 2, 5 (2) melee, 6 (5) shield, 7
        var state = Given.state().ranged(0, WATCHER).hand(0, STRIKER, unit(2, 1))
                .melee(1, unit(3, 5), unit(4, 5), unit(5, 2), unit(6, 5)).hand(1, unit(7, 1)).build();
        state.setArmor(4, 2);
        state.addStatus(6, Status.SHIELD);
        play(state, 1);
        assertEquals(List.of(2, 4, 5), List.of(state.power(3), state.power(4), state.power(6)));
        int fromStriker = SOURCE_WEIGHT; // the striker is instance 1
        assertEquals(1 + (fromStriker + 3) + (fromStriker + 3) + (fromStriker + 2), state.power(0),
                "3 power, 2 armor and 1 power, 2 power for the kill; the Shield's block none");
    }

    @Test
    void damageFromNobodyIsNotReported() {
        // p0: 0 watcher ranged, 1 | p1: 2 (5) melee, 3
        var state = Given.state().ranged(0, WATCHER).hand(0, unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 1);
        play(state, 1);
        assertEquals(3, state.power(2), "Frost hit at the start of player 1's turn");
        assertEquals(1, state.power(0));
    }

    @Test
    void thePackedAmountKeepsTheSourceAndTheDamage() {
        int packed = Damage.packed(4321, 17);
        assertEquals(4321, Damage.sourceOf(packed));
        assertEquals(17, Damage.dealtOf(packed));
    }

    private void play(GameState state, int id) {
        engine.apply(state, new PlayCard(id, Row.MELEE, state.zoneSize(state.activePlayer(), Row.MELEE.zone())));
        InvariantChecker.requireValid(state);
    }
}
