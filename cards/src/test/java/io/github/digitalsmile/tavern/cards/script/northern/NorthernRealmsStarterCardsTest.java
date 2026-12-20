package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.event.Event.TimerChanged;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.leader;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.FOLTESTS_PRIDE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.REINFORCED_BALLISTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.WINCH;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMasterMirrorCards.VOLUNTEER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Northern Realms cards of M2 batch 7 (the Siege Engineers starter deck and friends).
@Tag("data")
class NorthernRealmsStarterCardsTest {

    @Test
    void stockpileSpawnsAVolunteerAndShortensCooldownsOnThatRow() {
        // p0: 0 ballista (melee), 1 | p1: 2; leader instance 3
        var state = Given.state().leader(0, card(STOCKPILE)).melee(0, card(REINFORCED_BALLISTA)).hand(0, unit(1, 1))
                .hand(1, unit(2, 1)).build();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 3);
        state.setCooldown(0, 1);
        leader(state);
        assertEquals(List.of(new RowRef(0, Row.MELEE).code(), new RowRef(0, Row.RANGED).code()), options(state));
        choose(state, new RowRef(0, Row.MELEE).code());
        int volunteer = state.cardAt(0, Zone.MELEE, 1);
        assertEquals(VOLUNTEER, state.def(volunteer).id());
        assertEquals(0, state.cooldown(0));
        assertEquals(2, state.charges(leader));
    }

    @Test
    void blueStripesScoutPutsACopyOfABronzeAllyAtTheBottomOfTheDeck() {
        // p0: 0 scout, 1 knight (melee); deck 2 | p1: 3
        var state = Given.state().hand(0, card(BLUE_STRIPES_SCOUT)).melee(0, card(KAEDWENI_KNIGHT)).deck(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 1);
        assertEquals(2, state.zoneSize(0, Zone.DECK));
        assertEquals(KAEDWENI_KNIGHT, state.def(state.cardAt(0, Zone.DECK, 0)).id());
        var ranged = Given.state().hand(0, card(BLUE_STRIPES_SCOUT)).melee(0, card(KAEDWENI_KNIGHT)).hand(1, unit(2, 1))
                .build();
        play(ranged, 0, Row.RANGED);
        assertEquals(0, ranged.zoneSize(0, Zone.DECK), "Deploy (Melee) only");
    }

    @Test
    void siegeMasterJumpsFromTheHandNextToASiegeEngineThenDraws() {
        // p0: 0 siege master, 1 ballista (hand); deck 2 | p1: 3
        var state = Given.state().hand(0, card(SIEGE_MASTER), card(REINFORCED_BALLISTA)).deck(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.RANGED);
        assertEquals(List.of(0, 1), Arrays.stream(state.cards(0, Zone.RANGED)).boxed().toList());
        assertEquals(Zone.HAND, state.zoneOf(2));
    }

    @Test
    void siegeMasterOrderShortensACooldown() {
        var state = Given.state().melee(0, card(SIEGE_MASTER), card(REINFORCED_BALLISTA)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.setCharges(1, -1);
        state.setCooldown(1, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(0, state.cooldown(1));
    }

    @Test
    void temerianInfantryBoostsByTwicetheLeaderCharges() {
        var state = Given.state().leader(0, card(STOCKPILE)).melee(0, card(TEMERIAN_INFANTRY), unit(1, 1))
                .hand(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        state.setCharges(state.leaderInstance(0), 3);
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(7, state.power(1));
    }

    @Test
    void bombardmentSplitsFourDamagePlusOnePerSiegeEngine() {
        var state = Given.state().hand(0, card(BOMBARDMENT), unit(1, 1)).melee(0, card(REINFORCED_BALLISTA))
                .melee(1, unit(3, 20)).hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(15, state.power(3));
    }

    @Test
    void dandelionBoostsDeckUnitsAndTheTopUnitWhileInspired() {
        // p0: 0 dandelion (melee); deck 1, 2 (top); 3 | p1: 4
        var state = Given.state().melee(0, card(DANDELION)).deck(0, unit(1, 1), unit(2, 1)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        assertEquals(List.of(1, 2), options(state));
        choose(state, 1);
        assertEquals(3, state.power(1));
        state.setPower(0, 6);
        play(state, 3, Row.RANGED);
        assertEquals(2, state.power(2), "Inspired: the top unit grew at the end of the turn");
    }

    @Test
    void bloodyBaronResetsAndBleedsTheLostBoostWhenInspired() {
        var state = Given.state().melee(0, card(BLOODY_BARON)).hand(0, unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1))
                .build();
        state.setCharges(0, 1);
        state.setPower(0, 7);
        state.setPower(2, 7);
        order(state, 0);
        choose(state, 2);
        assertEquals(3, state.power(2));
        assertEquals(-4, state.vitality(2));
        var plain = Given.state().melee(0, card(BLOODY_BARON)).hand(0, unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        plain.setCharges(0, 1);
        plain.setPower(2, 7);
        order(plain, 0);
        choose(plain, 2);
        assertEquals(0, plain.vitality(2), "not Inspired: no Bleeding");
    }

    @Test
    void queenMeveCountsInspiredNeighboursAndGainsArmorWhenBoosted() {
        // p0: 0 meve (hand), 1 dandelion, 2 baron (melee) | p1: 3
        var state = Given.state().hand(0, card(QUEEN_MEVE)).melee(0, card(DANDELION), card(BLOODY_BARON))
                .hand(1, unit(3, 1)).build();
        var events = apply(state, new PlayCard(0, Row.MELEE, 1));
        assertTrue(events.contains(new TimerChanged(0, 3, 1)), "3 - 2 Inspired neighbours");
        // no order has charges, so the turn ended and the timer ran out
        assertEquals(List.of(7, 3, 3), List.of(state.power(0), state.armor(0), state.timer(0)),
                "the timer boosted everyone, Meve armored up, the timer restarted");
        assertEquals(6, state.power(1));
    }

    @Test
    void kingHenseltPlaysACrewUnitAndGrowsWhenANeighboursCooldownDrops() {
        // p0: 0 henselt; deck 1 pride; 2 | p1: 3
        var state = Given.state().hand(0, card(KING_HENSELT)).deck(0, card(FOLTESTS_PRIDE)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(1));
        // p0: 0 henselt, 1 pride (melee), 2 winch | p1: 3
        var winch = Given.state().melee(0, card(KING_HENSELT), card(FOLTESTS_PRIDE)).hand(0, card(WINCH))
                .hand(1, unit(3, 1)).build();
        winch.setCharges(1, -1);
        winch.setCooldown(1, 3);
        special(winch, 2);
        choose(winch, 1);
        assertEquals(6, winch.power(0), "3 + the 3 turns of cooldown taken off");
    }

    @Test
    void runewordCreatesAShieldedMage() {
        var state = Given.state().hand(0, card(RUNEWORD), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(state, 0);
        int offer = options(state).getFirst();
        choose(state, offer);
        choose(state, Row.RANGED.ordinal());
        int mage = state.cardAt(0, Zone.RANGED, 0);
        assertEquals(offer, state.def(mage).id());
        assertTrue(state.def(mage).categories().contains("Mage"));
        assertTrue(state.hasStatus(mage, Status.SHIELD));
    }

    @Test
    void smokeThemOutSpawnsTwoVolunteersBoostedWhenYouControlABoostedUnit() {
        var boosted = Given.state().hand(0, card(SMOKE_THEM_OUT), unit(1, 1)).melee(0, unit(2, 3)).hand(1, unit(3, 1))
                .build();
        boosted.setPower(2, 5);
        special(boosted, 0);
        choose(boosted, new RowRef(0, Row.RANGED).code());
        var volunteers = Arrays.stream(boosted.cards(0, Zone.RANGED)).boxed().toList();
        assertEquals(2, volunteers.size());
        assertEquals(List.of(3, 3), volunteers.stream().map(boosted::power).toList());
        var plain = Given.state().hand(0, card(SMOKE_THEM_OUT), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(plain, 0);
        choose(plain, new RowRef(0, Row.MELEE).code());
        assertEquals(List.of(2, 2), Arrays.stream(plain.cards(0, Zone.MELEE)).boxed().map(plain::power).toList());
        assertFalse(canUseOrder(plain, plain.cardAt(0, Zone.MELEE, 0)));
    }
}
