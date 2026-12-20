package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.cards.script.monsters.MonstersTokenCards;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.IRON_FALCON_INFANTRY;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.WITCHER_STUDENT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.ALBA_PIKEMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardUroborosCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NilfgaardUroborosCards] (the Uroboros set, ADR 0030). Ids: player 0's cards in the order added, then
/// player 1's; created cards follow.
@Tag("data")
class NilfgaardUroborosCardsTest {

    @Test
    void abductionPlaysANonStartingUnitFromTheEnemyDeckWithTheBoost() {
        // p0: 0 abduction, 1 (2) melee, 2 | p1: deck 3, 4; then a falcon created into p1's deck
        var state = Given.state().hand(0, card(ABDUCTION), unit(2, 1)).melee(0, unit(1, 2)).deck(1, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        int falcon = state.addInstance(card(IRON_FALCON_INFANTRY), 1, Zone.DECK);
        special(state, 0);
        assertEquals(List.of(falcon), options(state), "only cards that weren't in the starting deck");
        choose(state, falcon);
        choose(state, Row.MELEE.ordinal());
        assertEquals(0, state.sideOf(falcon));
        assertEquals(4 + 6, state.power(falcon), "cost 4: 6 provisions below the limit of 10");
    }

    @Test
    void sandorShufflesACardOverAndGrowsOnTheEnemyDeck() {
        // p0: 0 sandor, 1, deck 2 | p1: deck 3, 4
        var state = Given.state().hand(0, card(SANDOR_DE_BACCALA), unit(1, 1)).deck(0, unit(2, 1)).deck(1, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(1, state.owner(2));
        assertEquals(Zone.DECK, state.zoneOf(2));
        assertEquals(4 + 1, state.power(0), "a card entered the enemy deck");
    }

    @Test
    void sandorsDroneTakesTheDeckDifference() {
        // p0: 0 sandor melee, 1, deck 2, 3, 4 | p1: deck 5, 6
        var state = Given.state().melee(0, card(SANDOR_DE_BACCALA)).hand(0, unit(1, 1)).deck(0, unit(2, 1), unit(3, 1), unit(4, 1))
                .deck(1, unit(5, 1)).hand(1, unit(6, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        int drone = state.cardAt(1, Zone.DECK, 0);
        assertEquals(MonstersTokenCards.DRONE, state.def(drone).id());
        assertEquals(3 - 2, state.power(drone));
        assertEquals(4 + 1, state.power(0));
    }

    @Test
    void contaminatorBanishesASmallUnitAndSeedsItsCopyUnlessAToken() {
        // p0: 0 contaminator, 1 | p1: 2 falcon (3) melee, 3
        var state = Given.state().hand(0, card(CONTAMINATOR), unit(1, 1)).melee(1, card(IRON_FALCON_INFANTRY))
                .hand(1, unit(3, 1)).build();
        state.setPower(2, 3);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(Zone.BANISHED, state.zoneOf(2));
        assertEquals(IRON_FALCON_INFANTRY, state.def(state.cardAt(1, Zone.DECK, 0)).id());

        var token = Given.state().hand(0, card(CONTAMINATOR), unit(1, 1)).melee(1, card(WITCHER_STUDENT))
                .hand(1, unit(3, 1)).build();
        play(token, 0, Row.MELEE);
        choose(token, 2);
        assertEquals(0, token.zoneSize(1, Zone.DECK));
    }

    @Test
    void baccalaFlanksItselfWithTheFleetAndAMarine() {
        // p0: 0 baccala, 1 | p1: 2
        var state = Given.state().hand(0, card(BACCALA), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(IMPERIAL_FLEET, BACCALA, IMPERIAL_MARINE), List.of(
                state.def(state.cardAt(0, Zone.RANGED, 0)).id(), state.def(state.cardAt(0, Zone.RANGED, 1)).id(),
                state.def(state.cardAt(0, Zone.RANGED, 2)).id()));
    }

    @Test
    void baccalaBoostsTwoAlliesAndSwapsThem() {
        // p0: 0 baccala ranged, 1 (2) melee, 2 (3) ranged, 3 | p1: 4
        var state = Given.state().ranged(0, card(BACCALA)).melee(0, unit(1, 2)).ranged(0, unit(2, 3)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(List.of(4, 5), List.of(state.power(1), state.power(2)));
        assertEquals(List.of(Zone.RANGED, Zone.MELEE), List.of(state.zoneOf(1), state.zoneOf(2)));
    }

    @Test
    void rompallyLocksPoisonsAndSpiesInThatOrder() {
        // p0: 0 rompally, 1 | p1: 2, 3, 4 melee, 5
        var state = Given.state().hand(0, card(ADMIRAL_ROMPALLY), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5), unit(4, 5))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        order(state, 0);
        choose(state, 4);
        choose(state, 2);
        choose(state, 3);
        assertTrue(state.hasStatus(4, Status.LOCK));
        assertTrue(state.hasStatus(2, Status.POISON));
        assertTrue(state.hasStatus(3, Status.SPYING));
        assertEquals(3 + 1, state.power(0), "the turn ended with one status at most on an enemy");
    }

    @Test
    void theCatrionaPoisonsAUnitWithAStatusAndRecharges() {
        // p0: 0 catriona melee, 1 | p1: 2 shielded melee, 3 melee, 4
        var state = Given.state().melee(0, card(THE_CATRIONA)).hand(0, unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.addStatus(2, Status.SHIELD);
        order(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.POISON));
        assertEquals(0, state.charges(0));
        play(state, 1, Row.RANGED);
        assertEquals(1, state.charges(0), "a Charge at the end of the turn (alone, no Flanking double)");
    }

    @Test
    void battleStationsPlaysTwoBronzesAndDrawsTwo() {
        // p0: 0 battle stations, 1, 2 bronze, 3 gold, deck 4, 5, 6 | p1: 7
        var state = Given.state().hand(0, card(BATTLE_STATIONS), unit(1, 1), unit(2, 1),
                        unit(3, 1, Faction.NILFGAARD, CardColor.GOLD, 9))
                .deck(0, unit(4, 1), unit(5, 1), unit(6, 1)).hand(1, unit(7, 1)).build();
        special(state, 0);
        assertEquals(List.of(1, 2), options(state));
        choose(state, 1);
        choose(state, Row.MELEE.ordinal());
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, Row.RANGED.ordinal());
        assertEquals(List.of(3, 6, 5), List.of(state.cards(0, Zone.HAND)[0], state.cards(0, Zone.HAND)[1],
                state.cards(0, Zone.HAND)[2]));
    }

    @Test
    void imperialMarineWalksACardUpTheDeck() {
        // p0: 0 marine, 1, deck 2 (bottom), 3, 4 | p1: 5
        var state = Given.state().hand(0, card(IMPERIAL_MARINE), unit(1, 1)).deck(0, unit(2, 1), unit(3, 1), unit(4, 1))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        order(state, 0);
        choose(state, 2);
        assertEquals(1, state.indexOf(2), "one position up at the end of the turn");
        assertEquals(3, state.power(0));
    }

    @Test
    void rosaAndEdnaSpawnASpyAndKillForADoomedCopy() {
        // p0: 0 rosa, 1 | p1: 2
        var spawn = Given.state().hand(0, card(ROSA_AND_EDNA_VAR_ATTRE), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(spawn, 0, Row.MELEE);
        var offer = options(spawn).getFirst();
        assertEquals(List.of(CardType.UNIT, CardColor.BRONZE, Faction.NORTHERN_REALMS),
                List.of(card(offer).type(), card(offer).color(), card(offer).faction()));
        choose(spawn, offer);
        int spy = spawn.cardAt(1, Zone.MELEE, 0);
        assertEquals(offer, spawn.def(spy).id());
        assertTrue(spawn.hasStatus(spy, Status.SPYING));

        // p0: 0 rosa melee, 1 rompally | p1: 2 student melee, 3
        var kill = Given.state().melee(0, card(ROSA_AND_EDNA_VAR_ATTRE)).hand(0, card(ADMIRAL_ROMPALLY))
                .melee(1, card(WITCHER_STUDENT)).hand(1, unit(3, 1)).build();
        kill.setCharges(0, 1);
        order(kill, 0);
        choose(kill, 2);
        assertEquals(Zone.GRAVEYARD, kill.zoneOf(2), "two unique Aristocrats: 2 damage");
        choose(kill, Row.RANGED.ordinal());
        int copy = kill.cardAt(0, Zone.RANGED, 0);
        assertEquals(WITCHER_STUDENT, kill.def(copy).id());
        assertTrue(kill.hasStatus(copy, Status.DOOMED));
    }

    @Test
    void theDroneIsDoomed() {
        // p0: 0 drone, 1 | p1: 2
        var state = Given.state().hand(0, card(MonstersTokenCards.DRONE), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.DOOMED));
    }

    @Test
    void toxicologistPoisonsTheDeckWithACopy() {
        // p0: 0 toxicologist, 1 | p1: 2 (5) melee, deck 3, 4
        var state = Given.state().hand(0, card(TOXICOLOGIST), unit(9, 1)).melee(1, unit(2, 5)).deck(1, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertTrue(has(state, 2, Infusions.TOXIN));
        assertEquals(2, state.zoneSize(1, Zone.DECK));
        assertEquals(2, state.def(state.cardAt(1, Zone.DECK, 0)).id(), "a base copy at the bottom");
        assertEquals(4, state.power(2), "the copy entered its deck");
    }

    @Test
    void imperialFleetPunishesActiveFlankingOpposite() {
        // p0: 0 fleet (melee), 1 pikeman (melee), 2, 3 | p1: 4 (6) melee, 5, 6
        var state = Given.state().melee(0, card(IMPERIAL_FLEET), card(ALBA_PIKEMAN)).hand(0, unit(2, 1), unit(3, 1))
                .melee(1, unit(4, 6)).hand(1, unit(5, 1), unit(6, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 4);
        play(state, 2, Row.RANGED);
        play(state, 5, Row.RANGED);
        assertEquals(5, state.power(4), "one active Flanking unit faces it (the Fleet only mentions Flanking)");
    }

    private static boolean has(GameState state, int id, int infusion) {
        return (state.infusions(id) & 1 << infusion) != 0;
    }
}
