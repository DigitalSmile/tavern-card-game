package io.github.digitalsmile.tavern.cards.script.monsters;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.leader;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersStarterCards.*;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersTokenCards.HARPY;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.special;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters starter deck "Hungry Hollow". Ids: player 0's cards in the order added, then
/// player 1's; a created card is the newest instance. Griffin stands in for "destroy an allied unit" where a
/// Deathwish needs a death.
@Tag("data")
class MonstersStarterCardsTest {

    // ---------------------------------------------------------------- leader

    @Test
    void carapaceBoostsAnAllyAndVeilsItUnlessNeutral() {
        // p0: 0 nekker (1) melee, 1 (3) Neutral melee, 2 | p1: 3
        var state = Given.state().leader(0, card(CARAPACE))
                .melee(0, card(NEKKER), unit(1, 3, Faction.NEUTRAL, CardColor.BRONZE, 4)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(state.leaderInstance(0), 3);
        leader(state);
        assertEquals(List.of(0, 1), options(state));
        choose(state, 0);
        assertEquals(4, state.power(0));
        assertTrue(state.hasStatus(0, Status.VEIL));
        leader(state);
        choose(state, 1);
        assertEquals(6, state.power(1));
        assertFalse(state.hasStatus(1, Status.VEIL), "Neutral");
        assertEquals(1, state.charges(state.leaderInstance(0)));
    }

    // ---------------------------------------------------------------- bronzes

    @Test
    void nekkerSpawnsACopyAndThrivesOnStrongerUnitsOfItsOwner() {
        // p0: 0 nekker, 1 (5), 2 (1), 3 | p1: 4 (9), 5 (1), 6; the copy follows the leaders and stratagems
        var state = Given.state().hand(0, card(NEKKER), unit(1, 5), unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 9), unit(5, 1), unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        int copy = state.instanceCount() - 1;
        assertEquals(List.of(0, copy), List.of(state.cardAt(0, Zone.MELEE, 0), state.cardAt(0, Zone.MELEE, 1)));
        assertEquals(NEKKER, state.def(copy).id());
        assertEquals(1, state.power(copy), "a base copy, not played: no Thrive from it");
        play(state, 4, Row.MELEE);
        assertEquals(1, state.power(0), "the opponent's play");
        play(state, 1, Row.MELEE);
        assertEquals(List.of(2, 2), List.of(state.power(0), state.power(copy)), "Thrive");
        play(state, 5, Row.MELEE);
        play(state, 2, Row.MELEE);
        assertEquals(2, state.power(0), "not higher");
    }

    @Test
    void ghoulConsumesABronzeUnitFromItsGraveyardOnTheMeleeRow() {
        // p0: 0 ghoul, 1, graveyard 2 (4), 3 gold (6), 4 special | p1: 5
        var given = Given.state().hand(0, card(GHOUL), unit(1, 1))
                .graveyard(0, unit(2, 4), unit(3, 6, Faction.NORTHERN_REALMS, CardColor.GOLD, 8), special(4))
                .hand(1, unit(5, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(2), options(melee));
        choose(melee, 2);
        assertEquals(Zone.BANISHED, melee.zoneOf(2));
        assertEquals(2 + 4, melee.power(0));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.pendingChoice().isEmpty(), "Deploy (Melee) only");
    }

    @Test
    void slyzardConsumesAUnitOnItsRowWithItsCurrentPower() {
        // p0: 0 slyzard melee, 1 (3) melee, 2 (7) ranged, 3 | p1: 4
        var state = Given.state().melee(0, card(SLYZARD), unit(1, 3)).ranged(0, unit(2, 7)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setPower(1, 5);
        state.setCharges(0, -1);
        order(state, 0);
        assertEquals(List.of(1), options(state), "this row, not self");
        choose(state, 1);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
        assertEquals(4 + 5, state.power(0));
        assertFalse(canUseOrder(state, 0), "Cooldown");
    }

    @Test
    void fogletLeavesFogOnTheOppositeRow() {
        // p0: 0 foglet ranged, 1 griffin, 2 | p1: 3
        var state = Given.state().ranged(0, card(FOGLET)).hand(0, card(GRIFFIN), unit(2, 1)).hand(1, unit(3, 1)).build();
        play(state, 1, Row.RANGED);
        choose(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        assertEquals(Optional.of(RowEffect.FOG), state.rowEffect(1, Row.RANGED));
        assertTrue(state.rowEffect(1, Row.MELEE).isEmpty());
        assertTrue(state.rowEffect(0, Row.RANGED).isEmpty());
    }

    @Test
    void bridgeTrollBoostsTheLowestAllyWhenItDies() {
        // p0: 0 troll melee, 1 (5) melee, 2 (2) ranged, 3 griffin, 4 | p1: 5
        var state = Given.state().melee(0, card(BRIDGE_TROLL), unit(1, 5)).ranged(0, unit(2, 2))
                .hand(0, card(GRIFFIN), unit(4, 1)).hand(1, unit(5, 1)).build();
        play(state, 3, Row.MELEE);
        assertEquals(List.of(0, 1), options(state));
        choose(state, 0);
        assertEquals(2 + 4, state.power(2));
        assertEquals(5, state.power(1));
    }

    @Test
    void rotfiendDamagesARandomEnemyWhenItDies() {
        // p0: 0 rotfiend melee, 1 griffin, 2 | p1: 3 (8) melee, 4
        var state = Given.state().melee(0, card(ROTFIEND)).hand(0, card(GRIFFIN), unit(2, 1)).melee(1, unit(3, 8))
                .hand(1, unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 0);
        assertEquals(8 - 5, state.power(3));
    }

    @Test
    void celaenoHarpyConsumesAnAllyAndLaysAnEggWhenBonded() {
        // p0: 0 harpy, 1 (3) melee, 2 | p1: 3
        var alone = Given.state().hand(0, card(CELAENO_HARPY)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(alone, 0, Row.MELEE);
        assertEquals(List.of(1), options(alone));
        choose(alone, 1);
        assertEquals(4 + 3, alone.power(0));
        assertEquals(1, alone.zoneSize(0, Zone.MELEE), "no egg");

        // p0: 0 harpy, 1 harpy melee, 2 (3) melee, 3 | p1: 4; the egg is the newest instance
        var bonded = Given.state().hand(0, card(CELAENO_HARPY)).melee(0, card(CELAENO_HARPY), unit(2, 3))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        play(bonded, 0, Row.MELEE);
        assertEquals(List.of(1, 2), options(bonded), "the egg is not on the menu");
        choose(bonded, 2);
        assertEquals(4 + 3, bonded.power(0));
        int egg = bonded.instanceCount() - 1;
        assertEquals(HARPY_EGG, bonded.def(egg).id());
        assertEquals(List.of(1, 0, egg), List.of(bonded.cardAt(0, Zone.MELEE, 0), bonded.cardAt(0, Zone.MELEE, 1),
                bonded.cardAt(0, Zone.MELEE, 2)));
    }

    @Test
    void harpyEggHatchesADoomedHarpy() {
        // p0: 0 egg melee, 1 griffin, 2 | p1: 3; the harpy is the newest instance
        var state = Given.state().melee(0, card(HARPY_EGG)).hand(0, card(GRIFFIN), unit(2, 1)).hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        int harpy = state.instanceCount() - 1;
        assertEquals(HARPY, state.def(harpy).id());
        assertEquals(Zone.MELEE, state.zoneOf(harpy));
        assertEquals(6, state.power(harpy));
        assertTrue(state.hasStatus(harpy, Status.DOOMED));
    }

    @Test
    void consumingADoomedTokenBanishesItAndCountsItsPower() {
        // p0: 0 harpy, 1 harpy token (6) melee, 2 | p1: 3
        var state = Given.state().hand(0, card(CELAENO_HARPY)).melee(0, card(HARPY)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.addStatus(1, Status.DOOMED);
        state.setPower(1, 8);
        play(state, 0, Row.MELEE);
        choose(state, 1);
        assertEquals(Zone.BANISHED, state.zoneOf(1));
        assertEquals(4 + 8, state.power(0));
    }

    @Test
    void vranWarriorGrowsForUnitsDestroyedDuringItsControllersTurn() {
        // p0: 0 vran melee, 1 (1) melee, 2 toad prince, 3 | p1: 4 (2) melee, 5 (3) melee, 6 dive, 7
        var state = Given.state().melee(0, card(VRAN_WARRIOR), unit(1, 1)).hand(0, card(TOAD_PRINCE), unit(3, 1))
                .melee(1, unit(4, 2), unit(5, 3)).hand(1, card(PREDATORY_DIVE), unit(7, 1)).build();
        play(state, 2, Row.MELEE);
        choose(state, 4);
        assertEquals(4 + 1, state.power(0), "an enemy died during its turn");
        special(state, 6);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(5));
        assertEquals(5, state.power(0), "the opponent's turn");
    }

    @Test
    void griffinDestroysAUnitOnItsRowOrItself() {
        // p0: 0 griffin, 1 (3) melee, 2 | p1: 3
        var given = Given.state().hand(0, card(GRIFFIN)).melee(0, unit(1, 3)).hand(0, unit(2, 1)).hand(1, unit(3, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(1), options(melee));
        choose(melee, 1);
        assertEquals(Zone.GRAVEYARD, melee.zoneOf(1));
        assertEquals(Zone.MELEE, melee.zoneOf(0));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.pendingChoice().isEmpty());
        assertEquals(Zone.GRAVEYARD, ranged.zoneOf(0), "no targets: destroy self");
        assertEquals(Zone.MELEE, ranged.zoneOf(1));
    }

    @Test
    void hideousFeastDamagesAnEnemyAndBoostsAnAlly() {
        // p0: 0 feast, 1 (4) melee, 2 | p1: 3 (5) melee, 4
        var state = Given.state().hand(0, card(HIDEOUS_FEAST)).melee(0, unit(1, 4)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        assertEquals(2, state.power(3));
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(7, state.power(1));
    }

    @Test
    void predatoryDiveDestroysEachPlayersLowestUnit() {
        // p0: 0 dive, 1 (3) melee, 2 (2) ranged, 3 | p1: 4 (6) melee, 5 (1) melee, 6
        var state = Given.state().hand(0, card(PREDATORY_DIVE)).melee(0, unit(1, 3)).ranged(0, unit(2, 2))
                .hand(0, unit(3, 1)).melee(1, unit(4, 6), unit(5, 1)).hand(1, unit(6, 1)).build();
        special(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(5));
        assertEquals(Zone.MELEE, state.zoneOf(1));
        assertEquals(Zone.MELEE, state.zoneOf(4));
    }

    // ---------------------------------------------------------------- golds

    @Test
    void abayaTriggersAnUnlockedAlliedDeathwishAndThrives() {
        // p0: 0 abaya, 1 troll melee, 2 (2) melee, 3 troll Locked melee, 4 (6) | p1: 5, 6
        var state = Given.state().hand(0, card(ABAYA)).melee(0, card(BRIDGE_TROLL), unit(2, 2), card(BRIDGE_TROLL))
                .hand(0, unit(4, 6)).hand(1, unit(5, 1), unit(6, 1)).build();
        state.addStatus(3, Status.LOCK);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state), "units with a Deathwish, not Locked");
        choose(state, 1);
        assertEquals(2 + 4, state.power(2), "the troll's Deathwish ran");
        assertEquals(Zone.MELEE, state.zoneOf(1), "and it stays");
        play(state, 5, Row.MELEE);
        play(state, 4, Row.MELEE);
        assertEquals(4 + 1, state.power(0), "Thrive");
    }

    @Test
    void imperialManticoreTakesTheLowestEnemyWithIt() {
        // p0: 0 manticore melee, 1 griffin, 2 | p1: 3 (5) melee, 4 (2) ranged, 5
        var state = Given.state().melee(0, card(IMPERIAL_MANTICORE)).hand(0, card(GRIFFIN), unit(2, 1))
                .melee(1, unit(3, 5)).ranged(1, unit(4, 2)).hand(1, unit(5, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(4));
        assertEquals(Zone.MELEE, state.zoneOf(3));
    }

    @Test
    void mirunaSeizesASmallEnemyWhenItDies() {
        // p0: 0 miruna melee, 1 griffin, 2 | p1: 3 (7) melee, 4 (4) melee, 5
        var given = Given.state().melee(0, card(MIRUNA)).hand(0, card(GRIFFIN), unit(2, 1))
                .melee(1, unit(3, 7), unit(4, 4)).hand(1, unit(5, 1));
        var state = given.build();
        play(state, 1, Row.MELEE);
        choose(state, 0);
        assertEquals(0, state.sideOf(4), "4 or less power");
        assertEquals(Zone.MELEE, state.zoneOf(4));
        assertEquals(1, state.sideOf(3));

        var big = given.build();
        big.setPower(4, 5);
        play(big, 1, Row.MELEE);
        choose(big, 0);
        assertEquals(1, big.sideOf(4), "nothing small enough");
    }

    @Test
    void werecatSwipesTheOppositeRowOnDeployAndOnDeath() {
        // p0: 0 werecat, 1 griffin, 2 | p1: 3 (5) ranged, 4 (5) ranged, 5 (5) melee, 6, 7
        var state = Given.state().hand(0, card(WERECAT), card(GRIFFIN), unit(2, 1))
                .ranged(1, unit(3, 5), unit(4, 5)).melee(1, unit(5, 5)).hand(1, unit(6, 1), unit(7, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(4, 4, 5), List.of(state.power(3), state.power(4), state.power(5)));
        play(state, 6, Row.MELEE);
        play(state, 1, Row.RANGED);
        choose(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        assertEquals(List.of(3, 3, 5), List.of(state.power(3), state.power(4), state.power(5)), "Deathwish");
    }

    @Test
    void toadPrinceConsumesASmallUnitOfEitherSideOnTheMeleeRow() {
        // p0: 0 toad, 1 (4) melee, 2 (5) melee, 3 | p1: 4 (3) ranged, 5 (6) melee, 6
        var given = Given.state().hand(0, card(TOAD_PRINCE)).melee(0, unit(1, 4), unit(2, 5)).hand(0, unit(3, 1))
                .ranged(1, unit(4, 3)).melee(1, unit(5, 6)).hand(1, unit(6, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(1, 4), options(melee), "4 or less power");
        choose(melee, 4);
        assertEquals(Zone.GRAVEYARD, melee.zoneOf(4));
        assertEquals(3 + 3, melee.power(0));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.pendingChoice().isEmpty(), "Deploy (Melee) only");
    }

    @Test
    void ozzrelEatsFromTheGraveyardItsRowPointsAt() {
        // p0: 0 ozzrel, 1, graveyard 2 (5), 3 special | p1: graveyard 4 (7), 5
        var given = Given.state().hand(0, card(OZZREL), unit(1, 1)).graveyard(0, unit(2, 5), special(3))
                .graveyard(1, unit(4, 7)).hand(1, unit(5, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(4), options(melee), "the opponent's graveyard");
        choose(melee, 4);
        assertEquals(Zone.BANISHED, melee.zoneOf(4));
        assertEquals(1 + 7, melee.power(0));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2), options(ranged), "its own graveyard, units only");
        choose(ranged, 2);
        assertEquals(Zone.BANISHED, ranged.zoneOf(2));
        assertEquals(1 + 5, ranged.power(0));
    }

    @Test
    void kayranIsImmuneAndEatsThreeAlliesOneAfterTheOther() {
        // p0: 0 kayran, 1 (2) melee, 2 (3) melee, 3 (4) ranged, 4 (5) ranged, 5 | p1: 6
        var state = Given.state().hand(0, card(KAYRAN)).melee(0, unit(1, 2), unit(2, 3)).ranged(0, unit(3, 4), unit(4, 5))
                .hand(0, unit(5, 1)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.IMMUNITY));
        assertEquals(List.of(1, 2, 3, 4), options(state));
        choose(state, 1);
        assertEquals(6 + 2, state.power(0), "each meal before the next pick");
        assertEquals(List.of(2, 3, 4), options(state));
        choose(state, 2);
        choose(state, 3);
        assertTrue(state.pendingChoice().isEmpty(), "three");
        assertEquals(6 + 2 + 3 + 4, state.power(0));
        assertEquals(Zone.RANGED, state.zoneOf(4));

        // p0: 0 kayran, 1 (2) melee, 2 | p1: 3
        var hungry = Given.state().hand(0, card(KAYRAN)).melee(0, unit(1, 2)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(hungry, 0, Row.MELEE);
        choose(hungry, 1);
        assertTrue(hungry.pendingChoice().isEmpty(), "no ally left");
        assertEquals(6 + 2, hungry.power(0));
    }

    @Test
    void mourntartBanishesItsGraveyardsUnitsAndGrowsPerUnit() {
        // p0: 0 mourntart, 1, graveyard 2 (3), 3 special, 4 (6) | p1: graveyard 5 (2), 6
        var state = Given.state().hand(0, card(MOURNTART), unit(1, 1)).graveyard(0, unit(2, 3), special(3), unit(4, 6))
                .graveyard(1, unit(5, 2)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.BANISHED, state.zoneOf(2));
        assertEquals(Zone.BANISHED, state.zoneOf(4));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3), "units only");
        assertEquals(Zone.GRAVEYARD, state.zoneOf(5), "its own graveyard only");
        assertEquals(1 + 2, state.power(0));

        // p0: 0 mourntart, 1 | p1: 2
        var empty = Given.state().hand(0, card(MOURNTART), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(empty, 0, Row.MELEE);
        assertEquals(1, empty.power(0));
    }
}
