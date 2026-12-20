package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.leader;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.DIMUN_PIRATE;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.WHALE_HARPOONER;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeLeaderCards.*;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.AN_CRAITE_WARRIOR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.MARDROEME;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.ARNJOLF_THE_PATRICIDE;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.BEAR_ABOMINATION;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.DEAFENING_SIREN;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.special;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Skellige leader abilities of the base set. Ids: player 0's cards in the order added, then
/// player 1's, then the leaders; created cards follow.
@Tag("data")
class SkelligeLeaderCardsTest {

    @Test
    void battleTrancePlaysAMardroemeAndHealsARandomWoundedAllyPerAlchemyCard() {
        // p0: 0 (5) melee, 1 | p1: 2 (5) melee, 3
        var given = Given.state().leader(0, card(BATTLE_TRANCE)).melee(0, unit(0, 5)).hand(0, unit(1, 1))
                .melee(1, unit(2, 5)).hand(1, unit(3, 1));
        var state = given.build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 1);
        state.setPower(0, 3);
        leader(state);
        int mardroeme = state.instanceCount() - 1;
        assertEquals(MARDROEME, state.def(mardroeme).id());
        assertEquals(List.of(0, 2), options(state), "Mardroeme asks for a unit");
        choose(state, 2);
        assertEquals(11, state.power(2), "damaged by 3, boosted by 9");
        assertEquals(4, state.power(0), "an Alchemy card: a random damaged ally healed by 1");
        assertEquals(0, state.charges(leader));

        var whole = given.build();
        whole.setCharges(whole.leaderInstance(0), 1);
        leader(whole);
        choose(whole, 2);
        assertEquals(5, whole.power(0), "nothing to heal");
    }

    @Test
    void onslaughtHitsForThreeAndArmorsThePiratesAndShipsInHandWhenAnEnemyBecomesDamaged() {
        // p0: 0 pirate, 1 ship, 2 | p1: 3 (5) melee, 4
        var given = Given.state().leader(0, card(ONSLAUGHT)).hand(0, card(DIMUN_PIRATE), card(WHALE_HARPOONER), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1));
        var state = given.build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 2);
        leader(state);
        choose(state, 3);
        assertEquals(2, state.power(3));
        assertEquals(List.of(1, 1, 0), List.of(state.armor(0), state.armor(1), state.armor(2)), "Pirates and Ships");
        assertEquals(1, state.charges(leader));
        leader(state);
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(1, state.armor(0), "already damaged: no second armor");

        var boosted = given.build();
        boosted.setCharges(boosted.leaderInstance(0), 2);
        boosted.setPower(3, 8);
        leader(boosted);
        choose(boosted, 3);
        assertEquals(5, boosted.power(3));
        assertEquals(0, boosted.armor(0), "a boost taken away is no damage");
    }

    @Test
    void rageOfTheSeaRainsOnAnEnemyRowAndSpawnsADoomedSirenOpposite() {
        // p0: 0 | p1: 1 (5) melee, 2; the Siren follows the leaders
        var state = Given.state().leader(0, card(RAGE_OF_THE_SEA)).hand(0, unit(0, 1)).melee(1, unit(1, 5))
                .hand(1, unit(2, 1)).build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 2);
        leader(state);
        assertEquals(List.of(new RowRef(1, Row.MELEE).code(), new RowRef(1, Row.RANGED).code()), options(state));
        choose(state, new RowRef(1, Row.RANGED).code());
        assertEquals(Optional.of(RowEffect.RAIN), state.rowEffect(1, Row.RANGED));
        assertEquals(2, state.rowEffectTurns(1, Row.RANGED));
        int siren = state.instanceCount() - 1;
        assertEquals(DEAFENING_SIREN, state.def(siren).id());
        assertEquals(Zone.RANGED, state.zoneOf(siren), "the opposite row");
        assertEquals(0, state.sideOf(siren));
        assertTrue(state.hasStatus(siren, Status.DOOMED));
        assertEquals(1, state.charges(leader));
    }

    @Test
    void blazeOfGloryMillsANonNeutralUnitAndHitsByItsPower() {
        // p0: 0, deck 1 warrior, 2 (3, Northern), 3 special | p1: 4 (10) melee, 5
        var state = Given.state().leader(0, card(BLAZE_OF_GLORY)).hand(0, unit(0, 1))
                .deck(0, card(AN_CRAITE_WARRIOR), unit(2, 3), special(3)).melee(1, unit(4, 10)).hand(1, unit(5, 1)).build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 1);
        leader(state);
        assertEquals(List.of(1, 2), options(state), "non-Neutral units of the deck");
        choose(state, 1);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
        assertEquals(List.of(4), options(state));
        choose(state, 4);
        assertEquals(6, state.power(4), "An Craite Warrior's 4 power");
    }

    @Test
    void ursineRitualWoundsAnAllyAndSpawnsABearWithItsLastCharge() {
        // p0: 0 (5) melee, 1 | p1: 2; the Bear follows the leaders
        var given = Given.state().leader(0, card(URSINE_RITUAL)).melee(0, unit(0, 5)).hand(0, unit(1, 1))
                .hand(1, unit(2, 1));
        var state = given.build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 2);
        int before = state.instanceCount();
        leader(state);
        assertEquals(List.of(0), options(state));
        choose(state, 0);
        assertEquals(4, state.power(0));
        assertEquals(before, state.instanceCount(), "charges left: no Bear");

        var last = given.build();
        last.setCharges(last.leaderInstance(0), 1);
        leader(last);
        choose(last, 0);
        int bear = last.instanceCount() - 1;
        assertEquals(BEAR_ABOMINATION, last.def(bear).id(), "all Charges used up");
        assertEquals(0, last.sideOf(bear));
    }

    @Test
    void patricidalFurySpawnsAWoundedSirenOnAnEnemyRowThenPlaysArnjolf() {
        // p0: 0 | p1: 1 (5) melee, 2; the Sirens and Arnjolf follow the leaders
        var given = Given.state().leader(0, card(PATRICIDAL_FURY)).hand(0, unit(0, 1)).melee(1, unit(1, 5))
                .hand(1, unit(2, 1));
        var state = given.build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 3);
        leader(state);
        assertEquals(List.of(new RowRef(1, Row.MELEE).code(), new RowRef(1, Row.RANGED).code()), options(state));
        choose(state, new RowRef(1, Row.RANGED).code());
        int siren = state.instanceCount() - 1;
        assertEquals(DEAFENING_SIREN, state.def(siren).id());
        assertEquals(1, state.sideOf(siren), "on the enemy row");
        assertEquals(Zone.RANGED, state.zoneOf(siren));
        assertEquals(1, state.power(siren), "damaged by 1");
        assertEquals(2, state.charges(leader));

        var last = given.build();
        last.setCharges(last.leaderInstance(0), 1);
        leader(last);
        choose(last, new RowRef(1, Row.MELEE).code());
        int arnjolf = last.instanceCount() - 1;
        choose(last, new RowRef(0, Row.MELEE).code());
        assertEquals(ARNJOLF_THE_PATRICIDE, last.def(arnjolf).id(), "Spawned and played once the Charges are used up");
        assertEquals(Zone.MELEE, last.zoneOf(arnjolf));
        int second = last.instanceCount() - 1;
        assertEquals(DEAFENING_SIREN, last.def(second).id(), "Arnjolf's Deploy");
        assertEquals(Zone.MELEE, last.zoneOf(second), "the opposite row");
        assertEquals(1, last.sideOf(second));
        assertEquals(1, last.power(second));
    }
}
