package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// `Reaction.ARMOR_LOST` (slice 3c): "whenever this unit loses Armor" sees armor that damage took and armor
/// an effect removed, by the amount lost; not armor gained, nor a reset. Ids: player 0's cards in the order
/// added, then player 1's.
class ArmorLostTest {

    /// "Deploy: Damage the units opposite by 3."
    private static final CardDef HAMMER = unit(971, 1);
    /// "Deploy: The units opposite lose 2 Armor."
    private static final CardDef STRIPPER = unit(972, 1);
    /// "Deploy: Give the units opposite 2 Armor."
    private static final CardDef SMITH = unit(973, 1);
    /// "Whenever a unit loses Armor, boost self by the amount lost."
    private static final CardDef TURTLE = unit(974, 5);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            HAMMER.id(), CardScript.builder().deploy(ctx -> ctx.oppositeRow().forEach(id -> ctx.damage(id, 3))).build(),
            STRIPPER.id(), CardScript.builder().deploy(ctx -> ctx.oppositeRow().forEach(id -> ctx.loseArmor(id, 2)))
                    .build(),
            SMITH.id(), CardScript.builder().deploy(ctx -> ctx.oppositeRow().forEach(id -> ctx.gainArmor(id, 2)))
                    .build(),
            TURTLE.id(), CardScript.builder()
                    .whenever(Reaction.ARMOR_LOST, (ctx, _, _, lost) -> ctx.boost(ctx.self(), lost)).build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(HAMMER, STRIPPER, SMITH, TURTLE)));

    @Test
    void damageAbsorbedByArmorCountsTheArmorLost() {
        // p0: 0 hammer, 1 | p1: 2 turtle melee, 3
        var state = Given.state().hand(0, HAMMER, unit(1, 1)).melee(1, TURTLE).hand(1, unit(3, 1)).build();
        state.setArmor(2, 2);
        play(state, 0);
        assertEquals(0, state.armor(2));
        assertEquals(6, state.power(2), "1 past the armor, then +2 for the armor lost");
    }

    @Test
    void anEffectThatRemovesArmorCountsButGainingDoesNot() {
        // p0: 0 smith, 1 stripper, 2 | p1: 3 turtle melee, 4, 5
        var state = Given.state().hand(0, SMITH, STRIPPER, unit(2, 1)).melee(1, TURTLE).hand(1, unit(4, 1), unit(5, 1))
                .build();
        state.setArmor(3, 1);
        play(state, 0);
        assertEquals(3, state.armor(3));
        assertEquals(5, state.power(3), "gaining armor is no loss");
        play(state, 4);
        play(state, 1);
        assertEquals(1, state.armor(3));
        assertEquals(7, state.power(3));
    }

    @Test
    void aUnitWithoutArmorLosesNone() {
        // p0: 0 hammer, 1 | p1: 2 turtle melee, 3
        var state = Given.state().hand(0, HAMMER, unit(1, 1)).melee(1, TURTLE).hand(1, unit(3, 1)).build();
        play(state, 0);
        assertEquals(2, state.power(2));
        assertEquals(Zone.MELEE, state.zoneOf(2));
    }

    private void play(GameState state, int id) {
        engine.apply(state, new PlayCard(id, Row.MELEE, state.zoneSize(state.activePlayer(), Row.MELEE.zone())));
        InvariantChecker.requireValid(state);
    }
}
