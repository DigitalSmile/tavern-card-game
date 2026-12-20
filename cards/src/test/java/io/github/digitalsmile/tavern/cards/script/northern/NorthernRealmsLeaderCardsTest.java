package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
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
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BALLISTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.LYRIAN_SCYTHEMAN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.CINTRIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMasterMirrorCards.VOLUNTEER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.STOCKPILE;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NorthernRealmsLeaderCards] (leader abilities, ADR 0020). `Given` gives leader abilities no charges; each
/// test sets them. Ids: player 0's cards, player 1's cards, then player 0's leader ability and stratagem, then player
/// 1's.
@Tag("data")
class NorthernRealmsLeaderCardsTest {

    @Test
    void mobilizationSpawnsACopyOfABronzeSoldierAndBoostsBoth() {
        // p0: 0 scytheman (melee), 1 vanilla (melee), 2 | p1: 3; leader 4
        var state = Given.state().leader(0, card(MOBILIZATION)).melee(0, card(LYRIAN_SCYTHEMAN), unit(1, 1))
                .hand(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        state.setCharges(state.leaderInstance(0), 1);
        leader(state);
        assertEquals(List.of(0), options(state), "bronze Soldiers only");
        choose(state, 0);
        int copy = state.cardAt(0, Zone.MELEE, 2);
        assertEquals(LYRIAN_SCYTHEMAN, state.def(copy).id());
        assertEquals(List.of(8, 8), List.of(state.power(0), state.power(copy)));
    }

    @Test
    void royalInspirationRefreshesWhenItTriggersAGraceAndBoostsLessEachTime() {
        // p0: 0 cintrian knight (3, Grace 6) melee, 1 | p1: 2; leader 3
        var state = Given.state().leader(0, card(ROYAL_INSPIRATION)).melee(0, card(CINTRIAN_KNIGHT)).hand(0, unit(1, 1))
                .hand(1, unit(2, 1)).build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 1);
        leader(state);
        choose(state, 0);
        assertEquals(10, state.power(0), "3 + 5, then Grace 6: +2");
        assertEquals(List.of(1, 1), List.of(state.charges(leader), state.counter(leader)), "refreshed");
        leader(state);
        choose(state, 0);
        assertEquals(14, state.power(0), "boost 4, no Grace");
        assertEquals(0, state.charges(leader));
    }

    @Test
    void pincerManeuverDrawsANonNeutralCardShufflesOneBackAndSpawnsAVolunteer() {
        // p0: 0 vanilla hand, deck 1 scytheman, 2 neutral | p1: 3; leader 4
        var state = Given.state().leader(0, card(PINCER_MANEUVER)).hand(0, unit(0, 1))
                .deck(0, card(LYRIAN_SCYTHEMAN), unit(2, 1, Faction.NEUTRAL, CardColor.BRONZE, 4))
                .hand(1, unit(3, 1)).build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 2);
        leader(state);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(Zone.HAND, state.zoneOf(1));
        assertEquals(List.of(0, 1), options(state));
        choose(state, 0);
        assertEquals(Zone.DECK, state.zoneOf(0));
        assertEquals(VOLUNTEER, state.def(state.cardAt(0, Zone.MELEE, 0)).id());
        assertEquals(1, state.charges(leader));
    }

    @Test
    void uprisingPlaysALyrianScythemanOnceItsChargesAreUsedUpOncePerGame() {
        // p0: 0 vanilla (melee), 1 | p1: 2; leader 3
        var state = Given.state().leader(0, card(UPRISING)).melee(0, unit(0, 1)).hand(0, unit(1, 1))
                .hand(1, unit(2, 1)).build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 2);
        leader(state);
        choose(state, 0);
        assertEquals(2, state.power(0));
        assertEquals(1, state.zoneSize(0, Zone.MELEE), "a charge is left");
        leader(state);
        choose(state, 0);
        choose(state, Row.RANGED.ordinal());
        assertEquals(LYRIAN_SCYTHEMAN, state.def(state.cardAt(0, Zone.RANGED, 0)).id());
        state.setCharges(leader, 1);
        leader(state);
        choose(state, 0);
        assertEquals(1, state.zoneSize(0, Zone.RANGED), "once per game");
    }

    @Test
    void kingRadovidGivesAChargeToALeaderAbilityWithMoreThanOneCharge() {
        // p0: 0 radovid hand, 1 radovid (melee), 2 | p1: 3; leader 4
        var state = Given.state().leader(0, card(STOCKPILE)).hand(0, card(KING_RADOVID_V)).melee(0, card(KING_RADOVID_V))
                .hand(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 1);
        state.setCharges(1, 1);
        play(state, 0, Row.MELEE);
        assertEquals(2, state.charges(leader));
        order(state, 1);
        assertEquals(3, state.charges(leader));

        var once = Given.state().leader(0, card(MOBILIZATION)).hand(0, card(KING_RADOVID_V), unit(1, 1))
                .hand(1, unit(2, 1)).build();
        once.setCharges(once.leaderInstance(0), 1);
        play(once, 0, Row.MELEE);
        assertEquals(1, once.charges(once.leaderInstance(0)), "Mobilization has a single use");
    }

    @Test
    void radovidJudgmentFollowsTheLastLeaderChargeWithDevotionAndDamagesByTheUses() {
        // p0: deck 0 radovid, 1 scytheman, 2 scytheman hand | p1: 3; leader 4
        var state = Given.state().leader(0, card(STOCKPILE)).deck(0, card(RADOVID_JUDGMENT), card(LYRIAN_SCYTHEMAN))
                .hand(0, card(LYRIAN_SCYTHEMAN)).hand(1, unit(3, 1)).build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 2);
        var early = state.copy();
        leader(early);
        assertEquals(Zone.DECK, early.zoneOf(0), "a charge is left");
        state.setCharges(leader, 1);
        leader(state);
        assertEquals(Zone.MELEE, state.zoneOf(0));
        choose(state, new RowRef(0, Row.RANGED).code());

        var neutral = Given.state().leader(0, card(STOCKPILE)).deck(0, card(RADOVID_JUDGMENT))
                .hand(0, unit(1, 1, Faction.NEUTRAL, CardColor.BRONZE, 4)).hand(1, unit(2, 1)).build();
        neutral.setCharges(neutral.leaderInstance(0), 1);
        leader(neutral);
        assertEquals(Zone.DECK, neutral.zoneOf(0), "no Devotion");
    }

    @Test
    void radovidJudgmentDamagesByTheLeaderUsesOfTheGame() {
        // p0: 0 radovid (melee), 1 | p1: 2 (9) melee, 3
        var state = Given.state().melee(0, card(RADOVID_JUDGMENT)).hand(0, unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.recordLeaderUse(0);
        state.recordLeaderUse(0);
        state.recordLeaderUse(1);
        order(state, 0);
        choose(state, 2);
        assertEquals(7, state.power(2));
        assertEquals(2, state.leaderUses(0));
    }

    @Test
    void shieldwallAndInspiredZealLeaders() {
        var state = Given.state().leader(0, card(SHIELDWALL)).melee(0, card(BALLISTA)).hand(0, unit(1, 1))
                .hand(1, unit(2, 1)).build();
        state.setCharges(state.leaderInstance(0), 3);
        leader(state);
        choose(state, 0);
        assertEquals(6, state.power(0));
        assertTrue(state.hasStatus(0, Status.SHIELD));
        assertEquals(2, state.charges(state.leaderInstance(0)));

        var zeal = Given.state().leader(0, card(INSPIRED_ZEAL)).melee(0, card(BALLISTA)).hand(0, unit(1, 1))
                .hand(1, unit(2, 1)).build();
        zeal.setCharges(zeal.leaderInstance(0), 3);
        leader(zeal);
        choose(zeal, 0);
        assertTrue(zeal.hasStatus(0, Status.ZEAL), "Ballista is not Neutral");
    }
}
