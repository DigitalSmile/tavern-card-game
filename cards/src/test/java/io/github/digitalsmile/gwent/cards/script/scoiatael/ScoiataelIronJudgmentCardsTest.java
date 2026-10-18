package io.github.digitalsmile.gwent.cards.script.scoiatael;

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

import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelBaseSetCards.MAHAKAM_GUARD;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelBaseSetCards.ZOLTAN_CHIVAY;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelIronJudgmentCards.*;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.ROWDY_DWARF;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.TEMPERING;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.WANDERING_TREANT;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael cards of the Iron Judgment set. Ids: player 0's cards in the order added, then
/// player 1's; created cards follow.
@Tag("data")
class ScoiataelIronJudgmentCardsTest {

    private static final int OWN_MELEE = new RowRef(0, Row.MELEE).code();
    private static final int OWN_RANGED = new RowRef(0, Row.RANGED).code();

    private static List<Integer> row(GameState state, int side, Row row) {
        return Arrays.stream(state.cards(side, row.zone())).boxed().toList();
    }

    private static List<Integer> cardIds(GameState state, List<Integer> ids) {
        return ids.stream().map(id -> state.def(id).id()).toList();
    }

    @Test
    void zoltanWarriorDamagesTwoEnemiesAndSpawnsARowdyDwarfForEachSurvivor() {
        // p0: 0 zoltan, 1 | p1: 2 (3) melee, 3 (10) melee, 4 (10) ranged, 5
        var state = Given.state().hand(0, card(ZOLTAN_WARRIOR), unit(1, 1)).melee(1, unit(2, 3), unit(3, 10))
                .ranged(1, unit(4, 10)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2, 3, 4), options(state));
        choose(state, 2);
        assertEquals(List.of(3, 4), options(state), "the second enemy");
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(7, state.power(3));
        var melee = row(state, 0, Row.MELEE);
        assertEquals(List.of(ZOLTAN_WARRIOR, ROWDY_DWARF), cardIds(state, melee), "one survivor, one Rowdy Dwarf");
    }

    @Test
    void zoltanWarriorWithArmorDamagesARandomEnemyAtTheEndOfTheTurn() {
        // p0: 0 zoltan melee, 1 | p1: 2 (5) melee, 3
        var armored = Given.state().melee(0, card(ZOLTAN_WARRIOR)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        armored.setArmor(0, 1);
        play(armored, 1, Row.RANGED);
        assertEquals(4, armored.power(2));

        var bare = Given.state().melee(0, card(ZOLTAN_WARRIOR)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        play(bare, 1, Row.RANGED);
        assertEquals(5, bare.power(2), "no Barricade without Armor");
    }

    @Test
    void percivalSchuttenbachHasHarmonyTwo() {
        // p0: 0 percival melee, 1 guard | p1: 2
        var state = Given.state().melee(0, card(PERCIVAL_SCHUTTENBACH)).hand(0, card(MAHAKAM_GUARD))
                .hand(1, unit(2, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(card(PERCIVAL_SCHUTTENBACH).power() + 2, state.power(0), "the first Dwarf");
    }

    @Test
    void munroBruysTransformsARowdyDwarfIntoABerserker() {
        // p0: 0 munro, 1 dwarf, 2 guard melee, 3 | p1: 4
        var state = Given.state().melee(0, card(MUNRO_BRUYS), card(ROWDY_DWARF), card(MAHAKAM_GUARD))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        assertEquals(List.of(1), options(state), "an allied Rowdy Dwarf");
        choose(state, 1);
        assertEquals(DWARF_BERSERKER, state.def(1).id());
        assertEquals(card(DWARF_BERSERKER).power(), state.power(1));
        assertEquals(2, state.cooldown(0), "Cooldown: 2");
    }

    @Test
    void munroBruysWithArmorHasCooldownOne() {
        // p0: 0 munro, 1 dwarf melee, 2 | p1: 3
        var state = Given.state().melee(0, card(MUNRO_BRUYS), card(ROWDY_DWARF)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, -1);
        state.setArmor(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(1, state.cooldown(0), "Barricade: Cooldown 1");
    }

    @Test
    void munroBruysHasZeal() {
        // p0: 0 munro, 1 | p1: 2, 3
        var state = Given.state().hand(0, card(MUNRO_BRUYS), unit(1, 1)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.ZEAL));
    }

    @Test
    void figgisMerluzzoIsADefenderThatMovesItselfOnce() {
        // p0: 0 figgis, 1 | p1: 2, 3
        var state = Given.state().hand(0, card(FIGGIS_MERLUZZO), unit(1, 1)).hand(1, unit(2, 1), unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.DEFENDER));
        play(state, 2, Row.MELEE);
        order(state, 0);
        assertEquals(Zone.RANGED, state.zoneOf(0));
        assertFalse(canUseOrder(state, 0), "a single use");
    }

    @Test
    void zoltansCompanySpawnsTwoRowdyDwarvesAndOneMorePerZoltan() {
        // p0: 0 company, 1 zoltan chivay, 2 | p1: 3
        var state = Given.state().hand(0, card(ZOLTANS_COMPANY), card(ZOLTAN_CHIVAY), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        special(state, 0);
        assertEquals(List.of(OWN_MELEE, OWN_RANGED), options(state));
        choose(state, OWN_RANGED);
        assertEquals(List.of(ROWDY_DWARF, ROWDY_DWARF, ROWDY_DWARF), cardIds(state, row(state, 0, Row.RANGED)));

        // p0: 0 company, 1 | p1: 2
        var alone = Given.state().hand(0, card(ZOLTANS_COMPANY), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(alone, 0);
        choose(alone, OWN_MELEE);
        assertEquals(2, alone.zoneSize(0, Zone.MELEE), "no Zoltan in the starting deck");
    }

    @Test
    void dwarvenChariotBoostsAndArmorsItselfOnMelee() {
        // p0: 0 chariot, 1 | p1: 2
        var state = Given.state().hand(0, card(DWARVEN_CHARIOT), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(card(DWARVEN_CHARIOT).power() + 4, state.power(0));
        assertEquals(card(DWARVEN_CHARIOT).armor() + 2, state.armor(0));
    }

    @Test
    void dwarvenChariotSpawnsTwoRowdyDwarvesOnMeleeFromRanged() {
        // p0: 0 chariot, 1 | p1: 2
        var state = Given.state().hand(0, card(DWARVEN_CHARIOT), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(ROWDY_DWARF, ROWDY_DWARF), cardIds(state, row(state, 0, Row.MELEE)));
        assertEquals(card(DWARVEN_CHARIOT).power(), state.power(0));
    }

    @Test
    void dwarvenChariotsOrderGivesOneArmorEveryOtherTurn() {
        // p0: 0 chariot, 1 (3) melee, 2 | p1: 3
        var state = Given.state().melee(0, card(DWARVEN_CHARIOT), unit(1, 3)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(1, state.armor(1));
        assertFalse(canUseOrder(state, 0), "Cooldown: 1");
    }

    @Test
    void minerBoostsAnAllyAndArmorsADwarf() {
        // p0: 0 miner, 1 guard, 2 (3) melee, 3 | p1: 4
        var state = Given.state().melee(0, card(MINER), card(MAHAKAM_GUARD), unit(2, 3)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(1, 2), options(state));
        choose(state, 1);
        assertEquals(card(MAHAKAM_GUARD).power() + 2, state.power(1));
        assertEquals(4, state.armor(1));

        var other = Given.state().melee(0, card(MINER), card(MAHAKAM_GUARD), unit(2, 3)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        other.setCharges(0, 1);
        order(other, 0);
        choose(other, 2);
        assertEquals(5, other.power(2));
        assertEquals(0, other.armor(2), "not a Dwarf");
    }

    @Test
    void dryadEnchantressArmorsFromMeleeAndGivesVitalityFromRanged() {
        // p0: 0 enchantress, 1, 2 (3) melee | p1: 3
        var melee = Given.state().hand(0, card(DRYAD_ENCHANTRESS), unit(1, 1)).melee(0, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(2), options(melee));
        choose(melee, 2);
        assertEquals(4, melee.armor(2));

        var ranged = Given.state().hand(0, card(DRYAD_ENCHANTRESS), unit(1, 1)).melee(0, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(ranged, 0, Row.RANGED);
        choose(ranged, 2);
        assertEquals(3, ranged.vitality(2), "Vitality (4), one tick at the end of the turn");
        assertEquals(4, ranged.power(2));
    }

    @Test
    void dryadEnchantressHasSymbiosis() {
        // p0: 0 enchantress melee, 1 tempering, 2 | p1: 3
        var state = Given.state().melee(0, card(DRYAD_ENCHANTRESS)).hand(0, card(TEMPERING), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        special(state, 1);
        choose(state, 0);
        int treant = state.instanceCount() - 1;
        assertEquals(WANDERING_TREANT, state.def(treant).id());
        assertEquals(1, state.power(treant), "one Symbiosis");
    }

    @Test
    void dwarfBerserkerWithArmorHitsItselfThenARandomEnemy() {
        // p0: 0 berserker melee, 1 | p1: 2 (5) melee, 3
        var state = Given.state().melee(0, card(DWARF_BERSERKER)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        state.setArmor(0, 3);
        play(state, 1, Row.RANGED);
        assertEquals(2, state.armor(0), "its own Armor takes the damage");
        assertEquals(card(DWARF_BERSERKER).power(), state.power(0));
        assertEquals(4, state.power(2));

        var bare = Given.state().melee(0, card(DWARF_BERSERKER)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        bare.setArmor(0, 0);
        play(bare, 1, Row.RANGED);
        assertEquals(5, bare.power(2), "no Barricade without Armor");
    }
}
