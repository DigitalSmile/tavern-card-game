package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// "Whenever this unit is damaged by other non-status abilities, gain Bleeding for the same duration
/// instead" (Sigvald, ADR 0112). Ids: player 0's cards in the order added, then player 1's.
class BleedsInsteadTest {

    /// "Deploy: Damage the units opposite by 3."
    private static final CardDef HAMMER = unit(961, 1);
    /// Sigvald's passive; "Deploy: Damage self by 2."
    private static final CardDef BLEEDER = unit(962, 7);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            HAMMER.id(), CardScript.builder().deploy(ctx -> ctx.oppositeRow().forEach(id -> ctx.damage(id, 3))).build(),
            BLEEDER.id(), CardScript.builder().bleedsInstead().deploy(ctx -> ctx.damage(ctx.self(), 2)).build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(HAMMER, BLEEDER)));

    @Test
    void anotherCardsDamageBecomesBleedingWhichThenBleedsAsUsual() {
        // p0: 0 hammer, 1 | p1: 2 bleeder melee, 3
        var state = Given.state().hand(0, HAMMER, unit(1, 1)).melee(1, BLEEDER).hand(1, unit(3, 1)).build();
        play(state, 0);
        assertEquals(7, state.power(2), "no power lost");
        assertEquals(-3, state.vitality(2), "Bleeding (3)");
        play(state, 3);
        assertEquals(6, state.power(2), "the Bleeding itself is damage from nobody");
        assertEquals(-2, state.vitality(2));
    }

    @Test
    void armorStillAbsorbsAndALockedUnitIsDamaged() {
        // p0: 0 hammer, 1 hammer, 2 | p1: 3 bleeder melee, 4 bleeder ranged, 5
        var state = Given.state().hand(0, HAMMER, HAMMER, unit(2, 1)).melee(1, BLEEDER).ranged(1, BLEEDER)
                .hand(1, unit(5, 1)).build();
        state.setArmor(3, 2);
        state.addStatus(4, Status.LOCK);
        play(state, 0);
        assertEquals(0, state.armor(3));
        assertEquals(-1, state.vitality(3), "only what passed the armor");
        engine.apply(state, new PlayCard(5, Row.MELEE, 0));
        engine.apply(state, new PlayCard(1, Row.RANGED, 0));
        InvariantChecker.requireValid(state);
        assertEquals(4, state.power(4), "Locked: damaged");
        assertEquals(0, state.vitality(4));
    }

    @Test
    void itsOwnAbilityDamagesIt() {
        // p0: 0 bleeder, 1 | p1: 2, 3
        var state = Given.state().hand(0, BLEEDER, unit(1, 1)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(state, 0);
        assertEquals(5, state.power(0));
        assertEquals(0, state.vitality(0));
    }

    private void play(GameState state, int id) {
        engine.apply(state, new PlayCard(id, Row.MELEE, state.zoneSize(state.activePlayer(), Row.MELEE.zone())));
        InvariantChecker.requireValid(state);
    }
}
