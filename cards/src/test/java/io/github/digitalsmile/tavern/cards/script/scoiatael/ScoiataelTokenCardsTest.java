package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.REGISTRY;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.BRAENN;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.MAHAKAM_GUARD;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.SASKIA;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.DOL_BLATHANNA_ARCHER;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.WAYLAY;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelCrimsonCurseCards.DRYAD_FLEDGLING;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.VRIHEDD_BRIGADE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.BROKILON_SENTINEL;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.CARGO;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.DANA_MEADBH_CARETAKER;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.DRYADS_CARESS;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.FROG;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.LAKE_GUARDIAN_DAWN_ASPECT;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.LOC_FEAINN_CONVERGENCE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.ROWDY_DWARF;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.SABER_TOOTH_TIGER_STEALTH;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.TEMPERING;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.WANDERING_TREANT;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.YOUNG_DRYAD;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelWayOfTheWitcherCards.SABER_TOOTH_TIGER;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael tokens and the cards of later sets the base set Spawns and plays. Ids: player 0's
/// cards in the order added, then player 1's; created cards follow.
@Tag("data")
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

    @Test
    void lakeGuardianDawnAspectIsDoomed() {
        assertTrue(Status.DOOMED.in(REGISTRY.find(LAKE_GUARDIAN_DAWN_ASPECT).orElseThrow().statuses()));
    }

    @Test
    void theFrogTriggersItsNeighboursVitalityAndHopsToTheOtherRow() {
        // p0: 0 (1) melee, 1 frog melee, 2, 3 | p1: 4, 5
        var state = Given.state().melee(0, unit(0, 1), card(FROG)).hand(0, unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        state.setVitality(0, 3);
        play(state, 2, Row.RANGED);
        assertEquals(List.of(1 + 2, 1), List.of(state.power(0), state.vitality(0)), "its own tick and the Frog's");
        assertTrue(Status.DOOMED.in(REGISTRY.find(FROG).orElseThrow().statuses()));
        play(state, 4, Row.MELEE);
        state.setCharges(1, 1);
        order(state, 1);
        assertEquals(Zone.RANGED, state.zoneOf(1));
    }

    @Test
    void locFeainnConvergenceCreatesABronzeUnitOfANewPrimaryCategory() {
        // p0: 0 convergence, 1 brigade melee, 2 mahakam guard melee, 3 | p1: 4
        var state = Given.state().hand(0, card(LOC_FEAINN_CONVERGENCE)).melee(0, card(VRIHEDD_BRIGADE), card(MAHAKAM_GUARD))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(Zone.BANISHED, state.zoneOf(0), "Doomed");
        var offers = options(state);
        assertFalse(offers.isEmpty());
        for (int id : offers) {
            var def = card(id);
            assertEquals(List.of(CardType.UNIT, CardColor.BRONZE, Faction.SCOIATAEL), List.of(def.type(), def.color(),
                    def.faction()), "card " + id);
            assertFalse(Set.of("Elf", "Dwarf").contains(def.categories().getFirst()), "card " + id);
        }
    }

    @Test
    void danaMeadbhCaretakerBoostsTheLowestOfEachCategoryAndEveryNewCategory() {
        // p0: 0 caretaker, 1 brigade (4) melee, 2 brigade (1) melee, 3 guard melee, 4 (1) melee, 5 dryad fledgling
        // 6 | p1: 7, 8
        var state = Given.state().hand(0, card(DANA_MEADBH_CARETAKER))
                .melee(0, card(VRIHEDD_BRIGADE), card(VRIHEDD_BRIGADE), card(MAHAKAM_GUARD), unit(4, 1))
                .hand(0, card(DRYAD_FLEDGLING), unit(6, 1)).hand(1, unit(7, 1), unit(8, 1)).build();
        state.setPower(2, 1);
        play(state, 0, Row.RANGED);
        assertEquals(List.of(card(VRIHEDD_BRIGADE).power(), 1 + 2, card(MAHAKAM_GUARD).power() + 2, 1),
                List.of(state.power(1), state.power(2), state.power(3), state.power(4)));
        assertTrue(state.hasStatus(0, Status.DOOMED));
        play(state, 7, Row.MELEE);
        play(state, 5, Row.RANGED);
        assertEquals(card(DRYAD_FLEDGLING).power() + 2, state.power(5), "a primary category you didn't control");
        assertEquals(card(DANA_MEADBH_CARETAKER).power() + 1, state.power(0), "Harmony");
    }

    @Test
    void cargoReplaysASoldierAndDoomsIt() {
        // p0: 0 cargo melee, 1 archer melee, 2 (1) melee, 3 | p1: 4 (9) melee, 5
        var state = Given.state().melee(0, card(CARGO), card(DOL_BLATHANNA_ARCHER), unit(2, 1)).hand(0, unit(3, 1))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(1), options(state), "a Soldier; not the unit without categories");
        choose(state, 1);
        choose(state, Row.MELEE.ordinal());
        choose(state, 4);
        assertEquals(9 - 3, state.power(4), "its Deploy again");
        assertTrue(state.hasStatus(1, Status.DOOMED));
        assertTrue(Status.DOOMED.in(REGISTRY.find(CARGO).orElseThrow().statuses()));
    }
}
