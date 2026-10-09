package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelBaseSetCards.BRAENN;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelBaseSetCards.MAHAKAM_GUARD;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelBaseSetCards.SASKIA;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.DOL_BLATHANNA_ARCHER;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelStarterCards.WAYLAY;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.BROKILON_SENTINEL;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.DRYADS_CARESS;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.ROWDY_DWARF;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.SABER_TOOTH_TIGER_STEALTH;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.TEMPERING;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.WANDERING_TREANT;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.YOUNG_DRYAD;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelWayOfTheWitcherCards.SABER_TOOTH_TIGER;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael tokens and the cards of later sets the base set Spawns and plays. Ids: player 0's
/// cards in the order added, then player 1's; created cards follow.
class ScoiataelTokenCardsTest {

    private static final int ENEMY_MELEE = new RowRef(1, Row.MELEE).code();

    @Test
    void elvenDeadeyeIsDoomed() {
        // p0: 0 waylay, 1 | p1: 2 (5) melee, 3 archer, 4; 5 the Deadeye
        var state = Given.state().hand(0, card(WAYLAY), unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, card(DOL_BLATHANNA_ARCHER), unit(4, 1)).build();
        special(state, 0);
        choose(state, 2);
        int deadeye = state.instanceCount() - 1;
        assertEquals(ELVEN_DEADEYE, state.def(deadeye).id());
        assertTrue(state.hasStatus(deadeye, Status.DOOMED));
        play(state, 3, Row.MELEE);
        choose(state, deadeye);
        assertEquals(Zone.BANISHED, state.zoneOf(deadeye), "destroyed: banished, not in the graveyard");
    }

    @Test
    void rowdyDwarfIsDoomedAndComesWithItsArmor() {
        // p0: 0 saskia, 1 | p1: 2; 3 the Rowdy Dwarf
        var state = Given.state().hand(0, card(SASKIA), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, ROWDY_DWARF);
        int dwarf = state.instanceCount() - 1;
        assertEquals(ROWDY_DWARF, state.def(dwarf).id());
        assertTrue(state.hasStatus(dwarf, Status.DOOMED));
        assertEquals(List.of(2, 1), List.of(state.power(dwarf), state.armor(dwarf)));
    }

    @Test
    void youngDryadIsDoomedAndSpawnsADoomedTreantForEachNatureCard() {
        // p0: 0 saskia, 1 frost, 2 | p1: 3 (5) melee, 4; 5 the Young Dryad, 6 the Treant
        var state = Given.state().hand(0, card(SASKIA), card(BITING_FROST), unit(2, 1)).melee(1, unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, YOUNG_DRYAD);
        int dryad = state.instanceCount() - 1;
        assertEquals(YOUNG_DRYAD, state.def(dryad).id());
        assertTrue(state.hasStatus(dryad, Status.DOOMED));
        apply(state, new Pass());
        special(state, 1);
        choose(state, ENEMY_MELEE);
        int treant = dryad + 1;
        assertEquals(treant + 1, state.instanceCount(), "one Treant");
        assertEquals(WANDERING_TREANT, state.def(treant).id());
        assertTrue(state.hasStatus(treant, Status.DOOMED));
        assertEquals(1, state.power(treant), "one Symbiosis: the Dryad");
        assertEquals(0, state.sideOf(treant));
        assertTrue(state.zoneOf(treant).isRow());
    }

    @Test
    void brokilonSentinelDamagesAndSummonsItsCopiesOnAKill() {
        // p0: 0 sentinel, 1; deck 2 sentinel, 3 sentinel | p1: 4 (2) melee, 5 (5) melee, 6
        var given = Given.state().hand(0, card(BROKILON_SENTINEL), unit(1, 1))
                .deck(0, card(BROKILON_SENTINEL), card(BROKILON_SENTINEL))
                .melee(1, unit(4, 2), unit(5, 5)).hand(1, unit(6, 1));
        var kill = given.build();
        play(kill, 0, Row.RANGED);
        assertEquals(List.of(4, 5), options(kill));
        choose(kill, 4);
        assertEquals(Zone.GRAVEYARD, kill.zoneOf(4));
        assertEquals(List.of(Zone.RANGED, Zone.RANGED), List.of(kill.zoneOf(2), kill.zoneOf(3)), "Deathblow: both copies");

        var survive = given.build();
        play(survive, 0, Row.RANGED);
        choose(survive, 5);
        assertEquals(3, survive.power(5));
        assertEquals(Zone.DECK, survive.zoneOf(2), "no kill, no Summon");
    }

    @Test
    void temperingBoostsAndArmorsADwarf() {
        // p0: 0 tempering, 1 guard melee, 2 (3) melee, 3 | p1: 4
        var given = Given.state().hand(0, card(TEMPERING)).melee(0, card(MAHAKAM_GUARD), unit(2, 3)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1));
        var dwarf = given.build();
        special(dwarf, 0);
        assertEquals(List.of(1, 2), options(dwarf), "an allied unit");
        choose(dwarf, 1);
        assertEquals(List.of(8, 2), List.of(dwarf.power(1), dwarf.armor(1)));

        var other = given.build();
        special(other, 0);
        choose(other, 2);
        assertEquals(List.of(8, 0), List.of(other.power(2), other.armor(2)), "not a Dwarf: no Armor");
    }

    @Test
    void dryadsCaressPurifiesBoostsAndWithADryadGivesVitality() {
        // p0: 0 caress, 1 (3) melee Locked, 2 braenn melee, 3 | p1: 4
        var withDryad = Given.state().hand(0, card(DRYADS_CARESS)).melee(0, unit(1, 3), card(BRAENN)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        withDryad.addStatus(1, Status.LOCK);
        special(withDryad, 0);
        choose(withDryad, 1);
        assertTrue(!withDryad.hasStatus(1, Status.LOCK));
        assertEquals(7, withDryad.power(1), "3, then Vitality ticked at the turn's end");
        assertEquals(2, withDryad.vitality(1));

        // p0: 0 caress, 1 (3) melee, 2 | p1: 3
        var alone = Given.state().hand(0, card(DRYADS_CARESS)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        special(alone, 0);
        choose(alone, 1);
        assertEquals(List.of(6, 0), List.of(alone.power(1), alone.vitality(1)), "no Dryad: no Vitality");
    }

    @Test
    void theOrderOfSaskiaIsTheOneHerSpawnGaveHer() {
        // p0: 0 saskia, 1 | p1: 2 (5) melee, 3; 4 the Deadeye
        var state = Given.state().hand(0, card(SASKIA), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, ELVEN_DEADEYE);
        apply(state, new Pass());
        order(state, 0);
        choose(state, 2);
        assertEquals(2, state.power(2), "Waylay");
        long deadeyes = IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == ELVEN_DEADEYE).count();
        assertEquals(2, deadeyes, "Saskia's and Waylay's");
    }

    @Test
    void saberToothTigerStealthPouncesOnLoneEnemiesAtTheStartOfTheTurnAndTurnsBackIntoTheTiger() {
        // p0: 0 stealth melee, 1, 2 | p1: 3 (5) melee, 4 (5) ranged, 5
        var state = Given.state().melee(0, card(SABER_TOOTH_TIGER_STEALTH)).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5)).ranged(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        play(state, 1, Row.RANGED);
        assertEquals(SABER_TOOTH_TIGER_STEALTH, state.def(0).id(), "not at the end of the turn");
        play(state, 5, Row.RANGED);
        assertEquals(3, state.power(3), "alone on its row");
        assertEquals(List.of(5, 1), List.of(state.power(4), state.power(5)), "two units on the ranged row");
        assertEquals(SABER_TOOTH_TIGER, state.def(0).id());
        assertEquals(Zone.MELEE, state.zoneOf(0));
    }
}
