package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.DANCING_STAR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.STANDARD_BEARER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.ALBA_PIKEMAN;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NilfgaardIronJudgmentCards] (the Iron Judgment set, ADR 0028). Ids: player 0's cards in the order added,
/// then player 1's; created cards follow.
@Tag("data")
class NilfgaardIronJudgmentCardsTest {

    @Test
    void ramonPlaysAnArmouredCopyOfABronzeSoldierFromTheHand() {
        // p0: 0 ramon, 1 pikeman, 2 | p1: 3
        var state = Given.state().hand(0, card(RAMON_TYRCONNEL), card(ALBA_PIKEMAN), unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        choose(state, Row.RANGED.ordinal());
        int copy = state.cardAt(0, Zone.RANGED, 0);
        assertEquals(ALBA_PIKEMAN, state.def(copy).id());
        assertEquals(2, state.armor(copy));
        assertEquals(Zone.HAND, state.zoneOf(1), "the original stays");
    }

    @Test
    void warCouncilPlaysOneOfTheTopThree() {
        // p0: 0 council, 1, deck 2, 3, 4, 5 (top) | p1: 6
        var state = Given.state().hand(0, card(WAR_COUNCIL), unit(1, 1)).deck(0, unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1))
                .hand(1, unit(6, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(5, 4, 3), options(state));
        choose(state, 4);
        choose(state, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, state.zoneOf(4));
        assertTrue(state.hasStatus(0, Status.RESILIENCE));
    }

    @Test
    void warCouncilsOrderPlaysBattlePreparation() {
        // p0: 0 council ranged, 1 (3) melee, 2 | p1: 3
        var state = Given.state().ranged(0, card(WAR_COUNCIL)).melee(0, unit(1, 3)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(List.of(3 + 4, 2), List.of(state.power(1), state.armor(1)));
    }

    @Test
    void ffionDefendsHerRowAndPlaysBattlePreparation() {
        // p0: 0 ffion, 1 | p1: 2
        var state = Given.state().hand(0, card(FFION_VAR_GAERNEL), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.DEFENDER));
        choose(state, 0);
        assertEquals(List.of(1 + 6, 2 + 2), List.of(state.power(0), state.armor(0)), "a Soldier gets 6");
    }

    @Test
    void crossbowmanPingsAgainAtTheEndOfASoldierTurn() {
        // p0: 0 crossbowman, 1 | p1: 2 (5) melee, 3
        var state = Given.state().hand(0, card(ARD_FEAINN_CROSSBOWMAN), unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 2);
        assertEquals(5 - 1 - 1, state.power(2), "Deploy, then the Barricade at the end of the turn");
    }

    @Test
    void lightCavalryHitsTheLastUnitTheOpponentPlayed() {
        // p0: 0 cavalry ranged, 1 | p1: 2 (5), 3 (5), 4
        var state = Given.state().ranged(0, card(ARD_FEAINN_LIGHT_CAVALRY)).hand(0, unit(1, 1))
                .hand(1, unit(2, 5), unit(3, 5), unit(4, 1)).turnOf(1).build();
        play(state, 2, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(4, state.power(2));
    }

    @Test
    void heavyCavalryRidesToTheMeleeRowAtFiveArmor() {
        // p0: 0 cavalry ranged, 1 | p1: 2
        var state = Given.state().ranged(0, card(ARD_FEAINN_HEAVY_CAVALRY)).hand(0, unit(1, 1)).hand(1, unit(2, 1))
                .build();
        state.setArmor(0, 4);
        play(state, 1, Row.MELEE);
        assertEquals(Zone.MELEE, state.zoneOf(0));
        assertTrue(state.armor(0) >= 5);
    }

    @Test
    void heavyCavalryOnTheMeleeRowSpendsItsArmorOnTheNextEnemyUnit() {
        // p0: 0 cavalry melee, 1 | p1: 2 (5), 3
        var state = Given.state().melee(0, card(ARD_FEAINN_HEAVY_CAVALRY)).hand(0, unit(1, 1))
                .hand(1, unit(2, 5), unit(3, 1)).turnOf(1).build();
        state.setArmor(0, 3);
        apply(state, new PlayCard(2, Row.MELEE, 0));
        assertEquals(2, state.power(2));
        assertEquals(0, state.armor(0));
        assertTrue(state.hasStatus(0, Status.LOCK));
    }

    @Test
    void assimilateBoostsForCardsFromOutsideTheStartingDeck() {
        // p0: 0 glynnis (melee), 1 (starting deck), then a created card | p1: 2, 3
        var state = Given.state().melee(0, card(GLYNNIS_AEP_LOERNACH)).hand(0, unit(1, 1)).hand(1, unit(2, 1), unit(3, 1))
                .build();
        int created = state.addInstance(unit(9, 1), 0, Zone.HAND);
        play(state, 1, Row.MELEE);
        assertEquals(4, state.power(0), "a starting-deck card does nothing");
        play(state, 2, Row.MELEE);
        play(state, created, Row.MELEE);
        assertEquals(6, state.power(0));
    }

    @Test
    void ardFeainnTortoiseBoostsTheStrongestEnemyWhenExposed() {
        // p0: 0 tortoise (melee, armor 2), 1 | p1: 2 (6) melee, 3 dancing star, 4
        var state = Given.state().melee(0, card(ARD_FEAINN_TORTOISE)).hand(0, unit(1, 1)).melee(1, unit(2, 6))
                .hand(1, card(DANCING_STAR), unit(4, 1)).build();
        play(state, 1, Row.RANGED);
        special(state, 3);
        choose(state, 0);
        assertEquals(7 - 1, state.power(0));
        assertEquals(6 + 3, state.power(2), "a drawback: the opponent's strongest unit grows");
    }

    @Test
    void battlePreparationFavoursSoldiers() {
        // p0: 0 prep, 1 standard bearer (Soldier) melee | p1: 2
        var state = Given.state().hand(0, card(BATTLE_PREPARATION)).melee(0, card(STANDARD_BEARER)).hand(1, unit(2, 1))
                .build();
        int base = state.power(1);
        special(state, 0);
        choose(state, 1);
        assertEquals(base + 6, state.power(1));
        assertEquals(2, state.armor(1));
    }
}
