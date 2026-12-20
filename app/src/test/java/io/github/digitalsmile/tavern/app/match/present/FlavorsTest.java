package io.github.digitalsmile.tavern.app.match.present;

import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.rules.card.Faction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FlavorsTest {

    @Test
    void theFactionDefaultsOfTheDesignSystem() {
        assertEquals(Flavor.PHYSICAL, Flavors.of(Faction.NORTHERN_REALMS));
        assertEquals(Flavor.ARCANE, Flavors.of(Faction.NILFGAARD));
        assertEquals(Flavor.BLOOD, Flavors.of(Faction.MONSTERS));
        assertEquals(Flavor.FROST, Flavors.of(Faction.SKELLIGE));
        assertEquals(Flavor.NATURE, Flavors.of(Faction.SCOIATAEL));
        assertEquals(Flavor.PHYSICAL, Flavors.of(Faction.NEUTRAL));
    }
}
