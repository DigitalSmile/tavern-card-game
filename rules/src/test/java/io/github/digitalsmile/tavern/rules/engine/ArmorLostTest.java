package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.fixture.EngineHarness;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// `Reaction.ARMOR_LOST`: "whenever this unit loses Armor" sees armor that damage took and armor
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

    private final EngineHarness harness = new EngineHarness(SCRIPTS,
            CardCatalog.of(List.of(HAMMER, STRIPPER, SMITH, TURTLE)));

    @Test
    void damageAbsorbedByArmorCountsTheArmorLost() {
        // p0: 0 hammer, 1 | p1: 2 turtle melee, 3
        var state = Given.state().hand(0, HAMMER, unit(1, 1)).melee(1, TURTLE).hand(1, unit(3, 1)).build();
        state.setArmor(2, 2);
        harness.play(state, 0, Row.MELEE);
        assertEquals(0, state.armor(2));
        assertEquals(6, state.power(2), "1 past the armor, then +2 for the armor lost");
    }

    @Test
    void anEffectThatRemovesArmorCountsButGainingDoesNot() {
        // p0: 0 smith, 1 stripper, 2 | p1: 3 turtle melee, 4, 5
        var state = Given.state().hand(0, SMITH, STRIPPER, unit(2, 1)).melee(1, TURTLE).hand(1, unit(4, 1), unit(5, 1))
                .build();
        state.setArmor(3, 1);
        harness.play(state, 0, Row.MELEE);
        assertEquals(3, state.armor(3));
        assertEquals(5, state.power(3), "gaining armor is no loss");
        harness.play(state, 4, Row.MELEE);
        harness.play(state, 1, Row.MELEE);
        assertEquals(1, state.armor(3));
        assertEquals(7, state.power(3));
    }

    @Test
    void aUnitWithoutArmorLosesNone() {
        // p0: 0 hammer, 1 | p1: 2 turtle melee, 3
        var state = Given.state().hand(0, HAMMER, unit(1, 1)).melee(1, TURTLE).hand(1, unit(3, 1)).build();
        harness.play(state, 0, Row.MELEE);
        assertEquals(2, state.power(2));
        assertEquals(Zone.MELEE, state.zoneOf(2));
    }
}
