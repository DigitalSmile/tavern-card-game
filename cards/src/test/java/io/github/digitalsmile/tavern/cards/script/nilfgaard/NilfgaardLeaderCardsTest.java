package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.leader;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.BUHURT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.COLLAR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.VINCENT_VAN_MOORLEHEM;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.LYRIAN_SCYTHEMAN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.STOCKPILE;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NilfgaardLeaderCards] (leader abilities, ADR 0020). `Given` gives leader abilities no charges; each test
/// sets them. Ids: player 0's cards, player 1's cards, then player 0's leader ability and stratagem, then player 1's.
@Tag("data")
class NilfgaardLeaderCardsTest {

    @Test
    void tacticalDecisionPlaysMorvranWhoDrawsThreeAndReturnsThreeToTheTop() {
        // p0: 0 hand, deck 1, 2, 3, 4 (top) | p1: 5; leader 6
        var state = Given.state().leader(0, card(TACTICAL_DECISION)).hand(0, unit(0, 1))
                .deck(0, unit(1, 1), unit(2, 2), unit(3, 3), unit(4, 4)).hand(1, unit(5, 1)).build();
        state.setCharges(state.leaderInstance(0), 1);
        leader(state);
        choose(state, Row.MELEE.ordinal());
        int morvran = state.cardAt(0, Zone.MELEE, 0);
        assertEquals(MORVRAN_VOORHIS, state.def(morvran).id());
        assertEquals(List.of(0, 4, 3, 2), options(state));
        choose(state, 0);
        choose(state, 4);
        choose(state, 3);
        assertEquals(List.of(2), List.of(state.cardAt(0, Zone.HAND, 0)));
        assertEquals(3, state.cardAt(0, Zone.DECK, state.zoneSize(0, Zone.DECK) - 1), "the last one returned is on top");
        assertTrue(state.hasStatus(morvran, Status.DOOMED));
    }

    @Test
    void toussaintoisHospitalityPlaysBuhurtAndAnswersEnemyBoostsDuringTheTurn() {
        // p0: 0 (1) melee, 1 | p1: 2 (1) melee, 3; leader 4
        var state = Given.state().leader(0, card(TOUSSAINTOIS_HOSPITALITY)).melee(0, unit(0, 1)).hand(0, unit(1, 1))
                .melee(1, unit(2, 1)).hand(1, unit(3, 1)).build();
        state.setCharges(state.leaderInstance(0), 1);
        leader(state);
        choose(state, 2);
        assertEquals(4, state.power(2));
        assertEquals(2, state.power(0), "an enemy unit was boosted: a random ally +1");
        choose(state, 0);
        assertEquals(11, state.power(0));
    }

    @Test
    void enslaveSeizesUpToThreePowerRaisedByEveryFourTactics() {
        // p0: 0 | p1: 1 (3) melee, 2 (4) melee, 3; leader 4
        var state = Given.state().leader(0, card(ENSLAVE)).hand(0, unit(0, 1))
                .melee(1, unit(1, 3), unit(2, 4)).hand(1, unit(3, 1)).build();
        state.setCharges(state.leaderInstance(0), 1);
        leader(state);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(0, state.sideOf(1));
        assertTrue(state.hasStatus(1, Status.SPYING));

        var tactics = Given.state().leader(0, card(ENSLAVE)).hand(0, unit(0, 1))
                .deck(0, card(BUHURT), card(BUHURT), card(BUHURT), card(BUHURT))
                .melee(1, unit(5, 3), unit(6, 4)).hand(1, unit(7, 1)).build();
        tactics.setCharges(tactics.leaderInstance(0), 1);
        leader(tactics);
        assertEquals(List.of(5, 6), options(tactics), "4 Tactics: up to 4 power");
    }

    @Test
    void doubleCrossCreatesAndPlaysACardFromTheOpponentsHand() {
        // p0: 0 | p1: 1 scytheman, 2; leader 3
        var state = Given.state().leader(0, card(DOUBLE_CROSS)).hand(0, unit(0, 1))
                .hand(1, card(LYRIAN_SCYTHEMAN), unit(2, 7)).build();
        state.setCharges(state.leaderInstance(0), 1);
        leader(state);
        var offers = options(state);
        assertEquals(2, offers.size());
        assertTrue(offers.contains(LYRIAN_SCYTHEMAN));
        choose(state, LYRIAN_SCYTHEMAN);
        choose(state, Row.MELEE.ordinal());
        assertEquals(LYRIAN_SCYTHEMAN, state.def(state.cardAt(0, Zone.MELEE, 0)).id());
        assertEquals(2, state.zoneSize(1, Zone.HAND), "the opponent keeps the card");
    }

    @Test
    void imposterLocksCopiesAndBoostsByTheStatusesOnTheLockedRow() {
        // p0: 0 | p1: 1 (5), 2 (3, Poison), 3 (2) melee, 4; leader 5
        var state = Given.state().leader(0, card(IMPOSTER)).hand(0, unit(0, 1))
                .melee(1, unit(1, 5), unit(2, 3), unit(3, 2)).hand(1, unit(4, 1)).build();
        state.addStatus(2, Status.POISON);
        state.setCharges(state.leaderInstance(0), 1);
        leader(state);
        choose(state, 1);
        assertTrue(state.hasStatus(1, Status.LOCK));
        int copy = state.cardAt(0, Zone.MELEE, 0);
        assertEquals(1, state.def(copy).id());
        assertEquals(7, state.power(copy), "base 5, boosted by 2: the Locked and the Poisoned unit");
    }

    @Test
    void imposterBoostsPlayedAristocratsWhileTheOpponentHasFourStatuses() {
        // p0: 0 vincent | p1: 1 lock+shield, 2 poison+bleeding, 3 (melee), 4; leader 5
        var state = Given.state().leader(0, card(IMPOSTER)).hand(0, card(VINCENT_VAN_MOORLEHEM))
                .melee(1, unit(1, 5), unit(2, 5), unit(3, 5)).hand(1, unit(4, 1)).build();
        state.addStatus(1, Status.LOCK);
        state.addStatus(1, Status.SHIELD);
        state.addStatus(2, Status.POISON);
        var three = state.copy();
        state.setVitality(2, -2);
        play(state, 0, Row.MELEE);
        assertEquals(5, state.power(0), "4 base + 1: Lock, Shield, Poison and Bleeding");
        play(three, 0, Row.MELEE);
        assertEquals(4, three.power(0), "three statuses");
    }

    @Test
    void damienResetsTheLeaderAbilityFromTheMeleeRow() {
        // p0: 0 damien (melee), 1 | p1: 2; leader 3
        var state = Given.state().leader(0, card(IMPRISONMENT)).melee(0, card(DAMIEN_DE_LA_TOUR)).hand(0, unit(1, 1))
                .hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(2, state.charges(state.leaderInstance(0)), "Imprisonment's two charges");
    }

    @Test
    void annaHenriettaTakesABaseCopyOfTheOpponentsLeaderAbility() {
        // p0: 0 anna, 1 anna, 2 | p1: 3; leaders 4 and 6
        var state = Given.state().leader(0, card(TACTICAL_DECISION)).leader(1, card(STOCKPILE))
                .hand(0, card(ANNA_HENRIETTA), card(ANNA_HENRIETTA), unit(2, 1)).hand(1, unit(3, 1)).build();
        int leader = state.leaderInstance(0);
        var melee = state.copy();
        play(melee, 0, Row.MELEE);
        assertEquals(TACTICAL_DECISION, melee.def(leader).id(), "Deploy (Ranged) only");
        play(state, 0, Row.RANGED);
        assertEquals(STOCKPILE, state.def(leader).id());
        assertEquals(3, state.charges(leader));
        assertEquals(0, state.charges(state.leaderInstance(1)), "the opponent's own stays as it was");
    }

    @Test
    void affanFollowsTheLastLeaderChargeAndIsPlayedWithZealNextToFourFlankingUnits() {
        // p0: deck 0 affan, 1 | p1: 2; leader 3
        var state = Given.state().leader(0, card(IMPRISONMENT)).deck(0, card(AFFAN_HILLERGRAND)).hand(0, unit(1, 1))
                .hand(1, unit(2, 1)).build();
        state.setCharges(state.leaderInstance(0), 1);
        leader(state);
        assertTrue(state.zoneOf(0).isRow(), "summoned to a random allied row");

        // p0: deck 0 affan, 1-4 ducal guards (melee), 5 | p1: 6; leader 7
        var flanking = Given.state().leader(0, card(IMPRISONMENT)).deck(0, card(AFFAN_HILLERGRAND))
                .melee(0, card(DUCAL_GUARD), card(DUCAL_GUARD), card(DUCAL_GUARD), card(DUCAL_GUARD))
                .hand(0, unit(5, 1)).hand(1, unit(6, 1)).build();
        flanking.setCharges(flanking.leaderInstance(0), 1);
        leader(flanking);
        assertEquals(List.of(Row.MELEE.ordinal(), Row.RANGED.ordinal()), options(flanking), "played: a placement");
        choose(flanking, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, flanking.zoneOf(0));
        assertTrue(flanking.hasStatus(0, Status.ZEAL));
    }

    @Test
    void affanBoostsAlliedSoldiersWithArmor() {
        // p0: 0 affan (4, 1 armor), 1 ducal guard (melee), 2 | p1: 3
        var state = Given.state().melee(0, card(AFFAN_HILLERGRAND), card(DUCAL_GUARD)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setArmor(0, 1);
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(5, 5), List.of(state.power(0), state.power(1)), "Ducal Guard has no armor");
    }

    @Test
    void ducalGuardGrowsAtTheEndOfATurnWithTheLeaderAbilityUsed() {
        // p0: 0 guard (melee), 1, 2 | p1: 3, 4; leader 5
        var state = Given.state().leader(0, card(IMPRISONMENT)).melee(0, card(DUCAL_GUARD)).hand(0, unit(1, 1), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.setCharges(state.leaderInstance(0), 1);
        leader(state);
        assertTrue(state.leaderUsedThisTurn(0));
        play(state, 1, Row.RANGED);
        assertEquals(6, state.power(0));
        play(state, 3, Row.MELEE);
        play(state, 2, Row.RANGED);
        assertEquals(6, state.power(0), "no leader ability this turn");
    }

    @Test
    void imprisonmentAndCollarLockAndDamage() {
        // p0: 0 collar (melee), 1 | p1: 2 (9), 3 (9) board, 4 | leader p0 imprisonment
        var state = Given.state().leader(0, card(IMPRISONMENT)).melee(0, card(COLLAR)).hand(0, unit(1, 1))
                .melee(1, unit(2, 9), unit(3, 9)).hand(1, unit(4, 1)).build();
        state.setCharges(state.leaderInstance(0), 2);
        state.setCharges(0, 1);
        leader(state);
        choose(state, 2);
        order(state, 0);
        choose(state, 3);
        assertEquals(List.of(6, 6), List.of(state.power(2), state.power(3)));
        assertTrue(state.hasStatus(2, Status.LOCK) && state.hasStatus(3, Status.LOCK));
    }
}
