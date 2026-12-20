package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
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

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.DIMERITIUM_BOMB;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.SWALLOW;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.VESEMIR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NeutralIronJudgmentCards] (the Iron Judgment set, ADR 0028). Ids: player 0's cards in the order added,
/// then player 1's; created cards follow.
@Tag("data")
class NeutralIronJudgmentCardsTest {

    @Test
    void geraltAxiiSeizesUpToTheWitcherCountOfHisRow() {
        // p0: 0 axii, 1 vesemir melee, 2 | p1: 3 (2) melee, 4 (3) melee, 5
        var state = Given.state().hand(0, card(GERALT_AXII), unit(2, 1)).melee(0, card(VESEMIR))
                .melee(1, unit(3, 2), unit(4, 3)).hand(1, unit(5, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 1));
        assertEquals(List.of(3), options(state), "two Witchers: power 2 or less");
        choose(state, 3);
        assertEquals(0, state.sideOf(3));
    }

    @Test
    void irisShadeTakesAUnitsArmor() {
        // p0: 0 iris, 1 | p1: 2 (3) melee, 3
        var state = Given.state().hand(0, card(IRIS_SHADE), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1)).build();
        state.setArmor(2, 4);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(0, state.armor(2));
        assertEquals(5 + 4, state.power(0));
    }

    @Test
    void oneEyedBetsyDrawsTwoBondedUnitsAndShufflesTwoBack() {
        // p0: 0 betsy, 1, deck 2 falcon, 3, 4 falcon (top) | p1: 5
        var state = Given.state().hand(0, card(ONE_EYED_BETSY), unit(1, 1))
                .deck(0, card(IRON_FALCON_INFANTRY), unit(3, 1), card(IRON_FALCON_INFANTRY)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(Zone.HAND, Zone.DECK, Zone.HAND), List.of(state.zoneOf(2), state.zoneOf(3), state.zoneOf(4)));
        choose(state, 1);
        choose(state, 2);
        assertEquals(List.of(4), List.of(state.cards(0, Zone.HAND)[0]));
        assertEquals(3, state.zoneSize(0, Zone.DECK));
    }

    @Test
    void oneEyedBetsyReplaysABondedAlly() {
        // p0: 0 betsy melee, 1 falcon melee (boosted), 2 | p1: 3
        var state = Given.state().melee(0, card(ONE_EYED_BETSY), card(IRON_FALCON_INFANTRY)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        state.setPower(1, 9);
        order(state, 0);
        choose(state, 1);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(1));
        assertEquals(4, state.power(1), "back from the hand at base power");
    }

    @Test
    void vlodimirSwapsPowerAndArmor() {
        // p0: 0 vlodimir, 1 | p1: 2 (6, armor 2) melee, 3 (5) melee, 4
        var state = Given.state().hand(0, card(VLODIMIR_VON_EVEREC), unit(1, 1)).melee(1, unit(2, 6), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        state.setArmor(2, 2);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(2, state.power(2));
        assertEquals(6, state.armor(2));

        var bare = Given.state().hand(0, card(VLODIMIR_VON_EVEREC), unit(1, 1)).melee(1, unit(2, 6), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(bare, 0, Row.MELEE);
        choose(bare, 3);
        assertEquals(Zone.GRAVEYARD, bare.zoneOf(3), "no armor: power 0");
    }

    @Test
    void freeCompanyPlaysTheTopCopyOfABondedAlly() {
        // p0: 0 free company melee, 1 falcon melee, 2, deck 3 falcon | p1: 4
        var state = Given.state().melee(0, card(FREE_COMPANY), card(IRON_FALCON_INFANTRY)).hand(0, unit(2, 1))
                .deck(0, card(IRON_FALCON_INFANTRY)).hand(1, unit(4, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        assertEquals(List.of(1), options(state), "only units with a copy in the deck");
        choose(state, 1);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(3));
        assertEquals(3, state.cooldown(0));
    }

    @Test
    void surrenderStripsAndDamagesARow() {
        // p0: 0 surrender, 1 | p1: 2 (5, armor 3) melee, 3 (5) melee, 4
        var state = Given.state().hand(0, card(SURRENDER), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        state.setArmor(2, 3);
        special(state, 0);
        choose(state, new RowRef(1, Row.MELEE).code());
        assertEquals(List.of(0, 4), List.of(state.armor(2), state.power(2)), "2 armor removed, the last one absorbs 1");
        assertEquals(3, state.power(3));
    }

    @Test
    void knifeJugglerBleedsWhenBondedAndRefreshesOnBondedPlays() {
        // p0: 0 juggler, 1 juggler melee, 2 falcon, 3 | p1: 4 (5) melee, 5
        var state = Given.state().hand(0, card(IRON_FALCON_KNIFE_JUGGLER)).melee(0, card(IRON_FALCON_KNIFE_JUGGLER))
                .hand(0, card(IRON_FALCON_INFANTRY), unit(3, 1)).melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        order(state, 0);
        choose(state, 4);
        assertEquals(4, state.power(4));
        assertEquals(-1, state.vitality(4), "Bonded: Bleeding (1)");
        assertFalse(canUseOrder(state, 0));
        apply(state, new EndTurn());
        apply(state, new Pass());
        play(state, 2, Row.MELEE);
        assertTrue(canUseOrder(state, 0), "refreshed by a Bonded play");
    }

    @Test
    void troubadourSpawnsALockedOnePowerBondedCopy() {
        // p0: 0 troubadour, 1 falcon, 2 | p1: 3
        var state = Given.state().hand(0, card(IRON_FALCON_TROUBADOUR), card(IRON_FALCON_INFANTRY), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(IRON_FALCON_TROUBADOUR, IRON_FALCON_INFANTRY), options(state), "starting deck order");
        choose(state, IRON_FALCON_INFANTRY);
        int copy = state.cardAt(0, Zone.RANGED, 1);
        assertEquals(IRON_FALCON_INFANTRY, state.def(copy).id());
        assertEquals(1, state.power(copy));
        assertTrue(state.hasStatus(copy, Status.LOCK));
    }

    @Test
    void wagonCarriesTheBanishedBronzeAndBecomesIt() {
        // p0: 0 wagon, 1, 2 falcon melee | p1: 3
        var state = Given.state().hand(0, card(WAGON), unit(2, 1)).melee(0, card(IRON_FALCON_INFANTRY))
                .hand(1, unit(3, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(Zone.BANISHED, state.zoneOf(2));
        assertTrue(state.hasStatus(0, Status.RESILIENCE));
        apply(state, new Pass());
        order(state, 0);
        assertEquals(IRON_FALCON_INFANTRY, state.def(0).id());
    }

    @Test
    void wagonWithoutABronzeHasNoOrder() {
        // p0: 0 wagon, 1 | p1: 2
        var state = Given.state().hand(0, card(WAGON), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        apply(state, new Pass());
        assertFalse(canUseOrder(state, 0));
    }

    @Test
    void sapperPlaysABombDrawsAndPunishesBombsBehindArmor() {
        // p0: 0 sapper, 1 bomb, deck 2 | p1: 3 (8) melee, 4
        var state = Given.state().hand(0, card(SAPPER), card(DIMERITIUM_BOMB)).deck(0, unit(2, 1))
                .melee(1, unit(3, 8)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        choose(state, 3);
        assertEquals(8 - 4 - 1, state.power(3), "the bomb, then the Barricade ping");
        assertEquals(Zone.HAND, state.zoneOf(2));
    }

    @Test
    void highwaymenJoinTheSecondCopyOfABondedUnit() {
        // p0: 0 highwaymen deck, 1 falcon melee, 2 falcon, 3 | p1: 4
        var state = Given.state().deck(0, card(HIGHWAYMEN)).melee(0, card(IRON_FALCON_INFANTRY))
                .hand(0, card(IRON_FALCON_INFANTRY), unit(3, 1)).hand(1, unit(4, 1)).build();
        play(state, 2, Row.RANGED);
        assertEquals(Zone.MELEE, state.zoneOf(0));
    }

    @Test
    void highwaymenGoBackOnTopWhenExposed() {
        // p0: 0 highwaymen melee, 1 | p1: 2 dimeritium bomb, 3
        var state = Given.state().melee(0, card(HIGHWAYMEN)).hand(0, unit(1, 1)).hand(1, card(DIMERITIUM_BOMB), unit(3, 1))
                .build();
        state.setArmor(0, 1);
        state.setPower(0, 10);
        apply(state, new Pass());
        special(state, 2);
        choose(state, 0);
        assertEquals(Zone.DECK, state.zoneOf(0));
    }

    @Test
    void armorersWorkshopArmsThreeNeighboursMoreWithAnotherInTheGraveyard() {
        for (boolean another : new boolean[]{false, true}) {
            // p0: 0 workshop, 1, 2, 3 melee, 4, [5 workshop in graveyard] | p1: 6
            var given = Given.state().hand(0, card(ARMORERS_WORKSHOP), unit(4, 1))
                    .melee(0, unit(1, 3), unit(2, 3), unit(3, 3));
            if (another) {
                given.graveyard(0, card(ARMORERS_WORKSHOP));
            }
            var state = given.hand(1, unit(6, 1)).build();
            special(state, 0);
            choose(state, 3);
            int amount = another ? 3 : 2;
            for (int unit = 2; unit <= 4; unit++) {
                assertEquals(List.of(3 + amount, amount), List.of(state.power(unit), state.armor(unit)), another + " " + unit);
            }
        }
    }

    @Test
    void bondedUnitsAreUnitsWithTheBondedKeyword() {
        var state = Given.state().hand(0, card(IRON_FALCON_INFANTRY), unit(1, 1, Faction.NEUTRAL, CardColor.BRONZE, 4))
                .build();
        assertTrue(Targets.bondedUnit(state, 0));
        assertFalse(Targets.bondedUnit(state, 1));
    }

    @Test
    void ironFalconInfantryGrowsAloneOnItsRowOrWhenBonded() {
        // p0: 0 infantry, 1 | p1: 2
        var alone = Given.state().hand(0, card(IRON_FALCON_INFANTRY), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(alone, 0, Row.MELEE);
        assertEquals(5, alone.power(0));
        // p0: 0 infantry (hand), 1 (melee), 2 infantry (ranged), 3 | p1: 4
        var crowded = Given.state().hand(0, card(IRON_FALCON_INFANTRY)).melee(0, unit(1, 1))
                .ranged(0, card(IRON_FALCON_INFANTRY)).hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        play(crowded, 0, Row.MELEE);
        assertEquals(5, crowded.power(0), "bonded: boosts although it shares the row");
    }

    @Test
    void wagenburgArmorsItsNeighboursWhileItHasArmor() {
        // p0: 0 (1), 1 wagenburg (armor 3), 2 (1) melee, 3, 4 | p1: 5, 6
        var state = Given.state().melee(0, unit(1, 1), card(WAGENBURG), unit(2, 1)).hand(0, unit(3, 1), unit(4, 1))
                .hand(1, unit(5, 1), unit(6, 1)).build();
        play(state, 3, Row.RANGED);
        assertEquals(List.of(1, 1), List.of(state.armor(0), state.armor(2)));
        state.setArmor(1, 0);
        play(state, 5, Row.MELEE);
        play(state, 4, Row.RANGED);
        assertEquals(List.of(1, 1), List.of(state.armor(0), state.armor(2)), "no armor, no Barricade");
    }

    @Test
    void mantletArmorsUnitsPlayedWhileItIsOnTheMeleeRow() {
        // p0: 0 mantlet (melee, armor 1), 1, 2 | p1: 3, 4
        var state = Given.state().melee(0, card(MANTLET)).hand(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1), unit(4, 1))
                .build();
        play(state, 1, Row.RANGED);
        assertEquals(2, state.armor(1), "Barricade: 2 armor");
        play(state, 3, Row.MELEE);
        assertEquals(0, state.armor(3), "only the controller's units");
        state.setArmor(0, 0);
        play(state, 2, Row.RANGED);
        assertEquals(1, state.armor(2));
    }

    @Test
    void armoryIsResilientAndArmorsAllies() {
        var state = Given.state().hand(0, card(ARMORY)).melee(0, unit(1, 1)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        assertTrue(state.hasStatus(0, Status.RESILIENCE));
        play(state, 3, Row.MELEE);
        order(state, 0);
        choose(state, 1);
        assertEquals(List.of(7, 3), List.of(state.power(1), state.armor(1)));
    }

    @Test
    void olgierdIgnoresOtherAbilitiesAndLivingArmorIsItsArmor() {
        // p0: 0 olgierd melee, 1 swallow, 2 living armor, 3 | p1: 4, 5
        var state = Given.state().melee(0, card(OLGIERD_IMMORTAL)).hand(0, card(SWALLOW), card(LIVING_ARMOR), unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        special(state, 1);
        choose(state, 0);
        assertEquals(10, state.power(0));
        play(state, 4, Row.MELEE);
        play(state, 2, Row.MELEE);
        assertEquals(List.of(10, 10), List.of(state.power(2), state.armor(2)));
    }
}
