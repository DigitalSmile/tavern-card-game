package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// The row effect Blood Moon and the reaction `EXCESS_DAMAGE` (ADR 0111). Ids: player 0's cards in the
/// order added, then player 1's.
class BloodMoonAndExcessDamageTest {

    /// "Deploy: Damage the unit opposite by 4."
    private static final CardDef HAMMER = unit(951, 1);
    /// "Whenever excess damage is dealt (in hand), increase the counter by the excess."
    private static final CardDef TALLY = unit(952, 1);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            HAMMER.id(), CardScript.builder().deploy(ctx -> ctx.oppositeRow().forEach(id -> ctx.damage(id, 4))).build(),
            TALLY.id(), CardScript.builder().wheneverIn(Zone.HAND, Reaction.EXCESS_DAMAGE,
                    (ctx, side, _, amount) -> ctx.addCounter(ctx.self(), side == ctx.enemy() ? amount : 100)).build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(HAMMER, TALLY)));

    @Test
    void bloodMoonMakesAUnitBleedThenDamagesItWhileItBleeds() {
        // p0: 0 (5) melee, 1, 2 | p1: 3, 4
        var state = Given.state().melee(0, unit(0, 5)).hand(0, unit(1, 1), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).turnOf(1).build();
        state.setRowEffect(0, Row.MELEE, Optional.of(RowEffect.BLOOD_MOON), 3);
        engine.apply(state, new PlayCard(3, Row.MELEE, 0));
        InvariantChecker.requireValid(state);
        assertEquals(-2, state.vitality(0), "Bleeding (2) at the start of the owner's turn");
        assertEquals(5, state.power(0));
        engine.apply(state, new PlayCard(1, Row.RANGED, 0));
        engine.apply(state, new PlayCard(4, Row.MELEE, 0));
        // turn end bled 1, then the Moon found it bleeding: 2 damage
        assertEquals(2, state.power(0));
        assertEquals(1, state.rowEffectTurns(0, Row.MELEE));
        assertEquals(4, RowEffect.BLOOD_MOON.expectedDamage(3, 2));
    }

    @Test
    void excessDamageIsReactedToWithTheExcess() {
        // p0: 0 hammer, 1 tally, 2 | p1: 3 (1) melee, 4
        var state = Given.state().hand(0, HAMMER, TALLY, unit(2, 1)).melee(1, unit(3, 1)).hand(1, unit(4, 1)).build();
        engine.apply(state, new PlayCard(0, Row.MELEE, 0));
        InvariantChecker.requireValid(state);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(3, state.counter(1), "4 damage on 1 power");
        engine.apply(state, new Pass());
        assertEquals(3, state.counter(1));
    }
}
