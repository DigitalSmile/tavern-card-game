package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.DATA;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.LACERATE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.CUTTHROAT;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMasterMirrorCards.SQUIRREL;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralThronebreakerCards.*;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.LEO;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NeutralThronebreakerCards] (the Thronebreaker set, ADR 0032). Ids: player 0's cards in the order added,
/// then player 1's, then the four command-zone cards; created cards follow.
@Tag("data")
class NeutralThronebreakerCardsTest {

    @Test
    void gimpyGerwinHitsEnemiesOfThePlayedUnitsCost() {
        // p0: 0 gerwin melee, 1 (cost 4), 2 | p1: 3 (5, cost 4), 4 (5, cost 5) melee, 5
        var state = Given.state().melee(0, card(GIMPY_GERWIN)).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5), unit(4, 5, Faction.NORTHERN_REALMS, CardColor.BRONZE, 5)).hand(1, unit(5, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(List.of(4, 5), List.of(state.power(3), state.power(4)));
        play(state, 5, Row.MELEE);
        assertEquals(4, state.power(3), "not for the opponent's plays");
    }

    @Test
    void elfAndOnionSoupTradesTwoSameColorAlliesForACreatedUnitOfThatColor() {
        // p0: 0 soup, 1, 2 (3), 3 (3), 4 (gold) melee | p1: 5
        var state = Given.state().hand(0, card(ELF_AND_ONION_SOUP), unit(1, 1))
                .melee(0, unit(2, 3), unit(3, 3), unit(4, 1, Faction.NEUTRAL, CardColor.GOLD, 10)).hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(2, 3), options(state), "the gold unit has no partner");
        choose(state, 2);
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.GRAVEYARD), List.of(state.zoneOf(2), state.zoneOf(3)));
        for (int option : options(state)) {
            var def = DATA.pool().require(option);
            assertEquals(List.of(CardType.UNIT, CardColor.BRONZE), List.of(def.type(), def.color()));
            assertTrue(def.faction() == Faction.NORTHERN_REALMS || def.faction() == Faction.NEUTRAL);
        }
        int picked = options(state).getFirst();
        choose(state, picked);
        choose(state, Row.RANGED.ordinal());
        assertEquals(picked, state.def(state.instanceCount() - 1).id());
    }

    @Test
    void ivoGrowsWithTheCardsPlayedThisRound() {
        // p0: 0 ivo, 1 | p1: 2
        var state = Given.state().hand(0, card(IVO_OF_BELHAVEN), unit(1, 1)).hand(1, unit(2, 1)).build();
        state.recordPlay(0, 1);
        state.recordPlay(0, 1);
        state.recordPlay(1, 2);
        play(state, 0, Row.MELEE);
        assertEquals(1 + 2, state.power(0));
    }

    @Test
    void gasconGrowsWhenTheSecondCopyOfABondedUnitIsPlayed() {
        for (var zone : List.of(Zone.HAND, Zone.DECK, Zone.MELEE)) {
            // p0: 0 gascon (in zone), 1, 2 cutthroats | p1: 3 (5) melee, 4, 5
            var given = Given.state();
            switch (zone) {
                case HAND -> given.hand(0, card(GASCON));
                case DECK -> given.deck(0, card(GASCON));
                default -> given.melee(0, card(GASCON));
            }
            var state = given.hand(0, card(CUTTHROAT), card(CUTTHROAT)).melee(1, unit(3, 5)).hand(1, unit(4, 1), unit(5, 1))
                    .build();
            play(state, 1, Row.MELEE);
            assertEquals(2, state.power(0), "the first copy: " + zone);
            play(state, 4, Row.MELEE);
            play(state, 2, Row.MELEE);
            assertEquals(2 + 3, state.power(0), "the second copy: " + zone);
        }
    }

    @Test
    void countCaldwellCrossesToTheStrongestUnitsRowAndSpies() {
        // p0: 0 caldwell melee, 1 | p1: 2 (12) ranged, 3
        var state = Given.state().melee(0, card(COUNT_CALDWELL)).hand(0, unit(1, 1)).ranged(1, unit(2, 12))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.RANGED);
        assertEquals(List.of(1, Zone.RANGED), List.of(state.sideOf(0), state.zoneOf(0)));
        assertTrue(state.hasStatus(0, Status.SPYING));

        // p0: 0 (12) melee, 1 | p1: 2 caldwell (Spying) ranged, 3
        var back = Given.state().melee(0, unit(0, 12)).hand(0, unit(1, 1)).ranged(1, card(COUNT_CALDWELL))
                .hand(1, unit(3, 1)).turnOf(1).build();
        back.addStatus(2, Status.SPYING);
        play(back, 3, Row.MELEE);
        assertEquals(List.of(0, Zone.MELEE), List.of(back.sideOf(2), back.zoneOf(2)));
        assertFalse(back.hasStatus(2, Status.SPYING));
    }

    @Test
    void straysOfSpallaSwapAGoldForABronzeUnlessBonded() {
        // p0: 0 strays, 1 (gold), 2, deck 3 (bronze), 4 (gold, top) | p1: 5
        var gold = unit(1, 1, Faction.NEUTRAL, CardColor.GOLD, 9);
        var state = Given.state().hand(0, card(STRAYS_OF_SPALLA), gold, unit(2, 1))
                .deck(0, unit(3, 1), unit(4, 1, Faction.NEUTRAL, CardColor.GOLD, 9)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        assertEquals(List.of(Zone.DECK, Zone.HAND, Zone.DECK), List.of(state.zoneOf(1), state.zoneOf(3), state.zoneOf(4)));
        assertEquals(4 + 4, state.power(0));

        // p0: 0 strays melee, 1 strays, 2 (gold), deck 3 | p1: 4
        var bonded = Given.state().melee(0, card(STRAYS_OF_SPALLA)).hand(0, card(STRAYS_OF_SPALLA), gold)
                .deck(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        play(bonded, 1, Row.MELEE);
        assertTrue(bonded.pendingChoice().isEmpty());
        assertEquals(List.of(8, Zone.HAND, Zone.DECK), List.of(bonded.power(1), bonded.zoneOf(2), bonded.zoneOf(3)));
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
}
