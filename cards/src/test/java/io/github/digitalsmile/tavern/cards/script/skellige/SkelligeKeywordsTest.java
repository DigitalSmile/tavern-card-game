package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.effect.Effect;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Bloodthirst and Berserk as script pieces.
class SkelligeKeywordsTest {

    // p0: 0 (5) melee, 1 | p1: 2 (5), 3 (5) melee, 4
    private static GameState state() {
        return Given.state().melee(0, unit(0, 5)).hand(0, unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
    }

    private static EffectContext context(GameState state, List<Effect> out) {
        return new EffectContext(state, 0, 0, Zone.MELEE, out);
    }

    @Test
    void bloodthirstCountsDamagedEnemyUnits() {
        var state = state();
        state.setPower(0, 1);
        var ctx = context(state, new ArrayList<>());
        assertFalse(SkelligeKeywords.bloodthirst(ctx, 1), "own damage does not count");
        state.setPower(2, 4);
        state.setPower(3, 9);
        assertEquals(List.of(2), SkelligeKeywords.damagedEnemies(ctx), "boosted is not damaged");
        assertTrue(SkelligeKeywords.bloodthirst(ctx, 1));
        assertFalse(SkelligeKeywords.bloodthirst(ctx, 2));
        assertEquals(1, SkelligeKeywords.damage(state, 2));
        assertEquals(0, SkelligeKeywords.damage(state, 3));
        assertTrue(SkelligeKeywords.damaged(state, 2));
    }

    @Test
    void berserkReactsToOwnDamageAtOrBelowTheThreshold() {
        var state = state();
        var out = new ArrayList<Effect>();
        var reaction = SkelligeKeywords.berserk(3, ctx -> ctx.boost(ctx.self(), 1));
        state.setPower(0, 4);
        reaction.react(context(state, out), 0, 0, 1);
        assertEquals(0, out.size(), "4 is above 3");
        state.setPower(0, 3);
        reaction.react(context(state, out), 1, 2, 1);
        assertEquals(0, out.size(), "another unit's damage");
        reaction.react(context(state, out), 0, 0, 1);
        assertEquals(1, out.size(), "own damage at 3");
    }

    @Test
    void aBerserkOrderIsUsableOnlyAtOrBelowTheThreshold() {
        var state = state();
        var available = SkelligeKeywords.berserkOrder(3);
        assertFalse(available.test(state, 0));
        state.setPower(0, 3);
        assertTrue(available.test(state, 0));
        state.setPower(0, 1);
        assertTrue(available.test(state, 0));
    }
}
