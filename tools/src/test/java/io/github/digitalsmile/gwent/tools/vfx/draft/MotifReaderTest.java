package io.github.digitalsmile.gwent.tools.vfx.draft;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MotifReaderTest {

    @Test
    void theVerbThatComesFirstIsTheMotif() {
        assertEquals(Motif.STRIKE, MotifReader.read("Deploy: Damage an enemy unit by 3 and boost an allied unit by 3."));
        assertEquals(Motif.BOOST, MotifReader.read("Deploy: Boost an allied unit by 3, then damage an enemy unit by 3."));
        assertEquals(Motif.CONSUME, MotifReader.read("Deploy: Consume an allied unit, then boost self by its power."));
        assertEquals(Motif.LOCK, MotifReader.read("Deploy: Lock a unit and move it to the other row."));
        assertEquals(Motif.SEIZE, MotifReader.read("Deathwish: Seize a random enemy unit with 4 or less power."));
        assertEquals(Motif.BLEED, MotifReader.read("Deploy: Drain an enemy unit by 3."));
        assertEquals(Motif.DUEL, MotifReader.read("Deploy (Melee): Clash with the highest-power enemy unit."));
        assertEquals(Motif.SHIELD, MotifReader.read("Deploy (Might): Gain Resilience."));
        assertEquals(Motif.SEIZE, MotifReader.read("Deploy: Give an enemy unit Spying."));
        assertEquals(Motif.BANISH, MotifReader.read("Deploy: Give an enemy unit Doomed."));
        assertEquals(Motif.DRAW, MotifReader.read("Timer 2 (Ranged): Each player draws a unit."));
        assertEquals(Motif.TRANSFORM, MotifReader.read("Deploy: Set a unit's power equal to its provision cost."));
        assertEquals(Motif.RITUAL, MotifReader.read("Order: Trigger an allied unit's Deathwish ability."));
        assertEquals(Motif.DRAW, MotifReader.read("Create and play a bronze Monsters card."));
        assertEquals(Motif.DESTROY, MotifReader.read("Each player destroys their lowest-power unit."));
        assertEquals(Motif.DRAW, MotifReader.read("Deploy: Discard the rightmost card in your hand."));
    }

    @Test
    void aMoveToADeckAHandOrAGraveyardMovesACardNotAUnit() {
        assertEquals(Motif.MOVE, MotifReader.read("Order: Move a unit to the other row."));
        assertEquals(Motif.DRAW, MotifReader.read("Deploy: Move a bronze Warrior from your deck to your graveyard."));
    }

    @Test
    void aHazardItNamesWinsOverAnyVerb() {
        assertEquals(Motif.FOG, MotifReader.read("Deathwish: Spawn Fog on the opposite row for 3 turns."));
        assertEquals(Motif.BLOOD_MOON, MotifReader.read("Spawn Blood Moon on an enemy row for 5 turns, then Spawn 2 Ekimmaras."));
        assertEquals(Motif.DREAM, MotifReader.read("Spawn Dragon's Dream on an enemy row."));
        assertEquals(Motif.CLEAR, MotifReader.read("Clear all Hazards from your side."));
        assertEquals(Motif.DREAM, MotifReader.read("Prologue: Spawn Cataclysm on both enemy rows for 2 turns."));
    }

    @Test
    void wordsThatOnlyDescribeAUnitAreNotVerbs() {
        assertEquals(Motif.BOOST, MotifReader.read("Whenever an adjacent unit takes damage, boost self by 1."));
        assertEquals(Motif.BOOST, MotifReader.read("Melee: Whenever a unit is destroyed during your turn, boost self by 2."));
        assertEquals(Motif.PRESENCE, MotifReader.read("Immunity."), "no verb at all");
        assertEquals(Motif.BOOST, MotifReader.read("Whenever you play an artifact, boost the lowest-power allied unit by 3."),
                "the play a trigger waits for");
        assertEquals(Motif.VOLLEY, MotifReader.read("Deploy (Melee): Each allied Elven Deadeye damages a random enemy unit by 2."),
                "damages is the verb, its targets many");
    }

    @Test
    void aDamageToManyIsAVolley() {
        assertEquals(Motif.VOLLEY, MotifReader.read("Deploy: Damage all enemy units on the opposite row by 1."));
        assertEquals(Motif.VOLLEY, MotifReader.read("Deploy: Damage 3 adjacent enemies by 1."));
        assertEquals(Motif.VOLLEY, MotifReader.read("Order: Split 4 damage randomly between all enemy units."));
        assertEquals(Motif.STRIKE, MotifReader.read("Deploy: Damage an enemy unit by the number of damaged units."),
                "units after the amount are not its targets");
        assertEquals(Motif.STRIKE, MotifReader.read("Deploy (Ranged): Damage self down to 1, then play all copies of it."),
                "nor after the phrase");
    }

    @Test
    void theTargetsAreTheWordsBeforeTheAmount() {
        assertEquals("damage all enemy units", MotifReader.targets("damage all enemy units by 1 each", 0));
    }
}
