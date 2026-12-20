package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.powers;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_VANGUARD;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.WAYLAY;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael base set's bronze units beyond the starter deck.
/// Ids: player 0's cards in the order added, then player 1's; created cards follow.
/// Pyrotechnician (4 power, 2 armor) stands in for "an allied unit with Armor"; Mahakam Defender for
/// "a Dwarf".
@Tag("data")
class ScoiataelBaseSetBronzesTest {

    @Test
    void vriheddSappersPurifyAnyUnitSinceTheyAreAnElf() {
        // p0: 0 sappers, 1, 2 (3) melee Locked | p1: 3 (5) melee Locked, 4
        var state = Given.state().hand(0, card(VRIHEDD_SAPPERS), unit(1, 1)).melee(0, unit(2, 3))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        state.addStatus(2, Status.LOCK);
        state.addStatus(3, Status.LOCK);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2, 3), options(state), "any unit");
        choose(state, 3);
        assertFalse(state.hasStatus(3, Status.LOCK));
        assertTrue(state.hasStatus(2, Status.LOCK));
    }

    @Test
    void dwarvenSkirmisherGainsArmorWhenItsTargetSurvivesAndStrikesAgainWhileArmored() {
        // p0: 0 skirmisher, 1 | p1: 2 (5) melee, 3 (2) melee, 4
        var given = Given.state().hand(0, card(DWARVEN_SKIRMISHER), unit(1, 1)).melee(1, unit(2, 5), unit(3, 2))
                .hand(1, unit(4, 1));
        var survived = given.build();
        play(survived, 0, Row.MELEE);
        choose(survived, 2);
        assertEquals(2, survived.power(2));
        assertEquals(1, survived.armor(0), "it survived");
        apply(survived, new Pass());
        assertTrue(canUseOrder(survived, 0), "Barricade");
        order(survived, 0);
        choose(survived, 3);
        assertEquals(Zone.GRAVEYARD, survived.zoneOf(3));

        var killed = given.build();
        play(killed, 0, Row.MELEE);
        choose(killed, 3);
        assertEquals(Zone.GRAVEYARD, killed.zoneOf(3));
        assertEquals(0, killed.armor(0), "no survivor, no Armor");
        apply(killed, new Pass());
        assertFalse(canUseOrder(killed, 0), "no Barricade");

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.pendingChoice().isEmpty(), "Deploy (Melee) only");
    }

    @ParameterizedTest
    @CsvSource({"1, 5", "0, 4"})
    void mahakamDefenderGrowsAtTheTurnsEndWhileArmored(int armor, int power) {
        // p0: 0 defender (4, no armor) melee, 1 | p1: 2
        var state = Given.state().melee(0, card(MAHAKAM_DEFENDER)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setArmor(0, armor);
        play(state, 1, Row.MELEE);
        assertEquals(power, state.power(0));
    }

    @Test
    void dwarvenMercenaryHurtsItselfForEachNonDwarfInHand() {
        // p0: 0 mercenary, 1 defender, 2 (1), 3 (1), 4 frost | p1: 5
        var state = Given.state().hand(0, card(DWARVEN_MERCENARY), card(MAHAKAM_DEFENDER), unit(2, 1), unit(3, 1), card(BITING_FROST))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(5, state.power(0), "two non-Dwarf units; the special does not count");
    }

    @Test
    void hawkerSupportBoostsAHandUnitMoreWhenItWasAlreadyBoosted() {
        // p0: 0 support, 1 (3), 2 (3, boosted to 5) | p1: 3
        var given = Given.state().hand(0, card(HAWKER_SUPPORT), unit(1, 3), unit(2, 3)).hand(1, unit(3, 1));
        var plain = given.build();
        plain.setPower(2, 5);
        play(plain, 0, Row.MELEE);
        assertEquals(List.of(1, 2), options(plain), "units in hand");
        choose(plain, 1);
        assertEquals(4, plain.power(1));

        var boosted = given.build();
        boosted.setPower(2, 5);
        play(boosted, 0, Row.MELEE);
        choose(boosted, 2);
        assertEquals(8, boosted.power(2), "already boosted: by 3");
    }

    @ParameterizedTest
    @CsvSource({"MELEE, 5, the Defender and itself", "RANGED, 4, itself"})
    void mahakamGuardCountsTheDwarvesOnItsRowItselfIncluded(Row row, int power, String why) {
        // p0: 0 guard, 1 defender melee, 2 (1) melee, 3 | p1: 4
        var state = Given.state().hand(0, card(MAHAKAM_GUARD)).melee(0, card(MAHAKAM_DEFENDER), unit(2, 1)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, row);
        assertEquals(power, state.power(0), why);
    }

    @Test
    void scoiataelNeophyteSpawnsACopyOnTheOtherRowAndTurnsAnElfIntoADeadeye() {
        // p0: 0 neophyte, 1 | p1: 2; 3 the copy
        var given = Given.state().hand(0, card(SCOIATAEL_NEOPHYTE), unit(1, 1)).hand(1, unit(2, 1));
        var other = given.build();
        play(other, 0, Row.MELEE);
        int copy = other.instanceCount() - 1;
        assertEquals(SCOIATAEL_NEOPHYTE, other.def(copy).id());
        assertEquals(Zone.RANGED, other.zoneOf(copy));
        assertEquals(2, other.power(copy), "a base copy");
        apply(other, new Pass());
        order(other, 0);
        assertEquals(List.of(0, copy), options(other), "an allied Elf, itself included");
        choose(other, copy);
        assertEquals(ELVEN_DEADEYE, other.def(copy).id());
        assertEquals(3, other.power(copy));

        var self = given.build();
        play(self, 0, Row.MELEE);
        apply(self, new Pass());
        order(self, 0);
        choose(self, 0);
        assertEquals(ELVEN_DEADEYE, self.def(0).id());
    }

    @Test
    void pyrotechnicianBlastsARandomEnemyAndItself() {
        // p0: 0 pyrotechnician melee, 1 | p1: 2 (6) melee, 3
        var state = Given.state().melee(0, card(PYROTECHNICIAN)).hand(0, unit(1, 1)).melee(1, unit(2, 6)).hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(2, state.power(2));
        assertEquals(List.of(2, 0), List.of(state.power(0), state.armor(0)), "its own 2 Armor took 2 of the 4");
    }

    @Test
    void elvenScribeGrowsBySixOnTheThirdSpecial() {
        // p0: 0 scribe melee, 1 waylay, 2 waylay, 3 waylay, 4 | p1: 5 (20) melee, 6
        var state = Given.state().melee(0, card(ELVEN_SCRIBE)).hand(0, card(WAYLAY), card(WAYLAY), card(WAYLAY), unit(4, 1))
                .melee(1, unit(5, 20)).hand(1, unit(6, 1)).build();
        special(state, 1);
        choose(state, 5);
        apply(state, new Pass());
        special(state, 2);
        choose(state, 5);
        assertEquals(4, state.power(0), "two Counters removed");
        special(state, 3);
        choose(state, 5);
        assertEquals(10, state.power(0), "the Counter reached 0");
        assertEquals(3, state.counter(0));
    }

    @Test
    void pantherDamagesFromMeleeAndBleedsFromRanged() {
        // p0: 0 panther, 1 | p1: 2 (5) melee, 3
        var given = Given.state().hand(0, card(PANTHER), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        choose(melee, 2);
        assertEquals(3, melee.power(2));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        choose(ranged, 2);
        assertEquals(List.of(5, -4), List.of(ranged.power(2), ranged.vitality(2)), "Bleeding (4), ticking on its own turns");
    }

    @Test
    void dwarvenAgitatorArmorsTwoHandDwarvesAndEveryDwarfPlayed() {
        // p0: 0 agitator, 1 defender, 2 guard, 3 (1) | p1: 4
        var state = Given.state().hand(0, card(DWARVEN_AGITATOR), card(MAHAKAM_DEFENDER), card(MAHAKAM_GUARD), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1, 2), options(state), "Dwarves in hand");
        choose(state, 1);
        choose(state, 2);
        assertTrue(state.pendingChoice().isEmpty());
        assertEquals(List.of(1, 1), List.of(state.armor(1), state.armor(2)));
        apply(state, new Pass());
        play(state, 1, Row.MELEE);
        assertEquals(2, state.armor(1), "a Dwarf played: 1 more");
        play(state, 3, Row.MELEE);
        assertEquals(0, state.armor(3), "not a Dwarf");
    }

    @Test
    void elvenSwordmasterStrikesFromMeleeAndElvesShortenItsCooldown() {
        // p0: 0 swordmaster melee, 1 vanguard, 2 | p1: 3 (5) melee, 4
        var state = Given.state().melee(0, card(ELVEN_SWORDMASTER)).hand(0, card(VRIHEDD_VANGUARD), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 3);
        assertEquals(4, state.power(3));
        assertEquals(2, state.cooldown(0));
        play(state, 1, Row.MELEE);
        assertEquals(1, state.cooldown(0), "an Elf played");

        // p0: 0 swordmaster ranged, 1 | p1: 2 (5) melee, 3
        var ranged = Given.state().ranged(0, card(ELVEN_SWORDMASTER)).hand(0, unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        ranged.setCharges(0, -1);
        assertFalse(canUseOrder(ranged, 0), "Order (Melee)");
    }

    @Test
    void mahakamVolunteersSummonTheirCopiesNextToAnotherDwarf() {
        // p0: 0 volunteers, 1 volunteers (deck), 2 defender melee, 3 | p1: 4
        var withDwarf = Given.state().hand(0, card(MAHAKAM_VOLUNTEERS)).deck(0, card(MAHAKAM_VOLUNTEERS))
                .melee(0, card(MAHAKAM_DEFENDER)).hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        play(withDwarf, 0, Row.RANGED);
        assertEquals(Zone.RANGED, withDwarf.zoneOf(1), "Summoned to this row");

        // p0: 0 volunteers, 1 volunteers (deck), 2 | p1: 3
        var alone = Given.state().hand(0, card(MAHAKAM_VOLUNTEERS)).deck(0, card(MAHAKAM_VOLUNTEERS)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(alone, 0, Row.RANGED);
        assertEquals(Zone.DECK, alone.zoneOf(1), "the Volunteers are no other Dwarf");
    }

    @Test
    void halfElfHunterSpawnsADeadeyeAndGrowsWithHarmony() {
        // p0: 0 hunter, 1 guard, 2 vanguard, 3 | p1: 4; 5 the Deadeye
        var state = Given.state().hand(0, card(HALF_ELF_HUNTER), card(MAHAKAM_GUARD), card(VRIHEDD_VANGUARD), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        int deadeye = state.instanceCount() - 1;
        assertEquals(ELVEN_DEADEYE, state.def(deadeye).id());
        assertEquals(Zone.MELEE, state.zoneOf(deadeye));
        apply(state, new Pass());
        play(state, 1, Row.MELEE);
        assertEquals(4, state.power(0), "Harmony: the first Dwarf");
        play(state, 2, Row.MELEE);
        assertEquals(4, state.power(0), "an Elf among Elves");
    }

    @Test
    void dolBlathannaBomberHitsTwoRandomEnemies() {
        // p0: 0 bomber, 1 | p1: 2 (5), 3 (5) melee, 4
        var state = Given.state().hand(0, card(DOL_BLATHANNA_BOMBER), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(3, 3), powers(state, 2, 3));
    }

    @Test
    void mahakamMarauderTakesVitalityOrWithArmorABoostEqualToAnAllysArmor() {
        // p0: 0 marauder, 1 pyrotechnician melee, 2 | p1: 3
        var given = Given.state().hand(0, card(MAHAKAM_MARAUDER)).melee(0, card(PYROTECHNICIAN)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1));
        var bare = given.build();
        play(bare, 0, Row.MELEE);
        assertEquals(List.of(1), options(bare));
        choose(bare, 1);
        assertEquals(List.of(5, 1), List.of(bare.power(0), bare.vitality(0)), "Vitality (2), one tick at the turn's end");

        var armored = given.build();
        armored.setArmor(0, 1);
        play(armored, 0, Row.MELEE);
        choose(armored, 1);
        assertEquals(List.of(6, 0), List.of(armored.power(0), armored.vitality(0)), "Barricade: a boost instead");
    }

    @Test
    void hawkerSmugglerOnMeleeBoostsARandomHandUnitAtTheTurnsEnd() {
        // p0: 0 smuggler, 1 (3), 2 (1) | p1: 3
        var given = Given.state().hand(0, unit(1, 3), unit(2, 1)).hand(1, unit(3, 1));
        var melee = Given.state().melee(0, card(HAWKER_SMUGGLER)).hand(0, unit(1, 3), unit(2, 1)).hand(1, unit(3, 1)).build();
        play(melee, 2, Row.MELEE);
        assertEquals(4, melee.power(1), "the only unit left in hand");

        var ranged = Given.state().ranged(0, card(HAWKER_SMUGGLER)).hand(0, unit(1, 3), unit(2, 1)).hand(1, unit(3, 1)).build();
        play(ranged, 2, Row.MELEE);
        assertEquals(3, ranged.power(1), "Melee only");
        assertEquals(2, given.build().zoneSize(0, Zone.HAND));
    }

    @Test
    void farseerBoostsAnUnboostedHandUnitByTheBoostedOnes() {
        // p0: 0 farseer, 1 (3, boosted), 2 (3, boosted), 3 (3) | p1: 4
        var state = Given.state().hand(0, card(FARSEER), unit(1, 3), unit(2, 3), unit(3, 3)).hand(1, unit(4, 1)).build();
        state.setPower(1, 5);
        state.setPower(2, 4);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(3), options(state), "unboosted units in hand");
        choose(state, 3);
        assertEquals(5, state.power(3));
    }
}
