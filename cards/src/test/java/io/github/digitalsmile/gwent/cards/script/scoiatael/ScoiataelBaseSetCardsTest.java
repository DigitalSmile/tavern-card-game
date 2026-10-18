package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.card.Rarity;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.WOLF_PACK;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralUtilityCards.PETRIS_PHILTER;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelBaseSetCards.*;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_BRIGADE;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_DRAGOON;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_VANGUARD;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.WAYLAY;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.DRYADS_CARESS;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.ROWDY_DWARF;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.TEMPERING;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.YOUNG_DRYAD;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The rest of the Scoia'tael base set. Ids: player 0's cards in the order added, then player 1's;
/// created cards follow. Vrihedd Dragoon stands in for "something moves a unit"; Pyrotechnician
/// (4 power, 2 armor) for "an allied unit with Armor"; Mahakam Defender for "a Dwarf".
@Tag("data")
class ScoiataelBaseSetCardsTest {

    private static final int OWN_MELEE = new RowRef(0, Row.MELEE).code();
    private static final int ENEMY_MELEE = new RowRef(1, Row.MELEE).code();

    private static List<Integer> powers(GameState state, int... ids) {
        return Arrays.stream(ids).map(state::power).boxed().toList();
    }

    private static List<Integer> ofCard(GameState state, int cardId) {
        return IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == cardId).boxed().toList();
    }

    /// A bronze Scoia'tael unit of 4 power whose only category is `category`.
    private static CardDef scoiatael(int id, String category) {
        return new CardDef(id, Faction.SCOIATAEL, CardType.UNIT, CardColor.BRONZE, Rarity.COMMON, 4, 0, 4,
                List.of(category), Set.of(), 0, false, true);
    }

    // ---------------------------------------------------------------- specials

    @Test
    void moranaRunestoneCreatesAndPlaysABronzeScoiataelCard() {
        // p0: 0 runestone, 1 | p1: 2 (5) melee, 3; 4 the created card
        var state = Given.state().hand(0, card(MORANA_RUNESTONE), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        special(state, 0);
        var offers = options(state);
        assertEquals(3, offers.size());
        for (int cardId : offers) {
            assertEquals(Faction.SCOIATAEL, card(cardId).faction());
            assertEquals(CardColor.BRONZE, card(cardId).color());
        }
        int picked = offers.getFirst();
        choose(state, picked);
        while (state.pendingChoice().isPresent()) {
            choose(state, options(state).getFirst());
        }
        var created = ofCard(state, picked);
        assertFalse(created.isEmpty(), "a new instance of the pick");
        int first = created.getFirst();
        assertTrue(state.zoneOf(first).isRow() || state.zoneOf(first) == Zone.GRAVEYARD, "played");
    }

    @Test
    void isengrimsCouncilOffersADwarfADryadAndAnElfFromTheDeckThenPlaysOneBoosted() {
        // p0: 0 council, 1; deck 2 defender, 3 braenn, 4 brigade, 5 | p1: 6, 7 (5) melee
        var state = Given.state().hand(0, card(ISENGRIMS_COUNCIL), unit(1, 1))
                .deck(0, card(MAHAKAM_DEFENDER), card(BRAENN), card(VRIHEDD_BRIGADE), unit(5, 1))
                .hand(1, unit(6, 1)).melee(1, unit(7, 5)).build();
        special(state, 0);
        assertEquals(List.of(2, 3, 4), options(state), "a Dwarf, a Dryad and an Elf");
        choose(state, 3);
        choose(state, OWN_MELEE);
        assertEquals(Zone.MELEE, state.zoneOf(3));
        assertEquals(7, state.power(3), "boosted by 2");
        assertEquals(List.of(), state.remembered(0), "forgotten");

        // p0: 0 council, 1; deck 2 defender, 3 | p1: 4
        var dwarfOnly = Given.state().hand(0, card(ISENGRIMS_COUNCIL), unit(1, 1)).deck(0, card(MAHAKAM_DEFENDER), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        special(dwarfOnly, 0);
        assertEquals(List.of(2), options(dwarfOnly), "only a Dwarf to look at");
    }

    @Test
    void callOfTheForestPlaysANonNeutralUnitFromTheDeckAndBoostsIt() {
        // p0: 0 call, 1; deck 2 (1), 3 defender, 4 wolf pack | p1: 5
        var state = Given.state().hand(0, card(CALL_OF_THE_FOREST), unit(1, 1))
                .deck(0, unit(2, 1), card(MAHAKAM_DEFENDER), card(WOLF_PACK)).hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(2, 3), options(state), "not the Neutral Wolf Pack");
        choose(state, 3);
        choose(state, OWN_MELEE);
        assertEquals(Zone.MELEE, state.zoneOf(3));
        assertEquals(5, state.power(3));
    }

    // ---------------------------------------------------------------- bronzes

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

    @Test
    void mahakamDefenderGrowsAtTheTurnsEndWhileArmored() {
        // p0: 0 defender melee, 1 | p1: 2
        var given = Given.state().melee(0, card(MAHAKAM_DEFENDER)).hand(0, unit(1, 1)).hand(1, unit(2, 1));
        var armored = given.build();
        armored.setArmor(0, 1);
        play(armored, 1, Row.MELEE);
        assertEquals(5, armored.power(0));

        var bare = given.build();
        play(bare, 1, Row.MELEE);
        assertEquals(4, bare.power(0));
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

    @Test
    void mahakamGuardCountsTheDwarvesOnItsRowItselfIncluded() {
        // p0: 0 guard, 1 defender melee, 2 (1) melee, 3 | p1: 4
        var given = Given.state().hand(0, card(MAHAKAM_GUARD)).melee(0, card(MAHAKAM_DEFENDER), unit(2, 1)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(5, melee.power(0), "the Defender and itself");

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(4, ranged.power(0), "itself");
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

    // ---------------------------------------------------------------- golds

    @Test
    void braennGainsZealAmongTwoDryadsAndPecksWithThreeCharges() {
        // p0: 0 braenn, 1 dryad melee, 2 | p1: 3 (5) melee, 4
        var withDryad = Given.state().hand(0, card(BRAENN)).melee(0, card(YOUNG_DRYAD)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(withDryad, 0, Row.MELEE);
        assertTrue(withDryad.hasStatus(0, Status.ZEAL), "Braenn and the Young Dryad");
        order(withDryad, 0);
        choose(withDryad, 3);
        assertEquals(4, withDryad.power(3));
        assertEquals(2, withDryad.charges(0));

        // p0: 0 braenn, 1 | p1: 2 (5) melee, 3
        var alone = Given.state().hand(0, card(BRAENN), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        play(alone, 0, Row.MELEE);
        assertFalse(alone.hasStatus(0, Status.ZEAL));
        assertFalse(canUseOrder(alone, 0));
    }

    @Test
    void morennDamagesFromMeleeAndLocksFromRanged() {
        // p0: 0 morenn, 1 (3) melee, 2 | p1: 3 (5) melee, 4
        var given = Given.state().hand(0, card(MORENN)).melee(0, unit(1, 3)).hand(0, unit(2, 1)).melee(1, unit(3, 5)).hand(1, unit(4, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(3), options(melee));
        choose(melee, 3);
        assertEquals(3, melee.power(3));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(1, 3), options(ranged), "a unit");
        choose(ranged, 1);
        assertTrue(ranged.hasStatus(1, Status.LOCK));
    }

    @Test
    void eibhearHattoriBoostsTheLowestAllyWheneverAnArtifactIsPlayed() {
        // p0: 0 eibhear melee, 1 (2) melee, 2 philter, 3 | p1: 4
        var state = Given.state().melee(0, card(EIBHEAR_HATTORI), unit(1, 2)).hand(0, card(PETRIS_PHILTER), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 2, Row.RANGED);
        assertEquals(5, state.power(1), "the artifact's reaction, before its Deploy");
        choose(state, 0);
        assertEquals(9, state.power(0), "the Philter's own boost");
    }

    @Test
    void paulieDahlbergMovesAUnitAndArmorsAnAlly() {
        // p0: 0 paulie, 1 (3) melee, 2 | p1: 3 (5) melee, 4
        var state = Given.state().hand(0, card(PAULIE_DAHLBERG)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1, 3), options(state), "a unit");
        choose(state, 3);
        assertEquals(Zone.RANGED, state.zoneOf(3));
        apply(state, new Pass());
        order(state, 0);
        assertEquals(List.of(1), options(state), "an allied unit");
        choose(state, 1);
        assertEquals(2, state.armor(1));
    }

    @Test
    void barclayElsArmorsBareDwarvesAndBoostsArmoredOnes() {
        // p0: 0 barclay, 1 defender melee, 2 pyrotechnician melee, 3 (1) melee, 4 | p1: 5
        var state = Given.state().hand(0, card(BARCLAY_ELS)).melee(0, card(MAHAKAM_DEFENDER), card(PYROTECHNICIAN), unit(3, 1))
                .hand(0, unit(4, 1)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1, 1), List.of(state.armor(1), state.armor(0)), "bare Dwarves, Barclay included");
        assertEquals(List.of(5, 2), List.of(state.power(2), state.armor(2)), "already armored: boosted");
        assertEquals(List.of(1, 0), List.of(state.power(3), state.armor(3)), "not a Dwarf");
    }

    @Test
    void aelirennSummonsHerselfAtTheTurnsEndWithFiveElves() {
        // p0: 0 aelirenn (deck), 1, 2, 3, 4 deadeyes melee, 5 vanguard, 6 (1) | p1: 7
        var given = Given.state().deck(0, card(AELIRENN))
                .melee(0, card(ELVEN_DEADEYE), card(ELVEN_DEADEYE), card(ELVEN_DEADEYE), card(ELVEN_DEADEYE))
                .hand(0, card(VRIHEDD_VANGUARD), unit(6, 1)).hand(1, unit(7, 1));
        var five = given.build();
        play(five, 5, Row.RANGED);
        assertEquals(Zone.MELEE, five.zoneOf(0), "to the Melee row");
        assertEquals(0, five.sideOf(0));

        var four = given.build();
        play(four, 6, Row.RANGED);
        assertEquals(Zone.DECK, four.zoneOf(0));
    }

    @Test
    void sheldonSkaggsHitsByHisOwnBoostFromMelee() {
        // p0: 0 sheldon, 1 | p1: 2 (8) melee, 3
        var given = Given.state().hand(0, card(SHELDON_SKAGGS), unit(1, 1)).melee(1, unit(2, 8)).hand(1, unit(3, 1));
        var boosted = given.build();
        boosted.setPower(0, 9);
        play(boosted, 0, Row.MELEE);
        choose(boosted, 2);
        assertEquals(5, boosted.power(2), "boosted by 3 in hand");

        var plain = given.build();
        play(plain, 0, Row.MELEE);
        choose(plain, 2);
        assertEquals(8, plain.power(2), "not boosted: nothing");

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.pendingChoice().isEmpty());
    }

    @Test
    void xavierMoranArmorsUpOnMeleeWithEachDwarfAndGrowsWhileArmored() {
        // p0: 0 xavier, 1 defender, 2 | p1: 3
        var melee = Given.state().melee(0, card(XAVIER_MORAN)).hand(0, card(MAHAKAM_DEFENDER), unit(2, 1)).hand(1, unit(3, 1)).build();
        play(melee, 1, Row.MELEE);
        assertEquals(List.of(6, 1), List.of(melee.power(0), melee.armor(0)), "1 Armor, then Barricade at the turn's end");

        var ranged = Given.state().ranged(0, card(XAVIER_MORAN)).hand(0, card(MAHAKAM_DEFENDER), unit(2, 1)).hand(1, unit(3, 1)).build();
        play(ranged, 1, Row.MELEE);
        assertEquals(List.of(5, 0), List.of(ranged.power(0), ranged.armor(0)), "Melee only");
    }

    @Test
    void dennisCranmerBoostsNeighboursByTheirArmor() {
        // p0: 0 dennis, 1 pyrotechnician melee, 2 (3) melee, 3 | p1: 4
        var state = Given.state().hand(0, card(DENNIS_CRANMER)).melee(0, card(PYROTECHNICIAN), unit(2, 3)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 1));
        assertEquals(List.of(6, 3), powers(state, 1, 2), "2 Armor, no Armor");
    }

    @Test
    void yarpenZigrinStrikesThenTurnsHisArmorIntoPower() {
        // p0: 0 yarpen, 1 | p1: 2 (5) melee, 3
        var state = Given.state().hand(0, card(YARPEN_ZIGRIN), unit(1, 1), unit(2, 1)).melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        state.setArmor(0, 2);
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(2, state.power(3));
        assertEquals(List.of(8, 0), List.of(state.power(0), state.armor(0)), "Barricade at the turn's end");
        apply(state, new Pass());
        play(state, 1, Row.MELEE);
        assertEquals(8, state.power(0), "no Armor, nothing");
    }

    @Test
    void eleyasDestroysAnAllyForTwoDeadeyes() {
        // p0: 0 eleyas, 1 (3) melee, 2 | p1: 3; 4, 5 the Deadeyes
        var state = Given.state().hand(0, card(ELEYAS)).melee(0, unit(1, 3)).hand(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
        assertEquals(2, ofCard(state, ELVEN_DEADEYE).size());
        assertEquals(3, state.zoneSize(0, Zone.MELEE));

        // p0: 0 eleyas, 1 | p1: 2
        var alone = Given.state().hand(0, card(ELEYAS), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(alone, 0, Row.MELEE);
        assertEquals(List.of(), ofCard(alone, ELVEN_DEADEYE), "nothing to destroy, nothing Spawned");
    }

    @Test
    void pavkoGaleHitsHarderWithOnlyNonNeutralUnits() {
        // p0: 0 pavko ranged, 1 (3) melee, 2 | p1: 3 (5) melee, 4
        var given = Given.state().ranged(0, card(PAVKO_GALE)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1));
        var pure = given.build();
        pure.setCharges(0, -1);
        order(pure, 0);
        assertEquals(List.of(1, 3), options(pure), "a unit");
        choose(pure, 3);
        assertEquals(3, pure.power(3));
        assertEquals(1, pure.cooldown(0));

        // p0: 0 pavko ranged, 1 wolf pack melee, 2 | p1: 3 (5) melee, 4
        var mixed = Given.state().ranged(0, card(PAVKO_GALE)).melee(0, card(WOLF_PACK)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        mixed.setCharges(0, -1);
        order(mixed, 0);
        choose(mixed, 3);
        assertEquals(4, mixed.power(3), "a Neutral ally: by 1");

        var melee = Given.state().melee(0, card(PAVKO_GALE)).hand(0, unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        melee.setCharges(0, -1);
        assertFalse(canUseOrder(melee, 0), "Order (Ranged)");
    }

    @Test
    void saesenthessisDropsHerImmunityUntilHerNextTurn() {
        // p0: 0 saesenthessis melee, 1, 2 | p1: 3 dragoon, 4, 5 (5) melee
        var state = Given.state().melee(0, card(SAESENTHESSIS)).hand(0, unit(1, 1), unit(2, 1))
                .hand(1, card(VRIHEDD_DRAGOON), unit(4, 1)).melee(1, unit(5, 5)).build();
        state.addStatus(0, Status.IMMUNITY);
        state.setCharges(0, 1);
        order(state, 0);
        assertFalse(state.hasStatus(0, Status.IMMUNITY));
        play(state, 1, Row.MELEE);
        play(state, 3, Row.MELEE);
        assertEquals(List.of(0, 1, 5), options(state), "a target now");
        choose(state, 0);
        assertEquals(Zone.RANGED, state.zoneOf(0));
        assertTrue(state.hasStatus(0, Status.IMMUNITY), "back at the start of her turn");
        assertEquals(0, state.counter(0));
    }

    @Test
    void zoltanChivayIsResilientAndBoostsAdjacentDwarves() {
        // p0: 0 zoltan, 1 defender melee, 2 (2) melee, 3 | p1: 4
        var state = Given.state().hand(0, card(ZOLTAN_CHIVAY)).melee(0, card(MAHAKAM_DEFENDER), unit(2, 2)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 1));
        assertTrue(state.hasStatus(0, Status.RESILIENCE));
        assertEquals(List.of(6, 2), powers(state, 1, 2), "the Dwarf only");
    }

    @Test
    void aglaisDoublesHerBoostAtTheEndOfHerTurnOnce() {
        // p0: 0 aglais, 1, 2 | p1: 3
        var given = Given.state().hand(0, card(AGLAIS), unit(1, 1), unit(2, 1)).hand(1, unit(3, 1));
        var boosted = given.build();
        boosted.setPower(0, 7);
        play(boosted, 0, Row.MELEE);
        assertEquals(10, boosted.power(0), "3 doubled");
        apply(boosted, new Pass());
        play(boosted, 1, Row.MELEE);
        assertEquals(10, boosted.power(0), "this turn only");

        var plain = given.build();
        play(plain, 0, Row.MELEE);
        assertEquals(4, plain.power(0));
    }

    @Test
    void ithlinneBoostsANonNeutralHandUnit() {
        // p0: 0 ithlinne, 1 (3), 2 wolf pack, 3 frost | p1: 4
        var state = Given.state().hand(0, card(ITHLINNE_AEGLI), unit(1, 3), card(WOLF_PACK), card(BITING_FROST))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state), "neither the Neutral unit nor the special");
        choose(state, 1);
        assertEquals(7, state.power(1));
    }

    @Test
    void saskiaSpawnsOneOfThreeAndGainsTheMatchingOrder() {
        // p0: 0 saskia, 1 | p1: 2 (5) melee, 3; 4 the Spawn, 5 the special
        var given = Given.state().hand(0, card(SASKIA), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1));
        var dwarf = given.build();
        play(dwarf, 0, Row.MELEE);
        assertEquals(List.of(ELVEN_DEADEYE, ROWDY_DWARF, YOUNG_DRYAD), options(dwarf));
        choose(dwarf, ROWDY_DWARF);
        int spawn = dwarf.instanceCount() - 1;
        assertEquals(ROWDY_DWARF, dwarf.def(spawn).id());
        assertEquals(Zone.MELEE, dwarf.zoneOf(spawn));
        assertFalse(canUseOrder(dwarf, 0), "no Zeal");
        apply(dwarf, new Pass());
        order(dwarf, 0);
        assertEquals(TEMPERING, dwarf.def(spawn + 1).id());
        choose(dwarf, spawn);
        assertEquals(List.of(7, 3), List.of(dwarf.power(spawn), dwarf.armor(spawn)));
        assertFalse(canUseOrder(dwarf, 0), "once");

        var dryad = given.build();
        play(dryad, 0, Row.MELEE);
        choose(dryad, YOUNG_DRYAD);
        apply(dryad, new Pass());
        order(dryad, 0);
        assertEquals(DRYADS_CARESS, dryad.def(spawn + 1).id());
        choose(dryad, spawn);
        assertEquals(List.of(5, 3), List.of(dryad.power(spawn), dryad.vitality(spawn)));

        var elf = given.build();
        play(elf, 0, Row.MELEE);
        choose(elf, ELVEN_DEADEYE);
        apply(elf, new Pass());
        order(elf, 0);
        assertEquals(WAYLAY, elf.def(spawn + 1).id());
        choose(elf, 2);
        assertEquals(2, elf.power(2));
    }

    @Test
    void brouverHoogArmorsUpByTheDwarvesInHandAndFeedsHisArmorToTheRow() {
        // p0: 0 brouver, 1 defender, 2 guard, 3 (1), 4 pyrotechnician melee, 5 (3) melee | p1: 6
        var state = Given.state().hand(0, card(BROUVER_HOOG), card(MAHAKAM_DEFENDER), card(MAHAKAM_GUARD), unit(3, 1))
                .melee(0, card(PYROTECHNICIAN), unit(5, 3)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(7, 1), List.of(state.power(0), state.armor(0)), "2 Armor for 2 Dwarves, then Barricade: +1, -1 Armor");
        assertEquals(List.of(5, 3), powers(state, 4, 5), "the armored Dwarf, not the bare unit");
        apply(state, new Pass());
        play(state, 3, Row.RANGED);
        assertEquals(List.of(8, 0), List.of(state.power(0), state.armor(0)), "the last Armor");
        play(state, 1, Row.RANGED);
        assertEquals(8, state.power(0), "no Armor: no Barricade");
    }

    @Test
    void milvaSharpshooterAmbushesEnemiesThatMoveOnHerControllersTurn() {
        // p0: 0 milva (deck), 1 dragoon, 2 | p1: 3 (5) melee, 4
        var mine = Given.state().deck(0, card(MILVA_SHARPSHOOTER)).hand(0, card(VRIHEDD_DRAGOON), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(mine, 1, Row.MELEE);
        choose(mine, 3);
        assertEquals(Zone.RANGED, mine.zoneOf(3));
        assertEquals(List.of(Zone.RANGED, 0), List.of(mine.zoneOf(0), mine.sideOf(0)), "the opposite row");
        assertEquals(3, mine.power(3), "the Dragoon's 1 and Milva's 1");

        // p0: 0 milva (deck), 1 | p1: 2 dragoon, 3, 4 (5) melee
        var theirs = Given.state().deck(0, card(MILVA_SHARPSHOOTER)).hand(0, unit(1, 1))
                .hand(1, card(VRIHEDD_DRAGOON), unit(3, 1)).melee(1, unit(4, 5)).build();
        apply(theirs, new Pass());
        play(theirs, 2, Row.MELEE);
        choose(theirs, 4);
        assertEquals(Zone.DECK, theirs.zoneOf(0), "not during the opponent's turn");
    }

    @Test
    void milvaSharpshooterShufflesHerselfBackOnAKill() {
        // p0: 0 milva, 1 | p1: 2 (1) melee, 3 (5) melee, 4
        var state = Given.state().hand(0, card(MILVA_SHARPSHOOTER), unit(1, 1)).melee(1, unit(2, 1), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(canUseOrder(state, 0), "Zeal");
        order(state, 0);
        choose(state, 3);
        assertEquals(4, state.power(3));
        assertEquals(Zone.MELEE, state.zoneOf(0), "no kill");

        var kill = Given.state().hand(0, card(MILVA_SHARPSHOOTER), unit(1, 1)).melee(1, unit(2, 1), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(kill, 0, Row.MELEE);
        order(kill, 0);
        choose(kill, 2);
        assertEquals(Zone.GRAVEYARD, kill.zoneOf(2));
        assertEquals(Zone.DECK, kill.zoneOf(0), "Deathblow: back into the deck");
    }

    @Test
    void schirruDestroysEveryOtherUnitOfHisPower() {
        // p0: 0 schirru, 1, 2 (3) melee | p1: 3 (3) melee, 4 (5) melee, 5
        var state = Given.state().hand(0, card(SCHIRRU), unit(1, 1)).melee(0, unit(2, 3)).melee(1, unit(3, 3), unit(4, 5))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        assertTrue(canUseOrder(state, 0), "Zeal");
        order(state, 0);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.GRAVEYARD), List.of(state.zoneOf(2), state.zoneOf(3)), "both sides");
        assertEquals(Zone.MELEE, state.zoneOf(4));
        assertEquals(Zone.RANGED, state.zoneOf(0), "not himself");
    }

    @Test
    void saskiaCommanderSummonsAMissingPrimaryCategoryWithTenInTheDeckAndRepeatsOnHerTimer() {
        // p0: 0 commander, 1 (A) melee, 2 (B) … 10 (J) deck, 11, 12, 13, 14 | p1: 15, 16, 17 (5) melee
        var given = Given.state().hand(0, card(SASKIA_COMMANDER)).melee(0, scoiatael(901, "A"));
        for (int i = 2; i <= 10; i++) {
            given.deck(0, scoiatael(900 + i, String.valueOf((char) ('A' + i - 1))));
        }
        given.hand(0, unit(11, 1), unit(12, 1), unit(13, 1), unit(14, 1)).hand(1, unit(15, 1), unit(16, 1)).melee(1, unit(17, 5));
        var state = given.build();
        play(state, 0, Row.RANGED);
        assertTrue(state.hasStatus(0, Status.IMMUNITY));
        var summoned = IntStream.rangeClosed(2, 10).filter(id -> state.zoneOf(id) == Zone.RANGED).boxed().toList();
        assertEquals(1, summoned.size(), "one bronze unit of a category not on the board");
        assertEquals(2, state.timer(0), "Timer 3, one turn of hers over");
        apply(state, new Pass());
        play(state, 11, Row.MELEE);
        assertEquals(1, state.timer(0));
        play(state, 12, Row.MELEE);
        assertEquals(2, IntStream.rangeClosed(2, 10).filter(id -> state.zoneOf(id) == Zone.RANGED).count(), "Timer 3: again");
        assertEquals(3, state.timer(0), "and reset");
        play(state, 13, Row.MELEE);
        assertEquals(2, state.timer(0));

        // p0: 0 commander, 1 defender (deck), 2 | p1: 3
        var few = Given.state().hand(0, card(SASKIA_COMMANDER)).deck(0, card(MAHAKAM_DEFENDER)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(few, 0, Row.RANGED);
        assertEquals(Zone.DECK, few.zoneOf(1), "fewer than 10 primary categories");
    }
}
