package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.BASILISK_VENOM;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.CEREMONIAL_DAGGER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.CRYSTAL_SKULL;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.CURSED_SCROLL;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.ENCHANTED_ARMOR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.MAGIC_LAMP;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMerchantsOfOfirCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMerchantsOfOfirCards.ENGINEERING_SOLUTION;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NeutralMerchantsOfOfirCards] (the Merchants of Ofir set, ADR 0033). Ids: player 0's cards in the order
/// added, then player 1's, then the four command-zone cards; created cards follow.
@Tag("data")
class NeutralMerchantsOfOfirCardsTest {

    @Test
    void radeyahSpawnsTheFactionStratagemFromMeleeWithASingletonDeck() {
        // p0: 0 radeyah, 1 | p1: 2
        var state = Given.state().hand(0, card(RADEYAH), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        int stratagem = state.cardAt(0, Zone.MELEE, 1);
        assertEquals(ENGINEERING_SOLUTION, state.def(stratagem).id());
        assertEquals(1, state.charges(stratagem));

        // p0: 0 radeyah, 1, 2 (a duplicate of 1) | p1: 3
        var duplicates = Given.state().hand(0, card(RADEYAH), unit(1, 1), unit(1, 1)).hand(1, unit(3, 1)).build();
        play(duplicates, 0, Row.MELEE);
        assertEquals(1, duplicates.zoneSize(0, Zone.MELEE));
    }

    @Test
    void radeyahCreatesANeutralStratagemFromRanged() {
        // p0: 0 radeyah, 1 | p1: 2
        var state = Given.state().hand(0, card(RADEYAH), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        var neutral = Set.of(BASILISK_VENOM, CRYSTAL_SKULL, ENCHANTED_ARMOR, CURSED_SCROLL, CEREMONIAL_DAGGER, MAGIC_LAMP);
        assertEquals(3, options(state).size());
        assertTrue(neutral.containsAll(options(state)));
        int picked = options(state).getFirst();
        choose(state, picked);
        assertEquals(picked, state.def(state.cardAt(0, Zone.RANGED, 1)).id());
    }

    @Test
    void mattaHuuriGivesTheOpponentTheirCheapestAndYouYourDearestCard() {
        // p0: 0 matta, 1, deck 2 (cost 4), 3 (cost 10) | p1: deck 4 (cost 6), 5 (cost 4), 6
        var state = Given.state().hand(0, card(MATTA_HUURI), unit(1, 1))
                .deck(0, unit(2, 1), unit(3, 1, Faction.NORTHERN_REALMS, CardColor.GOLD, 10))
                .deck(1, unit(4, 1, Faction.NORTHERN_REALMS, CardColor.BRONZE, 6), unit(5, 1)).hand(1, unit(6, 1)).build();
        var melee = state.copy();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(Zone.HAND, Zone.DECK, Zone.HAND, Zone.DECK),
                List.of(state.zoneOf(3), state.zoneOf(2), state.zoneOf(5), state.zoneOf(4)));
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(Zone.DECK, Zone.DECK), List.of(melee.zoneOf(3), melee.zoneOf(5)));
    }

    @Test
    void dullaAndRunewrightSpawnTheTreasureTogether() {
        // p0: 0 runewright melee, 1 dulla, 2 | p1: 3
        var state = Given.state().melee(0, card(RUNEWRIGHT)).hand(0, card(DULLA_KHAMANNI), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(DESERT_TREASURE, state.def(state.cardAt(0, Zone.MELEE, 2)).id());

        // p0: 0 dulla, 1 | p1: 2
        var alone = Given.state().hand(0, card(DULLA_KHAMANNI), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(alone, 0, Row.MELEE);
        assertEquals(1, alone.zoneSize(0, Zone.MELEE));
    }

    @Test
    void desertTreasurePlaysARandomLegendaryUnit() {
        // p0: 0 treasure melee, 1 | p1: 2
        var state = Given.state().melee(0, card(DESERT_TREASURE)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, Row.RANGED.ordinal());
        var def = state.def(state.instanceCount() - 1);
        assertEquals(List.of(CardType.UNIT, Rarity.LEGENDARY), List.of(def.type(), def.rarity()));
        assertEquals(Zone.RANGED, state.zoneOf(state.instanceCount() - 1));
    }

    @Test
    void ofiriMerchantSwapsTheTopCardsOfBothDecks() {
        // p0: 0 merchant, 1, deck 2 | p1: deck 3, 4
        var state = Given.state().hand(0, card(OFIRI_MERCHANT), unit(1, 1)).deck(0, unit(2, 1)).deck(1, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1, 1, 0, 0), List.of(state.sideOf(2), state.owner(2), state.sideOf(3), state.owner(3)));
        assertEquals(List.of(Zone.DECK, Zone.DECK), List.of(state.zoneOf(2), state.zoneOf(3)));
    }

    @Test
    void saerQuanDamagesByTheNumberOfOwnUnits() {
        var state = Given.state().melee(0, unit(1, 1), unit(2, 1)).hand(0, card(SAER_QUAN), unit(3, 1))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        play(state, 2, Row.RANGED);
        choose(state, 4);
        assertEquals(6, state.power(4), "3 units including Saer'Qu'an");
    }

    @Test
    void kingCobraPoisonsAndTheSecondPoisonKills() {
        // p0: 0 cobra, 1 cobra | p1: 2 (9) board, 3
        var state = Given.state().hand(0, card(KING_COBRA), card(KING_COBRA)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.POISON));
        play(state, 3, Row.MELEE);
        play(state, 1, Row.MELEE);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void maraalPoisonsOnDeployAndWithItsMeleeOrder() {
        // p0: 0 maraal, 1 | p1: 2 (9) board, 3
        var state = Given.state().hand(0, card(MARAAL), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        play(state, 3, Row.MELEE);
        order(state, 0);
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void caravanVanguardBoostsOnMeleeSpawnsOnRangedAndDoesBothWhenBonded() {
        var melee = Given.state().hand(0, card(CARAVAN_VANGUARD), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(melee, 0, Row.MELEE);
        assertEquals(6, melee.power(0));
        assertEquals(1, melee.zoneSize(0, Zone.MELEE));
        var ranged = Given.state().hand(0, card(CARAVAN_VANGUARD), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertEquals(3, ranged.power(0));
        assertEquals(2, ranged.zoneSize(0, Zone.RANGED));
        // p0: 0 vanguard (hand), 1 vanguard (ranged), 2 | p1: 3
        var bonded = Given.state().hand(0, card(CARAVAN_VANGUARD)).ranged(0, card(CARAVAN_VANGUARD))
                .hand(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        play(bonded, 0, Row.MELEE);
        assertEquals(6, bonded.power(0));
        assertEquals(2, bonded.zoneSize(0, Zone.MELEE));
    }

    @Test
    void caravanGuardHitsHarderOnStrongUnits() {
        var state = Given.state().hand(0, card(CARAVAN_GUARD), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(5, state.power(2));
    }
}
