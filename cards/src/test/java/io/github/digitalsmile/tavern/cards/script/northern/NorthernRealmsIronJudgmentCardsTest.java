package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.powers;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.DANCING_STAR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.IRON_FALCON_KNIFE_JUGGLER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BALLISTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.SIEGE_TOWER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMerchantsOfOfirCards.SIEGE_LADDER;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NorthernRealmsIronJudgmentCards] (the Iron Judgment set, ADR 0028). Ids: player 0's cards in the order
/// added, then player 1's; created cards follow.
@Tag("data")
class NorthernRealmsIronJudgmentCardsTest {

    @Test
    void shaniBringsBackABronzeHumanDoomed() {
        // p0: 0 shani, 1, graveyard 2 commando, 3 ballista | p1: 4
        var state = Given.state().hand(0, card(SHANI), unit(1, 1)).graveyard(0, card(BLUE_STRIPES_COMMANDO), card(BALLISTA))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        order(state, 0);
        assertEquals(List.of(2), options(state), "bronze Humans only");
        choose(state, 2);
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertTrue(state.hasStatus(2, Status.DOOMED));
        assertEquals(7, state.cooldown(0));
    }

    @Test
    void trollololoArmsUpOnAlliedOrdersAndTurnsArmorIntoPower() {
        // p0: 0 troll melee, 1 juggler, 2 | p1: 3 (5) melee, 4
        var state = Given.state().melee(0, card(TROLLOLOLO)).hand(0, card(IRON_FALCON_KNIFE_JUGGLER), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        state.setArmor(0, 2);
        state.setCharges(0, 1);
        play(state, 1, Row.MELEE);
        order(state, 1);
        choose(state, 3);
        assertEquals(3, state.armor(0), "an allied Order");
        order(state, 0);
        assertEquals(0, state.armor(0));
        assertEquals(5 + 3, state.power(0));
    }

    @Test
    void donimirComesWithDefenderAndShield() {
        // p0: 0 donimir, 1 | p1: 2
        var state = Given.state().hand(0, card(DONIMIR_OF_TROY), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.DEFENDER));
        assertTrue(state.hasStatus(0, Status.SHIELD));
    }

    @Test
    void royalGuardsBoostAndArmorWhenInspired() {
        // p0: 0 (1) board, 1 guards, 2 | p1: 3
        var state = Given.state().melee(0, unit(1, 1)).hand(0, card(RADOVIDS_ROYAL_GUARDS), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        order(state, 1);
        choose(state, 0);
        assertEquals(List.of(3, 0), List.of(state.power(0), state.armor(0)), "not inspired: boost only");

        var inspired = Given.state().melee(0, unit(1, 1)).hand(0, card(RADOVIDS_ROYAL_GUARDS), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(inspired, 1, Row.MELEE);
        inspired.setPower(1, 9);
        order(inspired, 1);
        choose(inspired, 0);
        assertEquals(List.of(3, 2), List.of(inspired.power(0), inspired.armor(0)));
    }

    @Test
    void redanianEliteResetsWhenItLosesItsArmor() {
        // p0: 0 elite, 1 | p1: 2 dancing star, 3
        var state = Given.state().hand(0, card(REDANIAN_ELITE), unit(1, 1)).hand(1, card(DANCING_STAR), unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(7, state.power(0));
        special(state, 2);
        choose(state, 0);
        assertEquals(0, state.armor(0));
        assertEquals(1, state.power(0));
    }

    @Test
    void redanianArcherGainsAChargeAtTurnEndBehindArmor() {
        // p0: 0 archer (ranged, armor 2), 1 | p1: 2
        var state = Given.state().ranged(0, card(REDANIAN_ARCHER)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(1, state.charges(0));
    }

    @Test
    void redanianKnightGrowsBehindArmorAndChargesWhenExposed() {
        // p0: 0 knight (ranged, armor 2), 1 | p1: 2 (8) melee, 3 dancing star, 4
        var state = Given.state().ranged(0, card(REDANIAN_KNIGHT)).hand(0, unit(1, 1)).melee(1, unit(2, 8))
                .hand(1, card(DANCING_STAR), unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(3, state.power(0), "Barricade (Ranged)");
        special(state, 3);
        choose(state, 0);
        assertEquals(Zone.MELEE, state.zoneOf(0));
        assertEquals(2, state.power(0));
        assertEquals(6, state.power(2), "the highest-power enemy unit takes 2");
    }

    @Test
    void redanianKnightBoostsItsNeighboursAtEight() {
        // p0: 0 (1), 1 knight, 2 (1) melee, 3 | p1: 4
        var state = Given.state().melee(0, unit(1, 1), card(REDANIAN_KNIGHT), unit(2, 1)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setPower(1, 8);
        play(state, 3, Row.RANGED);
        assertEquals(List.of(2, 2), List.of(state.power(0), state.power(2)));
    }

    @Test
    void siegeTowerBoostsWithACrewAndGainsVitalityWithout() {
        // p0: 0 elite (Soldier), 1 tower, 2 elite (Soldier) melee, 3 | p1: 4
        var crewed = Given.state().melee(0, card(REDANIAN_ELITE), card(SIEGE_TOWER), card(REDANIAN_ELITE))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        crewed.setCharges(1, -1);
        order(crewed, 1);
        assertEquals(5, crewed.power(1));
        var alone = Given.state().melee(0, card(SIEGE_TOWER)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        alone.setCharges(0, -1);
        order(alone, 0);
        assertEquals(2, alone.vitality(0));
        assertFalse(canUseOrder(alone, 0), "Cooldown: 2");
    }

    @Test
    void siegeLadderMovesAnAllyAndBoostsItWithACrew() {
        // p0: 0 elite, 1 ladder, 2 elite (melee), 3 | p1: 4
        var state = Given.state().melee(0, card(REDANIAN_ELITE), card(SIEGE_LADDER), card(REDANIAN_ELITE))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(1, 1);
        order(state, 1);
        choose(state, 0);
        assertEquals(Zone.RANGED, state.zoneOf(0));
        assertEquals(3, state.power(0));
    }

    @Test
    void madChargeArmorsAndGivesKnightsVitality() {
        var state = Given.state().hand(0, card(MAD_CHARGE)).melee(0, card(KAEDWENI_KNIGHT)).hand(1, unit(2, 1)).build();
        int base = state.power(1);
        special(state, 0);
        choose(state, 1);
        assertEquals(base + 5 + 1, state.power(1), "Vitality ticked once at the end of the turn");
        assertEquals(2, state.armor(1));
    }

    @Test
    void philippaRainsFourThreeTwoOne() {
        var state = Given.state().hand(0, card(PHILIPPA_BLIND_FURY)).melee(1, unit(2, 20)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 1);
        assertEquals(10, state.power(1));
    }

    @Test
    void voymirBoostsAndArmorsEveryCopy() {
        var state = Given.state().hand(0, card(VOYMIR)).melee(0, card(REDANIAN_ELITE), card(REDANIAN_ELITE))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        assertEquals(List.of(2, 2), powers(state, 1, 2));
        assertEquals(List.of(4, 4), List.of(state.armor(1), state.armor(2)));
    }
}
