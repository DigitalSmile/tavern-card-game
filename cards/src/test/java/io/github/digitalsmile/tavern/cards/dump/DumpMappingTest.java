package io.github.digitalsmile.tavern.cards.dump;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DumpMappingTest {

    @Test
    void mapsEveryDumpSpelling() {
        assertEquals(Optional.of(Faction.NORTHERN_REALMS), DumpMapping.faction("Northern Realms"));
        assertEquals(Optional.of(Faction.MONSTERS), DumpMapping.faction("Monster"));
        assertEquals(Optional.of(Faction.SCOIATAEL), DumpMapping.faction("Scoiatael"));
        assertEquals(Optional.empty(), DumpMapping.faction("Syndicate"));
        assertEquals(CardType.LEADER_ABILITY, DumpMapping.type("Ability"));
        assertEquals(CardType.STRATAGEM, DumpMapping.type("Stratagem"));
        assertEquals(CardColor.LEADER, DumpMapping.color("Leader"));
        assertEquals(Rarity.EPIC, DumpMapping.rarity("Epic"));
    }

    @Test
    void unknownValuesFailLoudly() {
        assertThrows(IllegalArgumentException.class, () -> DumpMapping.faction("Ofir"));
        assertThrows(IllegalArgumentException.class, () -> DumpMapping.type("Hero"));
    }

    @Test
    void categoriesAndKeywords() {
        assertEquals(List.of("Soldier", "Cintra"), DumpMapping.categories("Soldier, Cintra"));
        assertEquals(List.of(), DumpMapping.categories(""));
        assertEquals(List.of("deploy", "blood_moon", "spring"), List.copyOf(DumpMapping.keywords(
                "<span class=\"keyword Deploy\">Deploy</span> <span class=\"keyword blood_moon\">x</span>"
                        + " <span class=\"keyword deploy\">y</span> <span class=\"keyword Spring\">z</span>")));
    }
}
