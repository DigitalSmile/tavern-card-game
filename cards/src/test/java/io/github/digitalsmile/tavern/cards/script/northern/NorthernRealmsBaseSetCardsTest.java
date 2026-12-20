package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.cards.script.Harness;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.effect.Effect;
import io.github.digitalsmile.tavern.rules.effect.Effect.React;
import io.github.digitalsmile.tavern.rules.effect.Effect.Summon;
import io.github.digitalsmile.tavern.rules.effect.EffectResolver;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.DATA;
import static io.github.digitalsmile.tavern.cards.script.Harness.REGISTRY;
import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.powers;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ALZURS_THUNDER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.STAMMELFORDS_TREMORS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.SWALLOW;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCrimsonCurseCards.CINTRIAN_SPELLWEAVER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.REAVER_HUNTERS;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsCursedToadCards.REAVER_SCOUT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.MAD_CHARGE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_ELITE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMerchantsOfOfirCards.CARROBALLISTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMerchantsOfOfirCards.IMMORTALS;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsUroborosCards.ONAGER;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NorthernRealmsBaseSetCards] (the base set, ADR 0023). Ids: player 0's cards in the order added, then
/// player 1's; created cards follow. Blue Stripes Commando stands in for a bronze Human Soldier without a Deploy.
@Tag("data")
class NorthernRealmsBaseSetCardsTest {

    @Test
    void banArdTutorGrowsOnUniqueSpecialsOnly() {
        for (boolean unique : new boolean[]{true, false}) {
            // p0: 0 tutor melee, 1 swallow, 2, (deck 3 swallow) | p1: 3 or 4
            var given = Given.state().melee(0, card(BAN_ARD_TUTOR)).hand(0, card(SWALLOW), unit(2, 1));
            var state = (unique ? given : given.deck(0, card(SWALLOW))).hand(1, unit(9, 1)).build();
            special(state, 1);
            choose(state, 0);
            assertEquals(4 + 6 + (unique ? 2 : 0), state.power(0), "unique: " + unique);
        }
    }

    @Test
    void bloodyFlailTradesBleedingForDamagePerSoldier() {
        // p0: 0 flail, 1, 2 commandos melee | p1: 3 (20) melee, 4
        var state = Given.state().hand(0, card(BLOODY_FLAIL)).melee(0, card(BLUE_STRIPES_COMMANDO),
                card(BLUE_STRIPES_COMMANDO)).melee(1, unit(3, 20)).hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(18, state.power(3));
        assertEquals(-6, state.vitality(3), "Bleeding (6)");
    }

    @Test
    void draugTurnsTheHumansOfARowIntoRevenantsKeepingTheirPower() {
        // p0: 0 draug melee, 1 commando (9), 2 (3) ranged, 3 | p1: 4
        var state = Given.state().melee(0, card(DRAUG)).ranged(0, card(BLUE_STRIPES_COMMANDO), unit(2, 3))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.setPower(1, 9);
        order(state, 0);
        choose(state, new RowRef(0, Row.RANGED).code());
        assertEquals(KAEDWENI_REVENANT, state.def(1).id());
        assertEquals(9, state.power(1));
        assertEquals(2, state.def(2).id(), "not a Human");
    }

    @Test
    void kingFoltestCopiesABoostedBronzeIntoTheDeckAndBoostsToHisRight() {
        // p0: 0 foltest, 1 commando melee, 2 swallow, 3 | p1: 4
        var state = Given.state().melee(0, card(KING_FOLTEST), card(BLUE_STRIPES_COMMANDO))
                .hand(0, card(SWALLOW), unit(3, 1)).hand(1, unit(4, 1)).build();
        special(state, 2);
        choose(state, 1);
        assertEquals(5 + 6 + 1, state.power(1), "Swallow, then Foltest's turn end");
        int copy = state.cardAt(0, Zone.DECK, 0);
        assertEquals(BLUE_STRIPES_COMMANDO, state.def(copy).id());
        assertEquals(1, state.zoneSize(0, Zone.DECK), "once per turn: the turn-end boost made no second copy");
        assertEquals(5, state.power(copy), "Swallow is Neutral: no Devotion");
    }

    @Test
    void madKiyanHitsByItsBoostAndResetsOnAKill() {
        // p0: 0 kiyan (9) melee, 1 | p1: 2 (3) melee, 3
        var state = Given.state().melee(0, card(MAD_KIYAN)).hand(0, unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.setPower(0, 9);
        order(state, 0);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(6, state.power(0), "Deathblow: reset");
    }

    @Test
    void pavettaShufflesABronzeAndItsCopiesBack() {
        // p0: 0 pavetta, 1, graveyard 2, 3 commandos, 4 swallow | p1: 5
        var state = Given.state().hand(0, card(PRINCESS_PAVETTA), unit(1, 1))
                .graveyard(0, card(BLUE_STRIPES_COMMANDO), card(BLUE_STRIPES_COMMANDO), card(SWALLOW))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2, 3), options(state), "bronze non-Neutral units");
        choose(state, 2);
        assertEquals(List.of(Zone.DECK, Zone.DECK, Zone.GRAVEYARD),
                List.of(state.zoneOf(2), state.zoneOf(3), state.zoneOf(4)));
    }

    @Test
    void priscillaHealsByFourOrBoostsWhenInspiredAndResetsTheCooldown() {
        // p0: 0 priscilla, 1 (5) melee, 2 | p1: 3
        var given = Given.state().melee(0, card(PRISCILLA), unit(1, 5)).hand(0, unit(2, 1)).hand(1, unit(3, 1));
        var heal = given.build();
        heal.setCharges(0, 1);
        heal.setPower(1, 2);
        heal.setCooldown(1, 3);
        order(heal, 0);
        choose(heal, 1);
        assertEquals(5, heal.power(1), "healed up to its base power");
        assertEquals(0, heal.cooldown(1));

        var inspired = given.build();
        inspired.setCharges(0, 1);
        inspired.setPower(0, 7);
        inspired.setPower(1, 2);
        order(inspired, 0);
        choose(inspired, 1);
        assertEquals(6, inspired.power(1), "boosted");
    }

    @Test
    void rocheMercilessGainsZealOnAKillAndSpawnsACommando() {
        // p0: 0 roche, 1 | p1: 2 (2) melee, 3
        var state = Given.state().hand(0, card(ROCHE_MERCILESS), unit(1, 1)).melee(1, unit(2, 2)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertTrue(state.hasStatus(0, Status.ZEAL));
        order(state, 0);
        int spawned = state.cardAt(0, Zone.MELEE, 1);
        assertEquals(BLUE_STRIPES_COMMANDO, state.def(spawned).id());
    }

    @Test
    void sabrinasInfernoRepeatsOnceAfterAKillAndSparesSpecters() {
        // p0: 0 inferno, 1, 2 (1), 3 (3) melee | p1: 4 (1), 5 (5), 6 revenant melee, 7
        var state = Given.state().hand(0, card(SABRINAS_INFERNO), unit(1, 1)).melee(0, unit(2, 1), unit(3, 3))
                .melee(1, unit(4, 1), unit(5, 5), card(KAEDWENI_REVENANT)).hand(1, unit(7, 1)).build();
        special(state, 0);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.GRAVEYARD), List.of(state.zoneOf(2), state.zoneOf(4)));
        assertEquals(List.of(1, 3, 4), List.of(state.power(3), state.power(5), state.power(6)), "two passes");

        // p0: 0 inferno, 1, 2 (3) melee | p1: 3 (5) melee, 4
        var noKill = Given.state().hand(0, card(SABRINAS_INFERNO), unit(1, 1)).melee(0, unit(2, 3))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        special(noKill, 0);
        assertEquals(List.of(2, 4), List.of(noKill.power(2), noKill.power(3)), "one pass");
    }

    @Test
    void vandergriftsBladeStoresTheVictimsPowerForTheNextUnit() {
        // p0: 0 blade, 1 (2), 2 | p1: 3 (5) melee, 4
        var state = Given.state().hand(0, card(VANDERGRIFTS_BLADE), unit(1, 2), unit(2, 1)).melee(1, unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(5, state.counter(0), "stored");
        apply(state, new Pass());
        play(state, 1, Row.MELEE);
        assertEquals(2 + 5, state.power(1));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0), "destroyed itself");
    }

    @Test
    void vandergriftsBladeWaitsWhenThePlayedUnitIsAlreadyGone() {
        // p0: 0 blade ranged, 1 (2) graveyard, 2 (1) | p1: 3
        var state = Given.state().ranged(0, card(VANDERGRIFTS_BLADE)).graveyard(0, unit(1, 2)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCounter(0, 5);
        var resolver = new EffectResolver(REGISTRY, DATA.pool());
        var produced = new ArrayList<Effect>();
        resolver.resolve(state, new React(0, Reaction.UNIT_PLAYED, 0, 1, 0), 0, produced, new ArrayList<Event>());
        assertTrue(produced.isEmpty(), "the unit played was killed before the Blade reacted: no boost, no destruction");
        play(state, 2, Row.MELEE);
        assertEquals(1 + 5, state.power(2));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
    }

    @Test
    void sergeantFormationOnMeleeGivesZealAndThreeCharges() {
        // p0: 0 (1) board, 1 sergeant, 2 | p1: 3
        var state = Given.state().melee(0, unit(1, 1)).hand(0, card(KAEDWENI_SERGEANT), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        assertTrue(state.hasStatus(1, Status.ZEAL));
        for (int i = 0; i < 3; i++) {
            order(state, 1);
            choose(state, 0);
        }
        assertEquals(4, state.power(0));
        assertEquals(1, state.activePlayer(), "charges spent: the turn ended");
    }

    @Test
    void formationOnRangedBoostsSelfInstead() {
        var state = Given.state().hand(0, card(KAEDWENI_SERGEANT), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(6, state.power(0));
        assertFalse(state.hasStatus(0, Status.ZEAL));
        assertEquals(1, state.activePlayer());
    }

    @Test
    void sileDamagesOnDeployAndOnceByOrder() {
        // p0: 0 sile, 1, 2 | p1: 3 (9), 4, 5
        var state = Given.state().hand(0, card(SILE_DE_TANSARVILLE), unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        play(state, 4, Row.MELEE);
        order(state, 0);
        choose(state, 3);
        assertEquals(5, state.power(3));
        assertFalse(canUseOrder(state, 0));
    }

    @Test
    void margaritaLocksWithZeal() {
        var state = Given.state().hand(0, card(MARGARITA_LAUX_ANTILLE), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        order(state, 0);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.LOCK));
    }

    @Test
    void nennekeBoostsOnlyFromTheRangedRow() {
        var melee = Given.state().hand(0, card(NENNEKE), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1)).build();
        play(melee, 0, Row.MELEE);
        assertEquals(1, melee.activePlayer(), "Order (Ranged) on the melee row is not usable");

        var ranged = Given.state().hand(0, card(NENNEKE), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1)).build();
        play(ranged, 0, Row.RANGED);
        order(ranged, 0);
        choose(ranged, 2);
        assertEquals(4, ranged.power(2));
        assertEquals(3, ranged.charges(0));
    }

    @Test
    void ballistaDeploysThenOrdersNextTurn() {
        // p0: 0 ballista, 1, 2 | p1: 3 (5), 4, 5
        var state = Given.state().hand(0, card(BALLISTA), unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(4, state.power(3));
        assertEquals(1, state.activePlayer());
        play(state, 4, Row.MELEE);
        order(state, 0);
        assertEquals(List.of(3, 4), options(state));
        choose(state, 3);
        assertEquals(2, state.power(3));
    }

    @Test
    void fieldMedicBoostsItsNeighbours() {
        var state = Given.state().melee(0, unit(1, 1), unit(2, 1)).hand(0, card(FIELD_MEDIC), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 2, Row.MELEE);
        assertEquals(List.of(1, 3), List.of(state.power(0), state.power(1)));
    }

    @Test
    void maulerOrdersOnlyFromTheMeleeRow() {
        // p0: 0 mauler (melee), 1 mauler (ranged), 2 | p1: 3 (5), 4
        var state = Given.state().melee(0, card(AEDIRNIAN_MAULER)).ranged(0, card(AEDIRNIAN_MAULER)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.setCharges(1, 1);
        assertTrue(canUseOrder(state, 0));
        assertFalse(canUseOrder(state, 1));
        order(state, 0);
        choose(state, 3);
        assertEquals(3, state.power(3));
    }

    @Test
    void kaedweniKnightBoostsItself() {
        var state = Given.state().hand(0, card(KAEDWENI_KNIGHT), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(8, state.power(0));
    }

    @Test
    void landsknechtDamagesThreeWhenInspired() {
        // p0: 0 landsknecht (melee: Zeal), 1 | p1: 2 (9), 3
        var state = Given.state().hand(0, card(LYRIAN_LANDSKNECHT), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        state.setPower(0, 5);
        order(state, 0);
        choose(state, 2);
        assertEquals(6, state.power(2));
    }

    @Test
    void kaedweniRevenantSpawnsACopyWhenItsOrderKills() {
        // p0: 0 revenant (melee), 1 | p1: 2 (1), 3
        var state = Given.state().melee(0, card(KAEDWENI_REVENANT)).hand(0, unit(1, 1)).melee(1, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 2);
        assertEquals(2, copiesOn(state, 0, Zone.MELEE, KAEDWENI_REVENANT));
    }

    @Test
    void forbiddenMagicSpawnsARevenantOnAKill() {
        var state = Given.state().hand(0, card(FORBIDDEN_MAGIC), unit(1, 1)).melee(1, unit(2, 2))
                .hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(1, copiesOn(state, 0, Zone.MELEE, KAEDWENI_REVENANT)
                + copiesOn(state, 0, Zone.RANGED, KAEDWENI_REVENANT));
    }

    @Test
    void seltkirkDuelsFromTheMeleeRowOnly() {
        // p0: 0 seltkirk (melee), 1 | p1: 2 (5), 3
        var state = Given.state().melee(0, card(SELTKIRK_OF_GULET)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(6, state.power(0));
        var ranged = Given.state().ranged(0, card(SELTKIRK_OF_GULET)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        ranged.setCharges(0, 1);
        assertFalse(canUseOrder(ranged, 0));
    }

    @Test
    void vandergriftGainsResilienceAtTwelvePower() {
        // p0: 0 vandergrift (melee), 1 | p1: 2
        var state = Given.state().melee(0, card(VANDERGRIFT)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setPower(0, 12);
        play(state, 1, Row.RANGED);
        assertTrue(state.hasStatus(0, Status.RESILIENCE));
    }

    @Test
    void odrinIsAOneManCrew() {
        // p0: 0 tower, 1 odrin melee, 2 | p1: 3
        var state = Given.state().melee(0, card(SIEGE_TOWER), card(ODRIN)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        state.setCharges(0, -1);
        order(state, 0);
        assertEquals(5, state.power(0));
    }

    @Test
    void reinforcedTrebuchetHitsTheRangedRowOrAnyEnemyWithACrew() {
        // p0: 0 trebuchet (ranged), 1 | p1: 2 (5) melee, 3
        var alone = Given.state().ranged(0, card(REINFORCED_TREBUCHET)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        play(alone, 1, Row.MELEE);
        assertEquals(5, alone.power(2), "no enemy on the Ranged row");
        // p0: 0 elite, 1 trebuchet, 2 elite (ranged), 3 | p1: 4 (5) melee, 5
        var crewed = Given.state().ranged(0, card(REDANIAN_ELITE), card(REINFORCED_TREBUCHET), card(REDANIAN_ELITE))
                .hand(0, unit(3, 1)).melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        play(crewed, 3, Row.MELEE);
        assertEquals(4, crewed.power(4));
    }

    @Test
    void poorFuckingInfantryIsFlankedAndBondedCopiesGrow() {
        var state = Given.state().hand(0, card(POOR_FUCKING_INFANTRY)).melee(0, card(POOR_FUCKING_INFANTRY))
                .hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        var row = Arrays.stream(state.cards(0, Zone.MELEE)).map(id -> state.def(id).id()).boxed().toList();
        assertEquals(List.of(POOR_FUCKING_INFANTRY, LEFT_FUCKING_FLANK, POOR_FUCKING_INFANTRY, RIGHT_FUCKING_FLANK), row);
        assertEquals(7, state.power(0));
        assertTrue(state.hasStatus(state.cardAt(0, Zone.MELEE, 1), Status.DOOMED));
    }

    @Test
    void damnedSorceressStripsShields() {
        var state = Given.state().hand(0, card(DAMNED_SORCERESS), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        state.addStatus(2, Status.SHIELD);
        play(state, 0, Row.MELEE);
        order(state, 0);
        choose(state, 2);
        assertFalse(state.hasStatus(2, Status.SHIELD));
        assertEquals(6, state.power(0));
    }

    @Test
    void lyrianScythemanCountsBoostedUnitsOnItsRow() {
        var state = Given.state().hand(0, card(LYRIAN_SCYTHEMAN)).melee(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1))
                .build();
        state.setPower(1, 3);
        play(state, 0, Row.MELEE);
        assertEquals(6, state.power(0));
    }

    @Test
    void vesDamagesAndGivesZeal() {
        // p0: 0 ves, 1 (1) melee, 2 | p1: 3 (5) melee, 4, 5
        var state = Given.state().hand(0, card(VES)).melee(0, unit(1, 1)).hand(0, unit(2, 1)).melee(1, unit(3, 5))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(3, state.power(3));
        play(state, 4, Row.MELEE);
        order(state, 0);
        choose(state, 1);
        assertTrue(state.hasStatus(1, Status.ZEAL));
    }

    @Test
    void dethmoldBoostsAlliedMages() {
        // p0: 0 dethmold (melee), 1 dethmold (melee: a Mage), 2 | p1: 3
        var state = Given.state().melee(0, card(DETHMOLD), card(DETHMOLD)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(7, 7), powers(state, 0, 1));
    }

    @Test
    void princeStennisBoostsOneOrFour() {
        var melee = Given.state().hand(0, card(PRINCE_STENNIS)).melee(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(melee, 0, Row.MELEE);
        choose(melee, 1);
        assertEquals(5, melee.power(1));
        var ranged = Given.state().hand(0, card(PRINCE_STENNIS)).melee(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(ranged, 0, Row.RANGED);
        choose(ranged, 1);
        choose(ranged, 2);
        assertTrue(ranged.pendingChoice().isEmpty(), "no third ally");
        assertEquals(List.of(2, 2), powers(ranged, 1, 2));
    }

    @Test
    void vincentMeisSetsAnUnboostedEnemyToOne() {
        var state = Given.state().hand(0, card(VINCENT_MEIS), unit(1, 1)).melee(1, unit(2, 9), unit(3, 3))
                .hand(1, unit(4, 1)).build();
        state.setPower(3, 5);
        play(state, 0, Row.MELEE);
        order(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(1, state.power(2));
    }

    @Test
    void annaStrengerBoostsRightOrBothSides() {
        var plain = Given.state().melee(0, unit(1, 1), card(ANNA_STRENGER), unit(2, 1)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(plain, 3, Row.RANGED);
        assertEquals(List.of(1, 2), powers(plain, 0, 2));
        var inspired = Given.state().melee(0, unit(1, 1), card(ANNA_STRENGER), unit(2, 1)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        inspired.setPower(1, 6);
        play(inspired, 3, Row.RANGED);
        assertEquals(List.of(2, 2), powers(inspired, 0, 2));
    }

    @Test
    void thalerMakesBothPlayersDraw() {
        var state = Given.state().melee(0, card(THALER)).hand(0, unit(1, 1)).deck(0, unit(2, 1))
                .hand(1, unit(3, 1)).deck(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(Zone.HAND, Zone.HAND), List.of(state.zoneOf(2), state.zoneOf(4)));
    }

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

    @Test
    void keiraPlaysUniqueBronzeSpellsFromTheGraveyardAndDoomsThem() {
        // p0: 0 keira (melee), graveyard 1 tremors, 2 tremors, 3 | p1: 4 (5) melee, 5
        var state = Given.state().melee(0, card(KEIRA_METZ))
                .graveyard(0, card(STAMMELFORDS_TREMORS), card(STAMMELFORDS_TREMORS)).hand(0, unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        state.setCharges(0, 1);
        state.setCounter(0, 2);
        order(state, 0);
        assertEquals(4, state.power(4), "two copies of one Spell: played once");
        assertEquals(1, state.zoneSize(0, Zone.BANISHED));
        assertEquals(1, state.zoneSize(0, Zone.GRAVEYARD));
    }

    @Test
    void tridamAndFaliborStrikeBackWhenBoosted() {
        // p0: 0 tridam, 1 falibor (board), 2 swallow, 3 swallow, 4 | p1: 5 (20) board, 6, 7
        var state = Given.state().melee(0, card(TRIDAM_INFANTRY), card(FALIBOR))
                .hand(0, card(SWALLOW), card(SWALLOW), unit(4, 1)).melee(1, unit(5, 20)).hand(1, unit(6, 1), unit(7, 1))
                .build();
        special(state, 2);
        choose(state, 0);
        assertEquals(19, state.power(5), "Tridam: 1 damage to the only enemy");
        play(state, 6, Row.MELEE);
        special(state, 3);
        choose(state, 1);
        assertTrue(state.power(5) == 13 || state.zoneOf(6) == Zone.GRAVEYARD, "Falibor: 6 damage to a random enemy");
    }

    @Test
    void cavalryAndImmortalsReactToLosingTheirShield() {
        // p0: 0 kaedweni cavalry, 1 immortals (melee), 2 | p1: 3 thunder, 4 thunder, 5
        var state = Given.state().melee(0, card(KAEDWENI_CAVALRY), card(IMMORTALS)).hand(0, unit(2, 1))
                .hand(1, card(ALZURS_THUNDER), card(ALZURS_THUNDER), unit(5, 1)).turnOf(1).build();
        state.addStatus(0, Status.SHIELD);
        state.addStatus(1, Status.SHIELD);
        special(state, 3);
        choose(state, 0);
        assertEquals(6, state.power(0));
        play(state, 2, Row.RANGED);
        assertTrue(state.hasStatus(1, Status.SHIELD));
        special(state, 4);
        choose(state, 1);
        assertEquals(7, state.power(1));
    }

    @Test
    void lyrianCavalryAndOnagerReactToOrders() {
        // p0: 0 lyrian cavalry, 1 onager (board), 2 ballista, 3 | p1: 4 (9) board, 5, 6
        var state = Given.state().melee(0, card(LYRIAN_CAVALRY), card(ONAGER)).hand(0, card(BALLISTA), unit(3, 1))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1), unit(6, 1)).build();
        play(state, 2, Row.MELEE);
        assertEquals(5, state.power(0), "Lyrian Cavalry: Ballista has an Order");
        choose(state, 4);
        assertEquals(8, state.power(4));
        play(state, 5, Row.MELEE);
        order(state, 2);
        int enemyPower = state.power(4) + (state.zoneOf(5) == Zone.MELEE ? state.power(5) : 0);
        assertEquals(8, enemyPower, "Onager: 1 damage to a random enemy before the order resolves");
    }

    @Test
    void dunBannerSummonsItsCopiesWhenBoosted() {
        // p0: 0 dun banner (board), 1 swallow, deck 2 dun banner, 3 | p1: 4
        var state = Given.state().melee(0, card(DUN_BANNER)).hand(0, card(SWALLOW)).deck(0, card(DUN_BANNER), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        special(state, 1);
        choose(state, 0);
        assertEquals(Zone.MELEE, state.zoneOf(2));
        assertEquals(Zone.DECK, state.zoneOf(3));
    }

    @Test
    void sabrinaSpiesThenBlowsUpTheOpponentsRowWhenDestroyed() {
        // p0: 0 sabrina, 1 | p1: 2 (5), 3 (2) melee, 4 thunder, 5
        var state = Given.state().hand(0, card(SABRINA_GLEVISSIG), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 2)).hand(1, card(ALZURS_THUNDER), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(1, state.sideOf(0));
        assertTrue(state.hasStatus(0, Status.SPYING));
        assertEquals(1, state.activePlayer());

        special(state, 4);
        choose(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        assertEquals(0, state.sideOf(0), "back to her owner's graveyard");
        assertEquals(2, state.power(2));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
    }

    @Test
    void blueStripesSummonsItsCopiesFromTheDeck() {
        // p0: 0 commando (board), 1, deck 2 commando, 3, 4 commando | p1: 5
        var state = Given.state().melee(0, card(BLUE_STRIPES_COMMANDO)).hand(0, unit(1, 1))
                .deck(0, card(BLUE_STRIPES_COMMANDO), unit(3, 1), card(BLUE_STRIPES_COMMANDO)).hand(1, unit(5, 1))
                .build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(Zone.MELEE, Zone.DECK, Zone.MELEE), List.of(state.zoneOf(2), state.zoneOf(3), state.zoneOf(4)));
        assertFalse(canUseOrder(state, 0));
    }

    @Test
    void kaedweniKnightBoostsWhenSummoned() {
        var state = Given.state().deck(0, card(KAEDWENI_KNIGHT)).build();
        var resolver = new EffectResolver(Harness.REGISTRY, Harness.DATA.pool());
        var produced = new ArrayList<Effect>();
        var events = new ArrayList<Event>();
        resolver.resolve(state, new Summon(9, 0, 0, Row.MELEE), 0, produced, events);
        var fired = new ArrayList<Effect>();
        resolver.resolve(state, produced.getFirst(), 0, fired, events);
        fired.forEach(effect -> resolver.resolve(state, effect, 0, new ArrayList<>(), events));
        assertEquals(Zone.MELEE, state.zoneOf(0));
        assertEquals(8, state.power(0));
    }

    @Test
    void temerianDrummerBoostsTheUnitToItsRightAtTurnEnd() {
        // p0: 0 drummer, 1 (1) board, 2 | p1: 3
        var state = Given.state().melee(0, card(TEMERIAN_DRUMMER), unit(1, 1)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(state, 2, Row.RANGED);
        assertEquals(2, state.power(1));
    }

    @Test
    void ronvidReturnsFromTheGraveyardWhenASoldierIsPlayed() {
        // p0: graveyard 0 ronvid, 1 reaver hunters, 2 | p1: 3
        var state = Given.state().graveyard(0, card(RONVID_THE_INCESSANT)).hand(0, card(REAVER_HUNTERS), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        assertTrue(state.zoneOf(0).isRow());
        assertEquals(0, state.sideOf(0));

        // p0: 0 ronvid, 1 | p1: 2
        var deploy = Given.state().hand(0, card(RONVID_THE_INCESSANT), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(deploy, 0, Row.MELEE);
        assertEquals(1 + 5, deploy.power(0));
    }

    private static long copiesOn(GameState state, int side, Zone zone, int cardId) {
        return Arrays.stream(state.cards(side, zone)).filter(id -> state.def(id).id() == cardId).count();
    }
}
