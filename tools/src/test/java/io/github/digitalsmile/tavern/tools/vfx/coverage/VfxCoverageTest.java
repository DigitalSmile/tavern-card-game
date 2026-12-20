package io.github.digitalsmile.tavern.tools.vfx.coverage;

import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.Layer;
import io.github.digitalsmile.tavern.render.vfx.card.CardEffects;
import io.github.digitalsmile.tavern.render.vfx.card.CardEntry;
import io.github.digitalsmile.tavern.render.vfx.card.CardMoment;
import io.github.digitalsmile.tavern.render.vfx.card.Coverage;
import io.github.digitalsmile.tavern.render.vfx.card.MomentEntry;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VfxCoverageTest {

    @Test
    void everyMomentIsOwnClassOrTodoAndOwnEffectsAreHeldToTheirBudget() {
        var bronze = CardMomentsTest.def(1, CardType.UNIT, CardColor.BRONZE);
        var gold = CardMomentsTest.def(2, CardType.UNIT, CardColor.GOLD);
        var bare = CardMomentsTest.def(3, CardType.SPECIAL, CardColor.BRONZE);
        var orders = CardScript.builder().order(OrderSpec.once(), _ -> {
        }).build();
        var long_ = new MomentEntry(Coverage.OWN, Optional.empty(), Optional.empty(), Set.of(),
                List.of(new Layer.Shake(0.01f, 0, 1.5)), Optional.empty());
        var effects = CardEffects.of(List.of(
                new CardEntry(1, "B", Map.of(CardMoment.DEPLOY, MomentEntry.CLASS, CardMoment.ORDER, long_,
                        CardMoment.DEATHWISH, MomentEntry.CLASS)),
                new CardEntry(2, "G", Map.of(CardMoment.DEPLOY, long_, CardMoment.ORDER, new MomentEntry(Coverage.OWN,
                        Optional.empty(), Optional.empty(), Set.of(), List.of(new Layer.Light(new Vec3(1, 1, 1), 1, 0, 0, 0.3)),
                        Optional.empty())))));
        var coverage = VfxCoverage.of(List.of(bronze, gold, bare), id -> id == 3 ? Optional.empty() : Optional.of(orders),
                id -> "#" + id, effects);
        assertEquals(5, coverage.rows().size(), "two moments each for the units, the special's deploy");
        assertEquals(1, coverage.of(Coverage.TODO).size(), "the special has no entry");
        assertEquals(CardMoment.DEPLOY, coverage.of(Coverage.TODO).getFirst().moment());
        assertEquals(1, coverage.overBudget().size(), "1.5 s is over a bronze card's 1.2 s, not a gold one's 2 s");
        assertEquals(1, coverage.overBudget().getFirst().card());
        assertEquals(List.of("1 #1: deathwish"), coverage.unneeded());
        assertEquals(Map.of(Faction.NORTHERN_REALMS, 3), coverage.count(Coverage.OWN));
        assertTrue(coverage.factions().contains(Faction.NORTHERN_REALMS));
    }
}
