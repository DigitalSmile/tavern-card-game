package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.ChangeBasePower;
import io.github.digitalsmile.gwent.rules.effect.Effect.Damage;
import io.github.digitalsmile.gwent.rules.effect.Effect.Heal;
import io.github.digitalsmile.gwent.rules.effect.Effect.Transform;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestScripts;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A unit's base power may change ("increase own base power by 1", the expansion's slice 2):
/// `GameState.basePower` with `Effect.ChangeBasePower`; healing, resets and "damaged" read the
/// instance's base.
class BasePowerTest {

    private static final CardDef GROWER = unit(941, 4);
    private static final CardDef SHRINKER = unit(942, 3);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            GROWER.id(), CardScript.builder().deploy(ctx -> ctx.increaseBasePower(ctx.self(), 2)).build(),
            SHRINKER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.increaseBasePower(ctx.self(), -ctx.oppositeRow().size())).build()));
    private static final CardCatalog CATALOG = CardCatalog.of(List.of(GROWER, SHRINKER));

    private final Engine engine = new Engine(SCRIPTS, CATALOG);
    private final EffectResolver resolver = new EffectResolver(TestScripts.SCRIPTS, TestScripts.CATALOG);
    private final List<Effect> produced = new ArrayList<>();
    private final List<Event> events = new ArrayList<>();

    private void resolve(GameState state, Effect effect) {
        resolver.resolve(state, effect, 0, produced, events);
    }

    private void apply(GameState state, Action action) {
        engine.apply(state, action);
        InvariantChecker.requireValid(state);
    }

    @Test
    void baseAndCurrentPowerMoveTogetherWhereverTheCardIs() {
        // p0: 0 (5) melee, 1 (5) hand, 2 (5) deck, 3 (5) graveyard
        var state = Given.state().melee(0, unit(1, 5)).hand(0, unit(2, 5)).deck(0, unit(3, 5)).graveyard(0, unit(4, 5))
                .build();
        for (int id = 0; id < 4; id++) {
            resolve(state, new ChangeBasePower(9, id, 1));
            assertEquals(List.of(6, 6), List.of(state.basePower(id), state.power(id)), "card " + id);
        }
        state.setPower(0, 4);
        resolve(state, new ChangeBasePower(9, 0, 3));
        assertEquals(List.of(9, 7), List.of(state.basePower(0), state.power(0)), "damage is kept");
    }

    @Test
    void healingAndResettingReadTheInstanceBase() {
        // p0: 0 (5) melee, 1 (5) melee
        var state = Given.state().melee(0, unit(1, 5), unit(2, 5)).build();
        resolve(state, new ChangeBasePower(9, 0, 2));
        resolve(state, new Damage(9, 0, 4, false));
        assertEquals(3, state.power(0));
        assertFalse(Board.isBoosted(state, 0));
        resolve(state, new Heal(9, 0));
        assertEquals(7, state.power(0), "healed to the raised base");
        state.setPower(0, 10);
        assertTrue(Board.isBoosted(state, 0));
        EffectResolver.resetStats(state, 0, events);
        assertEquals(7, state.power(0), "reset to the raised base");
    }

    @Test
    void aDecreaseToZeroDestroysABoardUnitAndABanishedCardIsLeftAlone() {
        // p0: 0 (2) melee, 1 (3) banished
        var state = Given.state().melee(0, unit(1, 2)).graveyard(0, unit(2, 3)).build();
        state.moveCard(1, 0, Zone.BANISHED);
        resolve(state, new ChangeBasePower(9, 1, 1));
        assertEquals(3, state.basePower(1));
        resolve(state, new ChangeBasePower(9, 0, -5));
        assertEquals(0, state.basePower(0), "not below 0");
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
    }

    @Test
    void aTransformTakesTheNewDefinitionsBase() {
        // p0: 0 (5) melee
        var state = Given.state().melee(0, unit(1, 5)).build();
        state.setBasePower(0, 8);
        state.setPower(0, 8);
        resolve(state, new Transform(9, 0, TestScripts.GUARD.id()));
        assertEquals(List.of(TestScripts.GUARD.power(), TestScripts.GUARD.power()),
                List.of(state.basePower(0), state.power(0)));
    }

    @Test
    void scriptsRaiseAndLowerTheirOwnBaseThroughTheEngine() {
        // p0: 0 grower, 1 shrinker, 2 | p1: 3 (1) melee, 4 (1) melee, 5
        var state = Given.state().hand(0, GROWER, SHRINKER, unit(2, 1)).melee(1, unit(3, 1), unit(4, 1))
                .hand(1, unit(5, 1)).build();
        apply(state, new PlayCard(0, Row.RANGED, 0));
        assertEquals(List.of(6, 6), List.of(state.basePower(0), state.power(0)));
        apply(state, new PlayCard(5, Row.RANGED, 0));
        apply(state, new PlayCard(1, Row.MELEE, 0));
        assertEquals(List.of(1, 1), List.of(state.basePower(1), state.power(1)), "3 minus the 2 opposite");
        var copy = state.copy();
        assertEquals(state.hash(), copy.hash());
        copy.setBasePower(1, 2);
        assertTrue(state.hash() != copy.hash(), "the base power is part of the state");
    }
}
