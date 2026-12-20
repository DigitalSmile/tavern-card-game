package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.event.Event.CardMoved;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.DIMERITIUM_SHACKLES;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.GAUNTER_ODIMM;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.SWALLOW;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMerchantsOfOfirCards.KING_COBRA;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralWayOfTheWitcherCards.LEO;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.*;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.MENAGERIE_KEEPER;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.BUHURT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardIronJudgmentCards.BATTLE_PREPARATION;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.MAGE_TORTURER;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeCrimsonCurseCards.SIGVALD;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.special;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NilfgaardBaseSetCards] (the base set, ADR 0023). Ids: player 0's cards in the order added, then player
/// 1's; created cards follow. Blue Stripes Commando stands in for a bronze Human Soldier without a Deploy.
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

    @Test
    void peterSaarResetsAUnit() {
        var state = Given.state().hand(0, card(PETER_SAAR_GWYNLEVE), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        state.setPower(2, 10);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(3, state.power(2));
    }

    @Test
    void vanhemarDestroysALockedEnemyFromTheRangedRowOnly() {
        // p0: 0 vanhemar, 1 | p1: 2 locked, 3 not, 4
        var ranged = Given.state().hand(0, card(VANHEMAR), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        ranged.addStatus(2, Status.LOCK);
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2), options(ranged));
        choose(ranged, 2);
        assertEquals(Zone.GRAVEYARD, ranged.zoneOf(2));

        var melee = Given.state().hand(0, card(VANHEMAR), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        melee.addStatus(2, Status.LOCK);
        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty());
        assertEquals(Zone.MELEE, melee.zoneOf(2));
    }

    @Test
    void nilfgaardianKnightBoostsAnEnemy() {
        var state = Given.state().hand(0, card(NILFGAARDIAN_KNIGHT), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(5, state.power(2));
    }

    @Test
    void standardBearerCountsBoostedEnemies() {
        var state = Given.state().hand(0, card(STANDARD_BEARER), unit(1, 1)).melee(1, unit(2, 3), unit(3, 3), unit(4, 3))
                .hand(1, unit(5, 1)).build();
        state.setPower(2, 4);
        state.setPower(3, 9);
        play(state, 0, Row.MELEE);
        assertEquals(7, state.power(0));
    }

    @Test
    void albaCavalryLocksFromTheMeleeRowOnly() {
        var state = Given.state().hand(0, card(ALBA_ARMORED_CAVALRY), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.LOCK));
        assertEquals(1, state.armor(0), "reference armor");

        var ranged = Given.state().hand(0, card(ALBA_ARMORED_CAVALRY), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.pendingChoice().isEmpty());
    }

    @Test
    void cadaverinePoisonsAndCopiesTheUnitOntoTheOppositeRow() {
        // p0: 0 cadaverine, 1 | p1: 2 king cobra (ranged), 3
        var state = Given.state().hand(0, card(CADAVERINE), unit(1, 1)).ranged(1, card(KING_COBRA))
                .hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 2);
        assertTrue(state.hasStatus(2, Status.POISON));
        int copy = state.cardAt(0, Zone.RANGED, 0);
        assertEquals(KING_COBRA, state.def(copy).id());
        assertEquals(3, state.power(copy));
    }

    @Test
    void imperaEnforcersArmorUpOnAKillAndRechargeWhenEnemiesGainSpying() {
        // p0: 0 enforcers (melee, armor 1), 1 torturer | p1: 2 (1), 3 (5), 4
        var state = Given.state().melee(0, card(IMPERA_ENFORCERS)).hand(0, card(MAGE_TORTURER))
                .melee(1, unit(2, 1), unit(3, 5)).hand(1, unit(4, 1), unit(5, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 2);
        assertEquals(2, state.armor(0));
        assertEquals(0, state.charges(0));
        play(state, 1, Row.RANGED);
        choose(state, 3);
        assertEquals(1, state.charges(0));
    }

    @Test
    void sweersSeizesAWeakUnitFromTheMeleeRow() {
        // p0: 0 sweers, 1 | p1: 2 (3), 3 (4), 4
        var state = Given.state().hand(0, card(SWEERS), unit(1, 1)).melee(1, unit(2, 3), unit(3, 4))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(0, state.sideOf(2));
        assertTrue(state.hasStatus(2, Status.SPYING));
    }

    @Test
    void vattierLocksOrSeizesASpy() {
        // p0: 0 vattier (melee), 1 | p1: 2 (5), 3 (4) spy, 4
        var state = Given.state().melee(0, card(VATTIER_DE_RIDEAUX)).hand(0, unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 4)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.addStatus(3, Status.SPYING);
        order(state, 0);
        choose(state, 3);
        assertEquals(0, state.sideOf(3));
        var plain = Given.state().melee(0, card(VATTIER_DE_RIDEAUX)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        plain.setCharges(0, 1);
        order(plain, 0);
        choose(plain, 2);
        assertTrue(plain.hasStatus(2, Status.LOCK));
        assertEquals(1, plain.sideOf(2));
    }

    @Test
    void mangonelHitsHarderNextToSpies() {
        // p0: 0 mangonel (hand), 1 | p1: 2 spy, 3 (9), 4 spy melee, 5
        var state = Given.state().hand(0, card(MANGONEL), unit(1, 1)).melee(1, unit(2, 1), unit(3, 9), unit(4, 1))
                .hand(1, unit(5, 1)).build();
        state.addStatus(2, Status.SPYING);
        state.addStatus(4, Status.SPYING);
        play(state, 0, Row.MELEE);
        order(state, 0);
        choose(state, 3);
        assertEquals(6, state.power(3));
        assertEquals(1, state.charges(0));
    }

    @Test
    void assassinationIsWeakerNextToLoyalUnits() {
        // p1: 2 (1) spy, 3 (9), 4 (1)
        var state = Given.state().hand(0, card(ASSASSINATION), unit(1, 1)).melee(1, unit(2, 1), unit(3, 9), unit(4, 1))
                .hand(1, unit(5, 1)).build();
        state.addStatus(2, Status.SPYING);
        special(state, 0);
        choose(state, 3);
        assertEquals(4, state.power(3));
    }

    @Test
    void nauzicaaSergeantPlaysBattlePreparationAfterLosingARound() {
        // p0: 0 sergeant, 1 (1) melee | p1: 2 | player 1 has won a round
        var state = Given.state().hand(0, card(NAUZICAA_SERGEANT)).melee(0, unit(1, 1)).hand(1, unit(2, 1))
                .roundWins(0, 1).round(2, 0).build();
        play(state, 0, Row.MELEE);
        choose(state, 1);
        assertEquals(5, state.power(1));
        var fresh = Given.state().hand(0, card(NAUZICAA_SERGEANT)).melee(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(fresh, 0, Row.MELEE);
        assertTrue(fresh.pendingChoice().isEmpty());
    }

    @Test
    void ceallachPurifiesHisRow() {
        // p0: 0 ceallach, 1 (1) melee locked, 2 (1) ranged locked | p1: 3
        var state = Given.state().hand(0, card(CEALLACH_DYFFRYN)).melee(0, unit(1, 1)).ranged(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.addStatus(1, Status.LOCK);
        state.addStatus(2, Status.LOCK);
        play(state, 0, Row.MELEE);
        assertFalse(state.hasStatus(1, Status.LOCK));
        assertTrue(state.hasStatus(2, Status.LOCK));
    }

    @Test
    void treasonMakesASpyThatHurtsItsNeighbours() {
        var state = Given.state().hand(0, card(TREASON), unit(1, 1)).melee(1, unit(2, 9), unit(3, 4), unit(4, 9))
                .hand(1, unit(5, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertTrue(state.hasStatus(3, Status.SPYING));
        assertEquals(List.of(5, 5), List.of(state.power(2), state.power(4)));
    }

    @Test
    void leoBonhartDestroysBigUnitsOrWitchers() {
        var melee = Given.state().hand(0, card(LEO_BONHART), unit(1, 1)).melee(1, unit(2, 9), unit(3, 8))
                .hand(1, unit(4, 1)).build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(2), options(melee));
        var ranged = Given.state().hand(0, card(LEO_BONHART), unit(1, 1)).melee(1, card(LEO), unit(3, 9))
                .hand(1, unit(4, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2), options(ranged));
        choose(ranged, 2);
        assertEquals(Zone.GRAVEYARD, ranged.zoneOf(2));
    }

    @Test
    void rainfarnBoostsAnAllyByHisNewNeighbours() {
        // p0: 0 rainfarn, 1 (1) melee | p1: 2 (4), 3 (5) melee, 4
        var state = Given.state().hand(0, card(RAINFARN_OF_ATTRE)).melee(0, unit(1, 1)).melee(1, unit(2, 4), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        // the Harness plays at index 1 (the size of player 0's row): between the 4 and the 5
        choose(state, 1);
        assertEquals(10, state.power(1));
        assertEquals(1, state.sideOf(0));
    }

    @Test
    void vreemdeBoostsASoldierAndItsCopies() {
        var state = Given.state().hand(0, card(VREEMDE)).melee(0, card(STANDARD_BEARER), card(STANDARD_BEARER))
                .hand(1, unit(3, 1)).build();
        int base = state.power(1);
        play(state, 0, Row.RANGED);
        choose(state, 1);
        assertEquals(List.of(base + 2, base + 2), List.of(state.power(1), state.power(2)));
    }

    @Test
    void experimentalRemedyPlaysABronzeEnemyUnitFromTheirGraveyard() {
        var state = Given.state().hand(0, card(EXPERIMENTAL_REMEDY), unit(1, 1)).graveyard(1, unit(2, 4))
                .hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertEquals(0, state.sideOf(2));
    }

    @Test
    void rotTosserLobsACowCarcassThatPoisonsAndDies() {
        // p0: 0 tosser (melee), 1 | p1: 2 (5), 3 (5) melee, 4, 5
        var state = Given.state().melee(0, card(ROT_TOSSER)).hand(0, unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, Row.MELEE.ordinal());
        int carcass = state.instanceCount() - 1;
        assertEquals(1, state.sideOf(carcass), "Disloyal");
        play(state, 1, Row.RANGED);
        // the carcass sits on player 1's side: its turn end comes with player 1's turn
        play(state, 4, Row.RANGED);
        assertTrue(state.hasStatus(3, Status.POISON));
        assertEquals(Zone.BANISHED, state.zoneOf(carcass), "Doomed");
    }

    @Test
    void fireScorpionAndHeftyHelgeRechargeOnTactics() {
        // p0: 0 scorpion, 1 helge (melee), 2 buhurt | p1: 3 (5) melee, 4
        var state = Given.state().melee(0, card(FIRE_SCORPION), card(HEFTY_HELGE)).hand(0, card(BUHURT))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        special(state, 2);
        choose(state, 3);
        choose(state, 0);
        assertEquals(List.of(1, 1), List.of(state.charges(0), state.charges(1)));
    }

    @Test
    void magneDivisionPlaysATacticFromHandAndDraws() {
        // p0: 0 magne, 1 buhurt (hand), 2 (1) melee; deck 3 | p1: 4 (1) melee, 5
        var state = Given.state().hand(0, card(MAGNE_DIVISION), card(BUHURT)).melee(0, unit(2, 1)).deck(0, unit(3, 1))
                .melee(1, unit(4, 1)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        choose(state, 1);
        choose(state, 4);
        choose(state, 2);
        assertEquals(List.of(10, 4), List.of(state.power(2), state.power(4)));
        assertEquals(Zone.HAND, state.zoneOf(3));
    }

    @Test
    void venendalEliteAndMenagerieKeeperReadTacticsInHand() {
        var elite = Given.state().hand(0, card(VENENDAL_ELITE), card(BUHURT), card(BUHURT)).hand(1, unit(3, 1)).build();
        play(elite, 0, Row.MELEE);
        assertEquals(6, elite.power(0));
        var keeper = Given.state().hand(0, card(MENAGERIE_KEEPER), card(BUHURT)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        play(keeper, 0, Row.MELEE);
        choose(keeper, 2);
        assertEquals(-2, keeper.vitality(2));
    }

    @Test
    void mennoPlaysATacticFromTheDeck() {
        var state = Given.state().hand(0, card(MENNO_COEHOORN)).melee(0, unit(1, 1)).deck(0, card(BUHURT))
                .melee(1, unit(3, 1)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, 3);
        choose(state, 1);
        assertEquals(10, state.power(1));
    }

    @Test
    void serritAndAuckesWorkTogether() {
        var serrit = Given.state().hand(0, card(SERRIT), card(AUCKES)).melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        play(serrit, 0, Row.MELEE);
        choose(serrit, 2);
        assertEquals(5, serrit.power(2));
        // p1: 2 and 3 are copies (card id 7)
        var auckes = Given.state().hand(0, card(AUCKES), card(SERRIT)).melee(1, unit(7, 9), unit(7, 9))
                .hand(1, unit(4, 1)).build();
        play(auckes, 0, Row.MELEE);
        choose(auckes, 2);
        assertTrue(auckes.hasStatus(2, Status.LOCK) && auckes.hasStatus(3, Status.LOCK));
    }

    @Test
    void lethoKingslayerTakesAShapeButKeepsHisPower() {
        var state = Given.state().hand(0, card(LETHO_KINGSLAYER), unit(1, 1)).melee(1, card(SERRIT)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(SERRIT, state.def(0).id());
        assertEquals(4, state.power(0));
    }

    @Test
    void slaveInfantryEnslavesAnAlly() {
        var state = Given.state().hand(0, card(SLAVE_INFANTRY)).melee(0, unit(1, 9)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 1);
        assertEquals(SLAVE_INFANTRY, state.def(1).id());
        assertEquals(5, state.power(1));
        assertFalse(Arrays.stream(state.cards(0, Zone.MELEE)).anyMatch(id -> state.def(id).id() == 1));
    }

    @Test
    void endTurnIsLegalWhenTheCarcassOrderRemains() {
        var state = Given.state().melee(0, card(ROT_TOSSER)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, 1);
        play(state, 1, Row.RANGED);
        apply(state, new EndTurn());
        assertEquals(1, state.activePlayer());
    }

    @Test
    void deithwenPunishesStatusesOnItsTurnUntilTheCounterRunsOut() {
        // p0: 0 deithwen (ranged), 1 shackles, 2 shackles, 3 | p1: 4 (9) melee, 5 (9) melee, 6, 7
        var state = Given.state().ranged(0, card(DEITHWEN_ARBALEST))
                .hand(0, card(DIMERITIUM_SHACKLES), card(DIMERITIUM_SHACKLES), unit(3, 1))
                .melee(1, unit(4, 9), unit(5, 9)).hand(1, unit(6, 1), unit(7, 1)).build();
        special(state, 1);
        choose(state, 4);
        assertEquals(5, state.power(4), "Shackles 3 and Deithwen 1");
        assertEquals(1, state.counter(0));

        state.setCounter(0, 6);
        play(state, 6, Row.RANGED);
        special(state, 2);
        choose(state, 5);
        assertEquals(6, state.power(5), "no Counter left");
    }

    @Test
    void deithwenStopsAtItsCounterOnAUnitWhoseDamageIsAStatus() {
        // p0: 0 deithwen (ranged), 1 menagerie keeper, 2 | p1: 3 sigvald (melee), 4, 5
        // Sigvald bleeds instead of taking damage, and more Bleeding is a status gained: each of
        // Deithwen's hits makes Deithwen hit again. It looped for ever while the Counter was spent after
        // the hit (ADR 0147).
        var state = Given.state().ranged(0, card(DEITHWEN_ARBALEST)).hand(0, card(MENAGERIE_KEEPER), unit(2, 1))
                .melee(1, card(SIGVALD)).hand(1, unit(4, 1), unit(5, 1)).build();
        int power = state.power(3);
        play(state, 1, Row.MELEE);
        choose(state, 3);
        assertEquals(6, state.counter(0), "six hits, then no Counter left");
        assertEquals(power, state.power(3), "every hit became Bleeding");
        assertEquals(-8, state.vitality(3), "the Keeper's 2 and Deithwen's six 1s as Bleeding");
    }

    @Test
    void tiborFeedsTheOpponentAndInfusesARandomEnemyAtTurnEnd() {
        // p0: 0 tibor, 1, 2 gaunter | p1: 3 (8) melee, 4, deck 5
        var state = Given.state().hand(0, card(TIBOR_EGGEBRACHT), unit(1, 1), card(GAUNTER_ODIMM))
                .melee(1, unit(3, 8)).hand(1, unit(4, 1)).deck(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(2, state.zoneSize(1, Zone.HAND), "the opponent drew");
        assertTrue(state.hasStatus(0, Status.IMMUNITY));
        assertTrue(has(state, 3, Infusions.STATUS_PAIN), "the only enemy unit, infused at the end of the turn");
        play(state, 4, Row.RANGED);
        play(state, 2, Row.RANGED);
        choose(state, 3);
        assertEquals(7, state.power(3), "Doomed: the infusion's 1 damage");

        var passed = Given.state().hand(0, card(TIBOR_EGGEBRACHT), unit(1, 1)).hand(1, unit(2, 1)).passed(1).build();
        play(passed, 0, Row.MELEE);
        assertEquals(3, passed.power(0), "15 - 12: the opponent had passed");
    }

    @Test
    void cahirCopiesEnemyBoostsDuringHisTurnFromTheMeleeRow() {
        // p0: 0 cahir (melee), 1 swallow, 2 | p1: 3 (2) board, 4
        var state = Given.state().melee(0, card(CAHIR_DYFFRYN)).hand(0, card(SWALLOW), unit(2, 1))
                .melee(1, unit(3, 2)).hand(1, unit(4, 1)).build();
        special(state, 1);
        choose(state, 3);
        assertEquals(13, state.power(0));
    }

    @Test
    void recruitPlaysABronzeSoldierThenShufflesItselfAway() {
        // p0: 0 recruit (board), 1, deck 2 alba (bronze Soldier), 3 (not a Soldier) | p1: 4 (3) board, 5
        var state = Given.state().melee(0, card(RECRUIT)).hand(0, unit(1, 1)).deck(0, card(ALBA_ARMORED_CAVALRY), unit(3, 1))
                .melee(1, unit(4, 3)).hand(1, unit(5, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        choose(state, 4);
        assertTrue(state.hasStatus(4, Status.LOCK), "Alba's Deploy (Melee) ran");
        assertEquals(Zone.DECK, state.zoneOf(0));
    }

    @Test
    void imperaBrigadeHitsSpiesOnTheOppositeRowOnly() {
        // p0: 0 brigade, 1 | p1: 2 spy (melee), 3 (melee), 4 spy (ranged), 5
        var state = Given.state().hand(0, card(IMPERA_BRIGADE), unit(1, 1))
                .melee(1, unit(2, 3), unit(3, 3)).ranged(1, unit(4, 3)).hand(1, unit(5, 1)).build();
        state.addStatus(2, Status.SPYING);
        state.addStatus(4, Status.SPYING);
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2, 3, 3), List.of(state.power(2), state.power(3), state.power(4)));
    }

    @Test
    void emissarySpiesAndBoostsOneOfItsPlayersUnits() {
        // p0: 0 emissary, 1, 2 (2) board | p1: 3 (4) board, 4
        var state = Given.state().hand(0, card(EMISSARY), unit(1, 1)).melee(0, unit(2, 2))
                .melee(1, unit(3, 4)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(1, state.sideOf(0));
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(9, state.power(2));
        assertEquals(5, state.score(1));
    }

    @Test
    void masterOfDisguiseGrowsWhileAnEnemyIsLocked() {
        // p0: 0 master (board), 1, 2 | p1: 3 board, 4, 5
        var state = Given.state().melee(0, card(MASTER_OF_DISGUISE)).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 3)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(4, state.power(0));
        state.addStatus(3, Status.LOCK);
        play(state, 4, Row.MELEE);
        play(state, 2, Row.MELEE);
        assertEquals(5, state.power(0));
    }

    @Test
    void combatEngineerChargesMachinesEverywhere() {
        // p0: 0 engineer, 1 scorpion hand, deck 2 scorpion, 3 scorpion melee | p1: 4
        var state = Given.state().hand(0, card(COMBAT_ENGINEER), card(FIRE_SCORPION)).deck(0, card(FIRE_SCORPION))
                .melee(0, card(FIRE_SCORPION)).hand(1, unit(4, 1)).build();
        state.setCharges(3, 1);
        play(state, 0, Row.RANGED);
        assertEquals(List.of(1, 1, 2), List.of(state.bankedCharges(1), state.bankedCharges(2), state.charges(3)));
    }

    private static boolean has(GameState state, int id, int infusion) {
        return (state.infusions(id) & 1 << infusion) != 0;
    }
}
