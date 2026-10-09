package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect.RowEffectHit;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// `Reaction.ROW_EFFECT_DAMAGED` and `EffectContext.triggerRowEffect` (slice 3d): a row effect's damage is
/// reported per unit with the effect and the armor and power it took (a Shield's block is none), whether the
/// effect acts at its row owner's turn start or a card triggers it; a trigger costs the effect a turn. Ids:
/// player 0's cards in the order added, then player 1's.
class RowEffectDamagedTest {

    /// "Deploy: Trigger the row effect on the opposite row."
    private static final CardDef CALLER = unit(991, 1);
    /// "Whenever a Storm damages a unit, boost self by 10 times the damage dealt; by 1 for another effect."
    private static final CardDef SAILOR = unit(992, 1);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            CALLER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.triggerRowEffect(new RowRef(ctx.enemy(), ctx.row().orElseThrow()).code()))
                    .build(),
            SAILOR.id(), CardScript.builder()
                    .whenever(Reaction.ROW_EFFECT_DAMAGED, (ctx, _, _, packed) -> ctx.boost(ctx.self(),
                            RowEffectHit.effect(packed) == RowEffect.STORM ? 10 * RowEffectHit.dealt(packed) : 1))
                    .build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(CALLER, SAILOR)));

    @Test
    void aTriggeredStormReportsEachUnitItDamagedAndLosesATurn() {
        // p0: 0 sailor ranged, 1 caller, 2 | p1 passed: 3 (5) melee, 4 (5) melee, 5 (5) melee, 6
        var state = Given.state().ranged(0, SAILOR).hand(0, CALLER, unit(2, 1))
                .melee(1, unit(3, 5), unit(4, 5), unit(5, 5)).hand(1, unit(6, 1)).passed(1).build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.STORM), 3);
        state.setArmor(4, 2);
        state.addStatus(5, Status.SHIELD);
        play(state, 1);
        assertEquals(List.of(4, 1, 5), List.of(state.power(3), state.armor(4), state.power(5)));
        assertEquals(1 + 10 + 10, state.power(0), "the power and the armor hit count, the Shield's block not");
        assertEquals(2, state.rowEffectTurns(1, Row.MELEE));
    }

    @Test
    void theTurnStartTickReportsTooAndOtherEffectsAreNamed() {
        // p0: 0 sailor ranged, 1 | p1: 2 (5) melee, 3
        var state = Given.state().ranged(0, SAILOR).hand(0, unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 1);
        play(state, 1);
        assertEquals(3, state.power(2), "Frost at the start of player 1's turn");
        assertEquals(1 + 1, state.power(0));
        assertEquals(Optional.empty(), state.rowEffect(1, Row.MELEE));
    }

    @Test
    void aTriggerWithoutARowEffectDoesNothing() {
        // p0: 0 sailor ranged, 1 caller, 2 | p1 passed: 3 (5) melee, 4
        var state = Given.state().ranged(0, SAILOR).hand(0, CALLER, unit(2, 1)).melee(1, unit(3, 5))
                .hand(1, unit(4, 1)).passed(1).build();
        play(state, 1);
        assertEquals(List.of(5, 1), List.of(state.power(3), state.power(0)));
    }

    @Test
    void thePackedAmountKeepsTheEffectAndTheDamage() {
        int packed = RowEffectHit.packed(RowEffect.BLOOD_MOON, 3);
        assertEquals(RowEffect.BLOOD_MOON, RowEffectHit.effect(packed));
        assertEquals(3, RowEffectHit.dealt(packed));
    }

    private void play(GameState state, int id) {
        engine.apply(state, new PlayCard(id, Row.MELEE, state.zoneSize(state.activePlayer(), Row.MELEE.zone())));
        InvariantChecker.requireValid(state);
    }
}
