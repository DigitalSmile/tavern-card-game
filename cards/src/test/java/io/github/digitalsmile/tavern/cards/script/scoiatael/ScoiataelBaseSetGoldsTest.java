package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.instancesOf;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.powers;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.PETRIS_PHILTER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.WOLF_PACK;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_DRAGOON;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_VANGUARD;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.WAYLAY;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.DRYADS_CARESS;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.ROWDY_DWARF;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.TEMPERING;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.YOUNG_DRYAD;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael base set's gold units.
/// Ids: player 0's cards in the order added, then player 1's; created cards follow.
/// Vrihedd Dragoon stands in for "something moves a unit"; Pyrotechnician (4 power, 2 armor) for "an
/// allied unit with Armor"; Mahakam Defender for "a Dwarf".
@Tag("data")
class ScoiataelBaseSetGoldsTest {

    /// A bronze Scoia'tael unit of 4 power whose only category is `category`.
    private static CardDef scoiatael(int id, String category) {
        return new CardDef(id, Faction.SCOIATAEL, CardType.UNIT, CardColor.BRONZE, Rarity.COMMON, 4, 0, 4,
                List.of(category), Set.of(), 0, false, true);
    }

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
        assertEquals(2, instancesOf(state, ELVEN_DEADEYE).size());
        assertEquals(3, state.zoneSize(0, Zone.MELEE));

        // p0: 0 eleyas, 1 | p1: 2
        var alone = Given.state().hand(0, card(ELEYAS), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(alone, 0, Row.MELEE);
        assertEquals(List.of(), instancesOf(alone, ELVEN_DEADEYE), "nothing to destroy, nothing Spawned");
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
