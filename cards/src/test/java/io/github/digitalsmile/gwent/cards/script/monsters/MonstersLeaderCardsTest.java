package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.leader;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersBaseSetCards.ARACHAS_NEST;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersBaseSetCards.WILD_HUNT_HOUND;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersLeaderCards.ARACHAS_SWARM;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersLeaderCards.FORCE_OF_NATURE;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersLeaderCards.OVERWHELMING_HUNGER;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersLeaderCards.WHITE_FROST;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersStarterCards.HARPY_EGG;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.DRONE;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.EKIMMARA;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.HARPY;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.WOODLAND_SPIRIT;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters leader abilities of the base set (the expansion's slice 2). `Given` gives leader
/// abilities no charges; each test sets them. Ids: player 0's cards, player 1's cards, then the
/// leaders; a created card is the newest instance.
class MonstersLeaderCardsTest {

    @Test
    void whiteFrostMovesAnEnemyAndFreezesItsNewRow() {
        // p0: 0 | p1: 1 (5) melee, 2
        var state = Given.state().leader(0, card(WHITE_FROST)).hand(0, unit(0, 1)).melee(1, unit(1, 5)).hand(1, unit(2, 1))
                .build();
        state.setCharges(state.leaderInstance(0), 2);
        leader(state);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(Zone.RANGED, state.zoneOf(1));
        assertEquals(Optional.of(RowEffect.FROST), state.rowEffect(1, Row.RANGED));
        assertEquals(2, state.rowEffectTurns(1, Row.RANGED));
        assertTrue(state.rowEffect(1, Row.MELEE).isEmpty());
        assertEquals(1, state.charges(state.leaderInstance(0)));
    }

    @Test
    void whiteFrostBoostsWildHuntUnitsPlayedOppositeFrost() {
        // p0: 0 hound, 1 hound, 2 (1) | p1: 3
        var state = Given.state().leader(0, card(WHITE_FROST)).hand(0, card(WILD_HUNT_HOUND), card(WILD_HUNT_HOUND), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 2);
        play(state, 0, Row.MELEE);
        assertEquals(4 + 1 + 1, state.power(0), "Frost opposite and Dominance at the turn's end");
        play(state, 3, Row.MELEE);
        play(state, 1, Row.RANGED);
        assertEquals(4 + 1, state.power(1), "no Frost opposite the ranged row; Dominance");
    }

    @Test
    void arachasSwarmSpawnsADroneOnAChosenRowAndOneForEachOrganicCard() {
        // p0: 0 nest, 1 egg (3), 2 | p1: 3
        var state = Given.state().leader(0, card(ARACHAS_SWARM)).hand(0, card(ARACHAS_NEST), card(HARPY_EGG), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(state.leaderInstance(0), 5);
        leader(state);
        assertEquals(List.of(new RowRef(0, Row.MELEE).code(), new RowRef(0, Row.RANGED).code()), options(state));
        choose(state, new RowRef(0, Row.RANGED).code());
        int drone = state.instanceCount() - 1;
        assertEquals(DRONE, state.def(drone).id());
        assertEquals(Zone.RANGED, state.zoneOf(drone));
        assertEquals(4, state.charges(state.leaderInstance(0)));
        special(state, 0);
        choose(state, new RowRef(0, Row.MELEE).code());
        assertEquals(1 + 4 + 1, state.zoneSize(0, Zone.MELEE) + state.zoneSize(0, Zone.RANGED),
                "the Nest's 4 Drones and one for the Organic card");
        apply(state, new EndTurn());
        play(state, 3, Row.MELEE);
        int before = state.instanceCount();
        play(state, 1, Row.MELEE);
        assertEquals(before, state.instanceCount(), "the Harpy Egg is no Organic card");
    }

    @Test
    void forceOfNatureSpawnsAndPlaysTheWoodlandSpirit() {
        // p0: 0 | p1: 1
        var state = Given.state().leader(0, card(FORCE_OF_NATURE)).hand(0, unit(0, 1)).hand(1, unit(1, 1)).build();
        state.setCharges(state.leaderInstance(0), 1);
        leader(state);
        choose(state, new RowRef(0, Row.MELEE).code());
        int spirit = state.instanceCount() - 1;
        assertEquals(WOODLAND_SPIRIT, state.def(spirit).id());
        assertEquals(Zone.MELEE, state.zoneOf(spirit));
        assertEquals(9, state.power(spirit));
        assertTrue(state.hasStatus(spirit, Status.DOOMED));
    }

    @Test
    void overwhelmingHungerTradesAnAllyForAnEkimmaraOfItsPower() {
        // p0: 0 (6) ranged, 1 | p1: 2
        var state = Given.state().leader(0, card(OVERWHELMING_HUNGER)).ranged(0, unit(0, 6)).hand(0, unit(1, 1))
                .hand(1, unit(2, 1)).build();
        state.setPower(0, 7);
        state.setCharges(state.leaderInstance(0), 2);
        leader(state);
        assertEquals(List.of(0), options(state));
        choose(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        int ekimmara = state.instanceCount() - 1;
        assertEquals(EKIMMARA, state.def(ekimmara).id());
        assertEquals(Zone.RANGED, state.zoneOf(ekimmara));
        assertEquals(3 + 7, state.power(ekimmara));
        assertEquals(1, state.charges(state.leaderInstance(0)));
    }

    @Test
    void overwhelmingHungerFindsItsEkimmaraAfterADeathwishSpawn() {
        // p0: 0 egg (3) melee, 1 | p1: 2; the Harpy hatches first, the Ekimmara follows
        var state = Given.state().leader(0, card(OVERWHELMING_HUNGER)).melee(0, card(HARPY_EGG)).hand(0, unit(1, 1))
                .hand(1, unit(2, 1)).build();
        state.setCharges(state.leaderInstance(0), 2);
        leader(state);
        choose(state, 0);
        int harpy = state.instanceCount() - 2;
        int ekimmara = state.instanceCount() - 1;
        assertEquals(List.of(HARPY, EKIMMARA), List.of(state.def(harpy).id(), state.def(ekimmara).id()));
        assertEquals(3 + 3, state.power(ekimmara));
        assertEquals(6, state.power(harpy));
    }
}
