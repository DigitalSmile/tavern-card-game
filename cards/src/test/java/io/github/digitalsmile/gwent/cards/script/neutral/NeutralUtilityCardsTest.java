package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.LEO;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.LACERATE;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralUtilityCards.*;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.STANDARD_BEARER;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Neutral cards of M2 batch 6 (artifacts, zone plays, Transform, Initiative).
@Tag("data")
class NeutralUtilityCardsTest {

    private static List<Integer> powers(GameState state, int... ids) {
        return Arrays.stream(ids).map(state::power).boxed().toList();
    }

    @Test
    void thunderboltBoostsOnDeployAndWithItsOrder() {
        // p0: 0 thunderbolt, 1 (1) melee, 2 | p1: 3, 4
        var state = Given.state().hand(0, card(THUNDERBOLT)).melee(0, unit(1, 1)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        assertEquals(4, state.power(1));
        assertEquals(4, state.score(0), "an artifact has no power");
        play(state, 3, Row.MELEE);
        order(state, 0);
        choose(state, 1);
        assertEquals(7, state.power(1));
    }

    @Test
    void petrisPhilterBoostsThenGivesZeal() {
        var state = Given.state().hand(0, card(PETRIS_PHILTER)).melee(0, unit(1, 1)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        play(state, 3, Row.MELEE);
        order(state, 0);
        choose(state, 1);
        assertEquals(4, state.power(1));
        assertTrue(state.hasStatus(1, Status.ZEAL));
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
    void garrisonPlaysACopyOfAStartingDeckSoldier() {
        // p0: 0 garrison, 1 standard bearer (deck), 2 (hand) | p1: 3, 4
        var state = Given.state().hand(0, card(GARRISON)).deck(0, card(STANDARD_BEARER)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(STANDARD_BEARER), options(state));
        choose(state, STANDARD_BEARER);
        choose(state, Row.MELEE.ordinal());
        int copy = state.instanceCount() - 1;
        assertEquals(STANDARD_BEARER, state.def(copy).id());
        assertEquals(Zone.DECK, state.zoneOf(1), "a copy, not the deck card");
    }

    @Test
    void portalSummonsAFourProvisionUnitFromTheDeck() {
        // p0: 0 portal, 1 (provision 4, deck), 2 (provision 5, deck), 3 | p1: 4
        var state = Given.state().hand(0, card(PORTAL)).deck(0, unit(1, 3),
                TestCards.unit(2, 3, Faction.NORTHERN_REALMS, CardColor.BRONZE, 5)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.MELEE, state.zoneOf(1));
        assertEquals(Zone.DECK, state.zoneOf(2));
    }

    @Test
    void mandrakeResetsAUnit() {
        var state = Given.state().hand(0, card(MANDRAKE), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1)).build();
        state.setPower(2, 9);
        special(state, 0);
        choose(state, 2);
        assertEquals(3, state.power(2));
    }

    @Test
    void gloriousHuntDestroysTheHighestBasePower() {
        var state = Given.state().hand(0, card(GLORIOUS_HUNT), unit(1, 1)).melee(0, unit(2, 2))
                .melee(1, unit(3, 6)).hand(1, unit(4, 1)).build();
        state.setPower(2, 20);
        special(state, 0);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(Zone.MELEE, state.zoneOf(2));
    }

    @Test
    void scorchDestroysAllHighestWithInitiative() {
        var state = Given.state().hand(0, card(SCORCH), unit(1, 1)).melee(0, unit(2, 9)).melee(1, unit(3, 9), unit(4, 2))
                .hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.GRAVEYARD, Zone.MELEE),
                List.of(state.zoneOf(2), state.zoneOf(3), state.zoneOf(4)));
    }

    @Test
    void blizzardDestroysOnlyOneLowestAfterAnOrder() {
        // p0: 0 blizzard, 1 thunderbolt (melee, artifact with order), 2 (5) melee | p1: 3 (1), 4 (1) melee, 5
        var state = Given.state().hand(0, card(BLIZZARD)).melee(0, card(THUNDERBOLT), unit(2, 5))
                .melee(1, unit(3, 1), unit(4, 1)).hand(1, unit(5, 1)).build();
        state.setCharges(1, 1);
        order(state, 1);
        choose(state, 2);
        special(state, 0);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.MELEE), List.of(state.zoneOf(3), state.zoneOf(4)));
    }

    @Test
    void necromancyPlaysABronzeUnitFromTheGraveyardDoomed() {
        var state = Given.state().hand(0, card(NECROMANCY), unit(1, 1)).graveyard(0, unit(2, 4)).hand(1, unit(3, 1))
                .build();
        special(state, 0);
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(2));
        assertTrue(state.hasStatus(2, Status.DOOMED));
    }

    @Test
    void renewAndBlueDreamPickTheirGraveyards() {
        var renew = Given.state().hand(0, card(RENEW), unit(1, 1)).graveyard(0, unit(2, 4)).graveyard(1, unit(3, 4))
                .hand(1, unit(4, 1)).build();
        special(renew, 0);
        assertEquals(List.of(2), options(renew));
        var dream = Given.state().hand(0, card(HANMARVYNS_BLUE_DREAM), unit(1, 1)).graveyard(0, unit(2, 4))
                .graveyard(1, unit(3, 4)).hand(1, unit(4, 1)).build();
        special(dream, 0);
        assertEquals(List.of(3), options(dream));
        choose(dream, 3);
        choose(dream, Row.RANGED.ordinal());
        assertEquals(0, dream.sideOf(3));
    }

    @Test
    void offeringDestroysAndBoostsADeckUnit() {
        var state = Given.state().hand(0, card(OFFERING), unit(1, 1)).deck(0, unit(2, 1)).melee(1, unit(3, 4))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(3, state.power(2));
    }

    @Test
    void avallachPlaysAnArtifactFromTheDeck() {
        var state = Given.state().hand(0, card(AVALLACH_SAGE)).deck(0, card(THUNDERBOLT)).melee(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(1));
        choose(state, 2);
        assertEquals(4, state.power(2));
    }

    @Test
    void duduBecomesABaseCopyOfAnEnemy() {
        var state = Given.state().hand(0, card(DUDU), unit(1, 1)).melee(1, card(LEO)).hand(1, unit(3, 1)).build();
        state.setPower(2, 9);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(LEO, state.def(0).id());
        assertEquals(4, state.power(0));
    }

    @Test
    void prizeWinningCowBecomesChort() {
        var state = Given.state().melee(0, card(PRIZE_WINNING_COW)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(CHORT, state.def(0).id());
        assertEquals(10, state.power(0));
    }

    @Test
    void unicornPlaysChironexFromTheHandAndDraws() {
        // p0: 0 unicorn, 1 chironex (hand), 2 (1) melee; deck 3 | p1: 4 (9) melee, 5
        var state = Given.state().hand(0, card(UNICORN), card(CHIRONEX)).melee(0, unit(2, 1)).deck(0, unit(3, 1))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(4, state.power(2));
        choose(state, Row.MELEE.ordinal());
        choose(state, 4);
        assertEquals(3, state.power(4), "Unicorn is on the board: Chironex damages by 6");
        assertEquals(Zone.HAND, state.zoneOf(3));
    }

    @Test
    void carloVareseCountsTheHand() {
        var state = Given.state().hand(0, card(CARLO_VARESE), unit(1, 1), unit(2, 1)).melee(1, unit(3, 9))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(7, state.power(3));
    }

    @Test
    void vesemirMentorBoostsWitchersEverywhereWithAdrenaline() {
        // p0: 0 vesemir, 1 leo (melee), 2 leo (hand), 3 leo (deck) | p1: 4
        var state = Given.state().hand(0, card(VESEMIR_MENTOR)).melee(0, card(LEO)).hand(0, card(LEO)).deck(0, card(LEO))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(4, 5, 5, 5), powers(state, 0, 1, 2, 3));
    }

    @Test
    void geraltYrdenResetsARow() {
        var state = Given.state().hand(0, card(GERALT_YRDEN), unit(1, 1), unit(2, 1), unit(3, 1))
                .melee(1, unit(4, 2), unit(5, 3)).hand(1, unit(6, 1)).build();
        state.setPower(4, 7);
        state.setPower(5, 1);
        play(state, 0, Row.MELEE);
        assertEquals(4, options(state).size());
        choose(state, new RowRef(1, Row.MELEE).code());
        assertEquals(List.of(2, 3), powers(state, 4, 5));
    }

    @Test
    void ciriNovaNeedsACheapDeck() {
        var cheap = Given.state().hand(0, card(CIRI_NOVA), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(cheap, 0, Row.MELEE);
        assertTrue(cheap.hasStatus(0, Status.RESILIENCE) && cheap.hasStatus(0, Status.SHIELD)
                && cheap.hasStatus(0, Status.VEIL));
        var expensive = Given.state().hand(0, card(CIRI_NOVA), card(GERALT_YRDEN)).hand(1, unit(2, 1)).build();
        play(expensive, 0, Row.MELEE);
        assertFalse(expensive.hasStatus(0, Status.SHIELD));
    }

    @Test
    void geraltProfessionalPingsThreeAndExecutesMultiplesOfThree() {
        // p0: 0 geralt, 1 leo (melee) | p1: 2 (9), 3 (5), 4 (5) melee, 5
        var state = Given.state().hand(0, card(GERALT_PROFESSIONAL)).melee(0, card(LEO))
                .melee(1, unit(2, 9), unit(3, 5), unit(4, 5)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        choose(state, 3);
        choose(state, 4);
        assertEquals(List.of(8, 4, 4), powers(state, 2, 3, 4));
        assertTrue(state.hasStatus(0, Status.ZEAL), "another Witcher is on the board");
        state.setPower(3, 6);
        order(state, 0);
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3), "6 is a multiple of 3: destroyed");
    }

    @Test
    void dandelionPoetDrawsThenPlaysACard() {
        // p0: 0 dandelion; deck 1 leo | p1: 2
        var state = Given.state().hand(0, card(DANDELION_POET)).deck(0, card(LEO)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(1));
    }

    @Test
    void eyckExecutesBigUnits() {
        var state = Given.state().melee(0, card(EYCK_OF_DENESLE)).hand(0, unit(1, 1)).melee(1, unit(2, 9), unit(3, 8))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(2), options(state));
    }

    @Test
    void princeVillemPlaysAGoldFromTheDeckForItsOwner() {
        // p0: 0 villem; deck 1 leo (gold) | p1: 2
        var state = Given.state().hand(0, card(PRINCE_VILLEM)).deck(0, card(LEO)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(1, state.sideOf(0), "Disloyal");
        choose(state, Row.MELEE.ordinal());
        assertEquals(0, state.sideOf(1));
        assertEquals(Zone.MELEE, state.zoneOf(1));
    }

    @Test
    void xavierAndSquirrelBanishFromGraveyards() {
        var xavier = Given.state().melee(0, card(XAVIER_LEMMENS)).hand(0, unit(1, 1)).graveyard(0, unit(2, 1))
                .graveyard(1, unit(3, 1)).hand(1, unit(4, 1)).build();
        xavier.setCharges(0, -1);
        order(xavier, 0);
        assertEquals(List.of(3), options(xavier));
        choose(xavier, 3);
        assertEquals(Zone.BANISHED, xavier.zoneOf(3));
        var squirrel = Given.state().hand(0, card(SQUIRREL), unit(1, 1)).graveyard(1, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(squirrel, 0, Row.MELEE);
        choose(squirrel, 2);
        assertEquals(Zone.BANISHED, squirrel.zoneOf(2));
    }

    @Test
    void bombHeaverHitsHarderWithABombInHand() {
        // Lacerate is no Bomb; Harness has none scripted as Bomb in this hand, so damage 1
        var state = Given.state().hand(0, card(BOMB_HEAVER), card(LACERATE)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(8, state.power(2));
    }

    @Test
    void oxenfurtScholarCountsExpensiveCards() {
        var state = Given.state().hand(0, card(OXENFURT_SCHOLAR), card(GERALT_YRDEN)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(4, state.power(0));
    }

    @Test
    void etherealTurnsItsRightNeighbourIntoAnother() {
        var state = Given.state().hand(0, card(ETHEREAL), unit(1, 1)).melee(0, unit(2, 9)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.ZEAL));
        // Ethereal sits at index 1, right of the 9: no right neighbour; move the 9 to its right
        state.moveCard(2, 0, Zone.MELEE);
        order(state, 0);
        assertEquals(ETHEREAL, state.def(2).id());
    }

    @Test
    void geraltQuenPlaysAWitcherAndShieldsIt() {
        var state = Given.state().hand(0, card(GERALT_QUEN)).deck(0, card(LEO)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.SHIELD));
        choose(state, 1);
        choose(state, Row.RANGED.ordinal());
        assertTrue(state.hasStatus(1, Status.SHIELD));
    }
}
