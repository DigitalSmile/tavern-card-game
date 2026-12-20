package io.github.digitalsmile.tavern.app.character;

import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.rules.card.Faction;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A plain AI's stand-in Character (ADR 0162): of the deck's faction, the same for the same seed,
/// any Character for a faction no one plays.
class StandInTest {

    private static final Roster ROSTER = Roster.standard();

    @Test
    void aStandInPlaysTheDecksFactionAndTheSeedPicksWhich() {
        for (var faction : ROSTER.factions()) {
            var picked = new HashSet<String>();
            for (long seed = 0; seed < 40; seed++) {
                var character = StandIn.of(ROSTER, faction, seed).orElseThrow();
                assertEquals(faction, character.faction());
                assertEquals(character, StandIn.of(ROSTER, faction, seed).orElseThrow(), "the same for the same seed");
                picked.add(character.id());
            }
            assertTrue(picked.size() > 1, "different matches, different faces: " + faction);
        }
    }

    @Test
    void aFactionNoOnePlaysTakesAnyCharacterAndAnEmptyRosterNone() {
        assertTrue(ROSTER.of(Faction.NEUTRAL).isEmpty());
        assertTrue(StandIn.of(ROSTER, Faction.NEUTRAL, 3).isPresent());
        assertTrue(StandIn.of(Roster.of(List.of()), Faction.NEUTRAL, 3).isEmpty());
    }
}
