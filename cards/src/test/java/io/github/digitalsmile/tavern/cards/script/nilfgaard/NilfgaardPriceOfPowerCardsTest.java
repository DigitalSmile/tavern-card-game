package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.state.GameState;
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
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.DIMERITIUM_BOMB;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.COW_CARCASS;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.THE_GUARDIAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.BUHURT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardPriceOfPowerCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardWayOfTheWitcherCards.VIPER_WITCHER_ADEPT;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NilfgaardPriceOfPowerCards] (the Price of Power set, ADR 0029). Ids: player 0's cards in the order added,
/// then player 1's; created cards follow.
@Tag("data")
class NilfgaardPriceOfPowerCardsTest {

    @Test
    void rienceSendsADeckUnitToTheGraveyardAndKillsItsMatch() {
        // p0: 0 rience, 1, deck 2 (4), 3 (6) top | p1: 4 (6) melee, 5 (4) melee, 6
        var state = Given.state().hand(0, card(RIENCE), unit(1, 1)).deck(0, unit(2, 4), unit(3, 6))
                .melee(1, unit(4, 6), unit(5, 4)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(3, 2), options(state));
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(List.of(4), options(state), "power 6");
        choose(state, 4);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(4));
    }

    @Test
    void rienceSetsAUnitToTheDeckSize() {
        // p0: 0 rience melee, 1, deck 2, 3, 4 | p1: 5 (9) melee, 6
        var state = Given.state().melee(0, card(RIENCE)).hand(0, unit(1, 1)).deck(0, unit(2, 1), unit(3, 1), unit(4, 1))
                .melee(1, unit(5, 9)).hand(1, unit(6, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 5);
        assertEquals(3, state.power(5));
    }

    @Test
    void deadMansTongueBanishesOneOrTwoAndBoostsByTheirCost() {
        // p0: 0 tongue, 1 (2) melee, deck 2 bronze cost 4, 3 bronze cost 5, 4 gold cost 9 | p1: 5
        var state = Given.state().hand(0, card(DEAD_MANS_TONGUE)).melee(0, unit(1, 2))
                .deck(0, cost(2, CardColor.BRONZE, 4), cost(3, CardColor.BRONZE, 5), cost(4, CardColor.GOLD, 9))
                .hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertEquals(List.of(3), options(state), "another bronze");
        choose(state, 3);
        choose(state, 1);
        assertEquals(2 + 4 + 5, state.power(1));

        var gold = Given.state().hand(0, card(DEAD_MANS_TONGUE)).melee(0, unit(1, 2))
                .deck(0, cost(2, CardColor.BRONZE, 4), cost(3, CardColor.GOLD, 9)).hand(1, unit(4, 1)).build();
        special(gold, 0);
        choose(gold, 3);
        choose(gold, 1);
        assertEquals(2 + 9, gold.power(1));
        assertEquals(Zone.DECK, gold.zoneOf(2));
    }

    @Test
    void blightmakerTopsAMageAssassinWhoJumpsOut() {
        // p0: 0 blightmaker, 1, deck 2 assassin, 3 | p1: 4 (5) melee, 5
        var state = Given.state().hand(0, card(BLIGHTMAKER), unit(1, 1)).deck(0, card(MAGE_ASSASSIN), unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertTrue(state.zoneOf(2).isRow(), "moved to the top during its owner's turn");
        assertEquals(3, state.power(4), "the Assassin's 2 damage");
        assertTrue(onBoard(state, 0, THE_GUARDIAN), "a Mage: The Guardian");
    }

    @Test
    void blightmakerTopsASpecialAndPlaysACowCarcass() {
        // p0: 0 blightmaker, 1, deck 2 bomb, 3 | p1: 4
        var state = Given.state().hand(0, card(BLIGHTMAKER), unit(1, 1)).deck(0, card(DIMERITIUM_BOMB), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(2, state.cardAt(0, Zone.DECK, state.zoneSize(0, Zone.DECK) - 1));
        choose(state, Row.RANGED.ordinal());
        int carcass = state.instanceCount() - 1;
        assertEquals(COW_CARCASS, state.def(carcass).id());
        assertEquals(List.of(1, Zone.RANGED), List.of(state.sideOf(carcass), state.zoneOf(carcass)), "Disloyal: the enemy side");
    }

    @Test
    void masterOfPuppetsSeizesABronzeAndCrossesOver() {
        // p0: 0 puppets melee, 1 | p1: 2 bronze melee, 3
        var state = Given.state().melee(0, card(MASTER_OF_PUPPETS)).hand(0, unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 2);
        assertEquals(0, state.sideOf(2));
        assertEquals(1, state.sideOf(0));
    }

    @Test
    void thaneddTurncoatHitsSpiesAndCoolsDownOnNewOnes() {
        // p0: 0 turncoat melee, 1 turncoat, 2 | p1: 3 (5) melee, 4 (5) melee, 5
        var state = Given.state().melee(0, card(THANEDD_TURNCOAT)).hand(0, card(THANEDD_TURNCOAT), unit(2, 1))
                .melee(1, unit(3, 5), unit(4, 5)).hand(1, unit(5, 1)).build();
        state.setCharges(0, -1);
        state.setCooldown(0, 1);
        assertFalse(canUseOrder(state, 0));
        play(state, 1, Row.MELEE);
        choose(state, 3);
        assertTrue(state.hasStatus(3, Status.SPYING));
        assertEquals(0, state.cooldown(0), "an enemy gained Spying");
        order(state, 0);
        assertEquals(List.of(3), options(state), "Conspiracy: spies only");
        choose(state, 3);
        assertEquals(4, state.power(3));
    }

    @Test
    void lydiaCreatesAnOpposingSpecialOrReplaysOneFromTheirGraveyard() {
        // p0: 0 lydia, 1 | p1: 2
        var create = Given.state().hand(0, card(LYDIA_VAN_BREDEVOORT), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(create, 0, Row.MELEE);
        var offers = options(create);
        assertEquals(3, offers.size());
        for (int cardId : offers) {
            var def = card(cardId);
            assertEquals(List.of(CardType.SPECIAL, CardColor.BRONZE, Faction.NORTHERN_REALMS),
                    List.of(def.type(), def.color(), def.faction()), "the test leader is Northern Realms");
        }

        // p0: 0 lydia, 1 | p1: 2 bomb graveyard, 3 (6) melee, 4
        var replay = Given.state().hand(0, card(LYDIA_VAN_BREDEVOORT), unit(1, 1)).graveyard(1, card(DIMERITIUM_BOMB))
                .melee(1, unit(3, 6)).hand(1, unit(4, 1)).build();
        play(replay, 0, Row.RANGED);
        assertEquals(List.of(2), options(replay));
        choose(replay, 2);
        choose(replay, 3);
        assertEquals(2, replay.power(3));
    }

    @Test
    void imperialPractitionerCopiesTheLastCardOfTheEnemyGraveyardOntoTheDeck() {
        // p0: 0 practitioner melee, 1 | p1: 2, 3 adept graveyard, 4
        var state = Given.state().melee(0, card(IMPERIAL_PRACTITIONER)).hand(0, unit(1, 1))
                .graveyard(1, unit(2, 1), card(VIPER_WITCHER_ADEPT)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        int top = state.cardAt(0, Zone.DECK, state.zoneSize(0, Zone.DECK) - 1);
        assertEquals(VIPER_WITCHER_ADEPT, state.def(top).id());
    }

    @Test
    void illusionistSpawnsAOnePowerCopyUnlessBonded() {
        // p0: 0 illusionist, 1 | p1: 2 adept graveyard, 3
        var state = Given.state().hand(0, card(ILLUSIONIST), unit(1, 1)).graveyard(1, card(VIPER_WITCHER_ADEPT))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        int copy = state.cardAt(0, Zone.MELEE, 1);
        assertEquals(VIPER_WITCHER_ADEPT, state.def(copy).id());
        assertEquals(1, state.power(copy));

        // p0: 0 illusionist melee, 1 illusionist, 2 | p1: 3 adept graveyard, 4
        var bonded = Given.state().melee(0, card(ILLUSIONIST)).hand(0, card(ILLUSIONIST), unit(2, 1))
                .graveyard(1, card(VIPER_WITCHER_ADEPT)).hand(1, unit(4, 1)).build();
        play(bonded, 1, Row.MELEE);
        choose(bonded, 3);
        assertEquals(4, bonded.power(bonded.cardAt(0, Zone.MELEE, 2)), "base power");
    }

    private static CardDef cost(int id, CardColor color, int provision) {
        return TestCards.unit(id, 1, Faction.NILFGAARD, color, provision);
    }

    /// Whether `side` has a card with id `cardId` on the board.
    private static boolean onBoard(GameState state, int side, int cardId) {
        for (var row : Row.values()) {
            for (int id : state.cards(side, row.zone())) {
                if (state.def(id).id() == cardId) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void fercartPlaysASpecialAndMakesSpies() {
        // p0: 0 fercart, 1 buhurt | p1: 2 (1) melee, 3
        var state = Given.state().hand(0, card(FERCART), card(BUHURT)).melee(1, unit(2, 1)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 1);
        choose(state, 2);
        choose(state, 0);
        assertTrue(state.hasStatus(2, Status.SPYING));
    }

    @Test
    void artaudReplaysAUnitHisSideGaveSpyingTo() {
        // p0: 0 artaud, 1 | p1: 2 (spied by p0) melee, 3
        var state = Given.state().hand(0, card(ARTAUD_TERRANOVA), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1))
                .build();
        state.recordSpying(0, 2);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, Row.RANGED.ordinal());
        assertEquals(2, state.def(state.cardAt(0, Zone.RANGED, 0)).id());
    }

    @Test
    void vilgefortzSwapsAGraveyardCardWithAHandCard() {
        // p0: 0 vilgefortz, 1 | p1: graveyard 2, 3
        var state = Given.state().hand(0, card(VILGEFORTZ_RENEGADE), unit(1, 1)).graveyard(1, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(List.of(Zone.HAND, 0, Zone.GRAVEYARD, 1), List.of(state.zoneOf(2), state.owner(2),
                state.zoneOf(1), state.owner(1)));
    }
}
