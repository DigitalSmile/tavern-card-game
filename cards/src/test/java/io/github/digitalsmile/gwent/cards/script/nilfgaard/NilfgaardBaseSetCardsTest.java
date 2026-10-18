package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.event.Event.CardMoved;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardBaseSetCards.*;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards.IMPERIAL_DIPLOMACY;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards.BATTLE_PREPARATION;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards.AUCKES;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards.SERRIT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.special;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Nilfgaard cards of M2 slice 13 (the base set, ADR 0023). Ids: player 0's cards in the order
/// added, then player 1's; created cards follow. Blue Stripes Commando stands in for a bronze
/// Human Soldier without a Deploy.
@Tag("data")
class NilfgaardBaseSetCardsTest {

    // ---------------------------------------------------------------- bronzes

    @Test
    void albaSpearmanCountsTheStatusesNextToEachTarget() {
        // p0: 0 spearman, 1 | p1: 2 (5) Locked, 3 (5), 4 (5) Poisoned and Spying melee, 5
        var state = Given.state().hand(0, card(ALBA_SPEARMAN), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 5), unit(4, 5)).hand(1, unit(5, 1)).build();
        state.addStatus(2, Status.LOCK);
        state.addStatus(4, Status.POISON);
        state.addStatus(4, Status.SPYING);
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(2, state.power(3), "3 statuses next to it");
        choose(state, 2);
        assertEquals(5, state.power(2), "its neighbour has none");
    }

    @Test
    void infiltratorJoinsTheOpponentsDeckFromTheMeleeRowAtTheRoundEnd() {
        // p0: 0 infiltrator melee, 1 infiltrator ranged, 2 | p1: 3 (20) melee, 4
        var state = Given.state().melee(0, card(INFILTRATOR)).ranged(0, card(INFILTRATOR)).hand(0, unit(2, 1))
                .melee(1, unit(3, 20)).hand(1, unit(4, 1)).build();
        apply(state, new Pass());
        apply(state, new Pass());
        assertEquals(2, state.round());
        assertEquals(1, state.owner(0));
        assertEquals(1, state.sideOf(0));
        assertTrue(state.zoneOf(0) == Zone.DECK || state.zoneOf(0) == Zone.HAND, "drawn for round 2 maybe");
        assertEquals(0, state.owner(1));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(1), "ranged: no move");
    }

    @Test
    void nauzicaaBrigadeJoinsASoldierOnlyAfterTheOpponentWonARound() {
        for (boolean won : new boolean[]{true, false}) {
            // p0: deck 0 brigade, 1 commando, 2 | p1: 3, 4
            var given = Given.state().deck(0, card(NAUZICAA_BRIGADE)).hand(0, card(BLUE_STRIPES_COMMANDO), unit(2, 1))
                    .hand(1, unit(3, 1), unit(4, 1));
            var state = (won ? given.roundWins(0, 1) : given).build();
            play(state, 1, Row.MELEE);
            assertEquals(won, state.zoneOf(0).isRow(), "opponent won a round: " + won);
        }
    }

    @Test
    void slaveDriverSpawnsAOnePowerCopyOrPlaysASoldiersCopy() {
        // p0: 0 driver, 1 commando (5), 2 (3) melee, 3 | p1: 4
        var given = Given.state().hand(0, card(SLAVE_DRIVER)).melee(0, card(BLUE_STRIPES_COMMANDO), unit(2, 3))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1));
        var plain = given.build();
        play(plain, 0, Row.RANGED);
        choose(plain, 2);
        assertEquals(2, plain.power(2));
        int copy = plain.cardAt(0, Zone.RANGED, 1);
        assertEquals(2, plain.def(copy).id());
        assertEquals(1, plain.power(copy));

        var soldier = given.build();
        play(soldier, 0, Row.RANGED);
        choose(soldier, 1);
        assertEquals(4, soldier.power(1));
        choose(soldier, Row.MELEE.ordinal());
        int played = soldier.cardAt(0, Zone.MELEE, 2);
        assertEquals(BLUE_STRIPES_COMMANDO, soldier.def(played).id());
        assertEquals(1, soldier.power(played));
    }

    @Test
    void spotterGainsArmorFromAnEnemyDeckUnit() {
        // p0: 0 spotter, 1 | p1: deck 2 (1), 3 (6), 4 special, 5 (2) top, 6
        var state = Given.state().hand(0, card(SPOTTER), unit(1, 1))
                .deck(1, unit(2, 1), unit(3, 6), special(4), unit(5, 2)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(5, 3, 2), options(state), "the top 3 units, top first");
        choose(state, 3);
        assertEquals(6, state.armor(0));
    }

    @Test
    void spotterTradesItsArmorForVitalityOrABronzeSoldiersPower() {
        // p0: 0 spotter (armor 2) melee, 1, deck 2 (1), 3 commando, 4 (4) top | p1: 5
        var given = Given.state().melee(0, card(SPOTTER)).hand(0, unit(1, 1))
                .deck(0, unit(2, 1), card(BLUE_STRIPES_COMMANDO), unit(4, 4)).hand(1, unit(5, 1));
        var state = given.build();
        state.setCharges(0, 1);
        state.setArmor(0, 2);
        order(state, 0);
        assertEquals(0, state.armor(0));
        assertEquals(List.of(4, 3), options(state), "as many units as it had armor");
        choose(state, 4);
        assertEquals(4, state.vitality(0));

        var soldier = given.build();
        soldier.setCharges(0, 1);
        soldier.setArmor(0, 2);
        order(soldier, 0);
        choose(soldier, 3);
        assertEquals(3 + 5, soldier.power(0));
        assertEquals(0, soldier.vitality(0));
    }

    // ---------------------------------------------------------------- golds

    @Test
    void ardalReturnsASmallEnemyToItsHandAndDraws() {
        // p0: 0 ardal, 1 diplomacy (a Tactic), deck 2 | p1: 3 (2), 4 (3), 5 (1) Doomed, 6 (4) melee, 7
        var state = Given.state().hand(0, card(ARDAL_AEP_DAHY), card(IMPERIAL_DIPLOMACY)).deck(0, unit(2, 1))
                .melee(1, unit(3, 2), unit(4, 3), unit(5, 1), unit(6, 4)).hand(1, unit(7, 1)).build();
        state.addStatus(5, Status.DOOMED);
        var melee = state.copy();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(3, 4), options(state), "power up to 2 + 1 Tactic, not Doomed");
        choose(state, 4);
        assertEquals(Zone.HAND, state.zoneOf(4));
        assertEquals(1, state.sideOf(4));
        assertEquals(Zone.HAND, state.zoneOf(2), "then draw");

        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty(), "Deploy (Ranged) only");
    }

    @Test
    void assireShufflesAGraveyardCardBack() {
        // p0: 0 assire, 1, graveyard 2 | p1: graveyard 3, 4
        var given = Given.state().hand(0, card(ASSIRE_VAR_ANAHID), unit(1, 1)).graveyard(0, unit(2, 1))
                .graveyard(1, unit(3, 1)).hand(1, unit(4, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(3), options(melee));
        choose(melee, 3);
        assertEquals(Zone.DECK, melee.zoneOf(3));
        assertEquals(1, melee.sideOf(3));
        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2), options(ranged));
    }

    @Test
    void cantarellaPlaysTheTopCardOfTheOpponentsDeck() {
        // p0: 0 cantarella, 1 | p1: deck 2 (5), 3
        var state = Given.state().hand(0, card(CANTARELLA), unit(1, 1)).deck(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(1, state.sideOf(0), "Disloyal");
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertEquals(0, state.sideOf(2));
    }

    @Test
    void cynthiaPutsTheGuardianOnTopOfTheOpponentsDeck() {
        // p0: 0 cynthia, 1 | p1: deck 2, 3
        var given = Given.state().hand(0, card(CYNTHIA), unit(1, 1)).deck(1, unit(2, 1)).hand(1, unit(3, 1));
        var state = given.build();
        play(state, 0, Row.MELEE);
        int top = state.cardAt(1, Zone.DECK, state.zoneSize(1, Zone.DECK) - 1);
        assertEquals(THE_GUARDIAN, state.def(top).id());
        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertEquals(1, ranged.zoneSize(1, Zone.DECK));
    }

    @Test
    void emhyrPlaysASoldierDrawsAndSpiesOnEveryEnemyUnit() {
        // p0: 0 emhyr, 1 commando, 2, deck 3 | p1: 4, 5
        var state = Given.state().hand(0, card(EMHYR_VAR_EMREIS), card(BLUE_STRIPES_COMMANDO), unit(2, 1))
                .deck(0, unit(3, 1)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1), options(state));
        choose(state, 1);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(1));
        assertEquals(Zone.HAND, state.zoneOf(3));
        play(state, 4, Row.MELEE);
        assertTrue(state.hasStatus(4, Status.SPYING));
    }

    @Test
    void emhyrSeizesAOnePowerSpyAndRefreshesWithDevotion() {
        // p0: 0 emhyr melee, 1 | p1: 2 (1) Spying, 3 (1) melee, 4
        var state = Given.state().home(0, Faction.NILFGAARD).melee(0, card(EMHYR_VAR_EMREIS)).hand(0, unit(1, 1))
                .melee(1, unit(2, 1), unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.addStatus(2, Status.SPYING);
        order(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(0, state.sideOf(2));
        play(state, 1, Row.MELEE);
        assertEquals(1, state.charges(0), "Devotion: the Order is refreshed at the end of the turn");
    }

    @Test
    void falseCiriReplaysADoomedTactic() {
        // p0: 0 false ciri, 1, 2 (3) melee, graveyard 3 battle preparation | p1: 4
        var state = Given.state().hand(0, card(FALSE_CIRI), unit(1, 1)).melee(0, unit(2, 3))
                .graveyard(0, card(BATTLE_PREPARATION)).hand(1, unit(4, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(1, state.sideOf(0), "Disloyal");
        assertEquals(List.of(3), options(state));
        choose(state, 3);
        choose(state, 2);
        assertEquals(7, state.power(2));
        assertEquals(Zone.BANISHED, state.zoneOf(3), "Doomed");
    }

    @Test
    void falseCiriComesBackAtGraceEight() {
        // p0: 0 false ciri, 1, 2 | p1: 3, 4
        var state = Given.state().hand(0, card(FALSE_CIRI), unit(1, 1), unit(2, 1)).hand(1, unit(3, 1), unit(4, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.SPYING));
        state.setPower(0, 7);
        apply(state, new Pass());
        assertEquals(8, state.power(0), "its turn end is its side's");
        assertEquals(0, state.sideOf(0), "moved to the opposite row");
        assertEquals(Zone.MELEE, state.zoneOf(0));
        assertFalse(state.hasStatus(0, Status.SPYING), "Purified");
    }

    @Test
    void fringillaHitsOneMoreEnemyPerAdjacentMage() {
        // p0: 0 fringilla, 1, 2 assire (a Mage) melee | p1: 3, 4, 5 (5) melee, 6
        var state = Given.state().hand(0, card(FRINGILLA_VIGO), unit(1, 1)).melee(0, card(ASSIRE_VAR_ANAHID))
                .melee(1, unit(3, 5), unit(4, 5), unit(5, 5)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        choose(state, 4);
        assertTrue(state.pendingChoice().isEmpty(), "two targets");
        assertEquals(List.of(3, 3, 5), List.of(state.power(3), state.power(4), state.power(5)));
    }

    @Test
    void lethoActsOnTheWitchersInHand() {
        // p0: 0 letho, 1 auckes, 2 serrit | p1: 3 (9) melee, 4
        var both = Given.state().hand(0, card(LETHO_OF_GULET), card(AUCKES), card(SERRIT)).melee(1, unit(3, 9))
                .hand(1, unit(4, 1)).build();
        play(both, 0, Row.MELEE);
        choose(both, 3);
        assertTrue(both.hasStatus(3, Status.LOCK));
        assertEquals(6, both.power(3));

        var auckes = Given.state().hand(0, card(LETHO_OF_GULET), card(AUCKES)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        play(auckes, 0, Row.MELEE);
        choose(auckes, 2);
        assertTrue(auckes.hasStatus(2, Status.LOCK));
        assertEquals(9, auckes.power(2));

        var serrit = Given.state().hand(0, card(LETHO_OF_GULET), card(SERRIT)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        play(serrit, 0, Row.MELEE);
        choose(serrit, 2);
        assertFalse(serrit.hasStatus(2, Status.LOCK));
        assertEquals(6, serrit.power(2));

        var none = Given.state().hand(0, card(LETHO_OF_GULET), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        play(none, 0, Row.MELEE);
        assertTrue(none.pendingChoice().isEmpty());
    }

    @Test
    void stefanSkellenPlaysAnAceForEveryThreeTactics() {
        // p0: 0 stefan, 1..3 diplomacy | p1: 4 (5) melee, 5
        var state = Given.state().hand(0, card(STEFAN_SKELLEN), card(IMPERIAL_DIPLOMACY), card(IMPERIAL_DIPLOMACY),
                card(IMPERIAL_DIPLOMACY)).melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(4), options(state));
        choose(state, 4);
        assertEquals(3, state.power(4));
        int ace = state.instanceCount() - 1;
        assertEquals(ACE_UP_THE_SLEEVE, state.def(ace).id());
        assertEquals(Zone.BANISHED, state.zoneOf(ace), "Doomed");
    }

    @Test
    void vilgefortzTradesAUnitForTheTopUnitOfItsDeck() {
        // p0: 0 vilgefortz, 1 | p1: 2 (5) melee, deck 3, 4
        var melee = Given.state().hand(0, card(VILGEFORTZ), unit(1, 1)).melee(1, unit(2, 5)).deck(1, unit(3, 4))
                .hand(1, unit(4, 1)).build();
        play(melee, 0, Row.MELEE);
        choose(melee, 2);
        assertEquals(Zone.GRAVEYARD, melee.zoneOf(2));
        assertTrue(melee.zoneOf(3).isRow(), "the opponent Summons");
        assertEquals(1, melee.sideOf(3));

        // p0: 0 vilgefortz, 1 (3) melee, 2, deck 3 | p1: 4
        var ranged = Given.state().hand(0, card(VILGEFORTZ)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .deck(0, unit(3, 4)).hand(1, unit(4, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(1), options(ranged));
        choose(ranged, 1);
        assertEquals(Zone.GRAVEYARD, ranged.zoneOf(1));
        assertTrue(ranged.zoneOf(3).isRow());
        assertEquals(0, ranged.sideOf(3));
    }

    @Test
    void janCalveitSortsTheDeckByCost() {
        // p0: 0 jan, 1, deck 2 commando (6), 3 diplomacy (4), 4 stefan skellen (13) | p1: 5
        var state = Given.state().hand(0, card(JAN_CALVEIT), unit(1, 1))
                .deck(0, card(BLUE_STRIPES_COMMANDO), card(IMPERIAL_DIPLOMACY), card(STEFAN_SKELLEN))
                .hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(3, 2, 4), Arrays.stream(state.cards(0, Zone.DECK)).boxed().toList(),
                "4, 6, 13 from the bottom");
    }

    @Test
    void janCalveitMovesUpInTheDeckForEachTactic() {
        var cards = new ArrayList<CardDef>();
        for (int i = 0; i < 21; i++) {
            cards.add(unit(800 + i, 2));
        }
        cards.addAll(List.of(card(IMPERIAL_DIPLOMACY), card(IMPERIAL_DIPLOMACY), card(BATTLE_PREPARATION),
                card(JAN_CALVEIT)));
        var deck = new Deck(TestCards.LEADER, TestCards.STRATAGEM, cards);
        var match = ENGINE.newMatch(new MatchSetup(RuleSet.STANDARD, 4, deck, deck));
        var moved = match.events().stream().filter(e -> e instanceof CardMoved(int id, _, Zone from, _, Zone to, _)
                && id == 24 && from == Zone.DECK && to == Zone.DECK).map(CardMoved.class::cast).findFirst();
        assertTrue(moved.isPresent(), "Jan moved up after the shuffle");
        assertTrue(moved.get().toIndex() >= 1, "up by up to 3");
    }

    @Test
    void yennefersInvocationTakesAnEnemyUnitIntoTheDeck() {
        // p0: 0 invocation, 1, deck 2 | p1: 3 (5) melee, 4
        var state = Given.state().hand(0, card(YENNEFERS_INVOCATION), unit(1, 1)).deck(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(Zone.DECK, state.zoneOf(3));
        assertEquals(0, state.sideOf(3));
        assertEquals(0, state.owner(3), "now the player's card");
        assertEquals(3, state.cardAt(0, Zone.DECK, 1), "on top");
    }
}
