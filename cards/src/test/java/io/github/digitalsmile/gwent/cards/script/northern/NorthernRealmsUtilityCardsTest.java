package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.LEO;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.REDANIAN_ELITE;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStandardCards.DETHMOLD;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStandardCards.MAD_CHARGE;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards.*;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Northern Realms cards of M2 batch 6 (cooldowns, Resupply, charges, Transform, deck plays).
/// Mad Charge is a Warfare special.
@Tag("data")
class NorthernRealmsUtilityCardsTest {

    @Test
    void winchBoostsAndCutsTheCooldown() {
        var state = Given.state().hand(0, card(WINCH)).melee(0, card(CARROBALLISTA)).hand(1, unit(2, 1)).build();
        state.setCharges(1, -1);
        state.setCooldown(1, 3);
        special(state, 0);
        choose(state, 1);
        assertEquals(List.of(10, 0), List.of(state.power(1), state.cooldown(1)));
    }

    @Test
    void siegeSupportCutsACooldownFromMeleeAndGivesZeal() {
        // p0: 0 support, 1 carroballista (melee), 2 | p1: 3, 4
        var state = Given.state().hand(0, card(SIEGE_SUPPORT)).melee(0, card(CARROBALLISTA)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.setCharges(1, -1);
        state.setCooldown(1, 2);
        play(state, 0, Row.MELEE);
        choose(state, 1);
        assertEquals(1, state.cooldown(1));
        play(state, 3, Row.MELEE);
        order(state, 0);
        choose(state, 1);
        assertTrue(state.hasStatus(1, Status.ZEAL));
    }

    @Test
    void resupplyCutsTheCooldownWhenAWarfareCardIsPlayed() {
        // p0: 0 reinforced ballista (melee), 1 mad charge | p1: 2
        var state = Given.state().melee(0, card(REINFORCED_BALLISTA)).hand(0, card(MAD_CHARGE)).hand(1, unit(2, 1))
                .build();
        state.setCharges(0, -1);
        state.setCooldown(0, 1);
        special(state, 1);
        choose(state, 0);
        assertEquals(0, state.cooldown(0));
    }

    @Test
    void carroballistaShootsFromTheRangedRowAndArmorsWithACrew() {
        // p0: 0 elite, 1 carroballista, 2 elite (ranged), 3 | p1: 4 (9) melee, 5
        var state = Given.state().ranged(0, card(REDANIAN_ELITE), card(CARROBALLISTA), card(REDANIAN_ELITE))
                .hand(0, unit(3, 1)).melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        state.setCharges(1, -1);
        order(state, 1);
        choose(state, 4);
        assertEquals(7, state.power(4));
        play(state, 3, Row.MELEE);
        assertEquals(1, state.armor(1));
    }

    @Test
    void kerackFrigateSpawnsVolunteers() {
        var state = Given.state().melee(0, card(KERACK_FRIGATE)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        assertEquals(VOLUNTEER, state.def(state.cardAt(0, Zone.MELEE, 1)).id());
        assertEquals(2, state.cooldown(0));
    }

    @Test
    void foltestsPrideSplashesAndKeepsAShortCooldownWithACrew() {
        // p0: 0 elite, 1 pride, 2 elite (melee), 3 | p1: 4 (3), 5 (5), 6 (3) melee, 7
        var state = Given.state().melee(0, card(REDANIAN_ELITE), card(FOLTESTS_PRIDE), card(REDANIAN_ELITE))
                .hand(0, unit(3, 1)).melee(1, unit(4, 3), unit(5, 5), unit(6, 3)).hand(1, unit(7, 1)).build();
        state.setCharges(1, -1);
        order(state, 1);
        choose(state, 5);
        assertEquals(List.of(2, 3, 2), List.of(state.power(4), state.power(5), state.power(6)));
        assertEquals(2, state.cooldown(1));
    }

    @Test
    void batteringRamChargesFromTheRangedRow() {
        var state = Given.state().ranged(0, card(BATTERING_RAM)).hand(0, unit(1, 1)).melee(1, unit(2, 9), unit(3, 4))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        assertEquals(Zone.MELEE, state.zoneOf(0));
        assertEquals(6, state.power(2));
    }

    @Test
    void warChariotBleedsFromMeleeAndCombinesWithACrew() {
        // p0: 0 elite, 1 chariot, 2 elite (melee), 3 | p1: 4 (9) melee, 5
        var state = Given.state().melee(0, card(REDANIAN_ELITE), card(WAR_CHARIOT), card(REDANIAN_ELITE))
                .hand(0, unit(3, 1)).melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        state.setCharges(1, -1);
        order(state, 1);
        choose(state, 4);
        choose(state, 4);
        assertEquals(-4, state.vitality(4));
        assertEquals(Zone.RANGED, state.zoneOf(4));
    }

    @Test
    void rivianPikemanCutsRowCooldownsOnAKill() {
        // p0: 0 pikeman, 1 carroballista (melee) | p1: 2 (2) melee, 3
        var state = Given.state().melee(0, card(RIVIAN_PIKEMAN), card(CARROBALLISTA)).hand(0, unit(4, 1))
                .melee(1, unit(2, 2)).hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.setCharges(1, -1);
        state.setCooldown(1, 2);
        order(state, 0);
        choose(state, 3);
        assertEquals(1, state.cooldown(1));
    }

    @Test
    void lyrianArbalestAndSpellweaverRecharge() {
        // p0: 0 arbalest, 1 spellweaver (melee), 2 dethmold (Mage with an Order) | p1: 3
        var state = Given.state().melee(0, card(LYRIAN_ARBALEST), card(CINTRIAN_SPELLWEAVER)).hand(0, card(DETHMOLD))
                .hand(1, unit(3, 1)).build();
        play(state, 2, Row.RANGED);
        assertEquals(List.of(1, 1), List.of(state.charges(0), state.charges(1)));
    }

    @Test
    void vysogotaChargesWhenEitherPlayerPlays() {
        var state = Given.state().ranged(0, card(VYSOGOTA_OF_CORVO)).hand(0, unit(1, 1)).hand(1, unit(2, 1), unit(3, 1))
                .build();
        play(state, 1, Row.MELEE);
        assertEquals(1, state.charges(0));
        assertTrue(canUseOrder(state, 0), "Zeal and a charge: the turn stays open");
        apply(state, new EndTurn());
        play(state, 3, Row.MELEE);
        assertEquals(2, state.charges(0));
    }

    @Test
    void cursedKnightCursesAnAllyKeepingItsPower() {
        var state = Given.state().hand(0, card(CURSED_KNIGHT)).melee(0, unit(1, 3)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 1);
        assertEquals(CURSED_KNIGHT, state.def(1).id());
        assertEquals(3, state.power(1));
    }

    @Test
    void griffinWitcherAdeptTurnsAWitcherIntoAnAdept() {
        var state = Given.state().melee(0, card(GRIFFIN_WITCHER_ADEPT), card(LEO)).hand(0, unit(1, 1)).hand(1, unit(2, 1))
                .build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(GRIFFIN_WITCHER_ADEPT, state.def(1).id());
        assertTrue(state.hasStatus(1, Status.SHIELD));
    }

    @Test
    void botchlingAndLubberkinTurnIntoEachOther() {
        // p0: 0 botchling (melee), 1 (1) ranged, 2, 3 | p1: 4 (9) melee, 5, 6
        var state = Given.state().melee(0, card(BOTCHLING)).ranged(0, unit(1, 1)).hand(0, unit(2, 1), unit(3, 1))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1), unit(6, 1)).build();
        state.setCharges(0, 1);
        play(state, 2, Row.RANGED);
        // the Order keeps the turn open; after it the turn ends and Lubberkin's turn end runs
        order(state, 0);
        assertEquals(LUBBERKIN, state.def(0).id());
        assertEquals(List.of(9, 2), List.of(state.power(4), state.power(1)));
    }

    @Test
    void vernonRochePlaysTheTopTwoCards() {
        // p0: 0 roche; deck 1 (bottom), 2, 3 (top) | p1: 4
        var state = Given.state().hand(0, card(VERNON_ROCHE)).deck(0, unit(1, 1), unit(2, 2), unit(3, 3))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, Row.MELEE.ordinal());
        choose(state, Row.RANGED.ordinal());
        assertEquals(List.of(Zone.MELEE, Zone.RANGED, Zone.DECK), List.of(state.zoneOf(3), state.zoneOf(2), state.zoneOf(1)));
        assertEquals(0, state.sideOf(3));
    }

    @Test
    void johnNatalisPlaysWarfareFromTheDeck() {
        var state = Given.state().hand(0, card(JOHN_NATALIS)).deck(0, card(MAD_CHARGE)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        choose(state, 0);
        assertEquals(6, state.power(0));
    }

    @Test
    void reinforcementsAndReaverScoutCopyBronzeAllies() {
        var reinforcements = Given.state().hand(0, card(REINFORCEMENTS)).melee(0, card(REDANIAN_ELITE)).hand(1, unit(2, 1))
                .build();
        special(reinforcements, 0);
        choose(reinforcements, 1);
        choose(reinforcements, Row.MELEE.ordinal());
        assertEquals(REDANIAN_ELITE, reinforcements.def(reinforcements.instanceCount() - 1).id());
        var scout = Given.state().melee(0, card(REAVER_SCOUT), card(REDANIAN_ELITE)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        scout.setCharges(0, 1);
        order(scout, 0);
        assertEquals(List.of(1), options(scout), "excluding self");
        choose(scout, 1);
        choose(scout, Row.RANGED.ordinal());
        assertEquals(1, Arrays.stream(scout.cards(0, Zone.RANGED)).count());
        assertFalse(scout.fromStartingDeck(scout.instanceCount() - 1));
    }
}
