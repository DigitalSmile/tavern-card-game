package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.AN_CRAITE_ARMORSMITH;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.AN_CRAITE_BLACKSMITH;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.AN_CRAITE_LONGSHIP;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.AN_CRAITE_MARAUDER;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.FREYAS_BLESSING;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeMasterMirrorCards.AN_CRAITE_RAIDERS;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligePriceOfPowerCards.TEARS_OF_SIREN;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.AN_CRAITE_WARCRIER;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.AN_CRAITE_WARRIOR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.GUTTING_SLASH;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeUroborosCards.*;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeVeteranCards.AN_CRAITE_GREATSWORD;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Uroboros set's Skellige cards (slice 3e). Ids: player 0's cards in the order added, then player 1's, then the
/// four command-zone cards; created cards follow.
@Tag("data")
class SkelligeUroborosCardsTest {

    private static final int MELEE_1 = new RowRef(1, Row.MELEE).code();

    @Test
    void navalSupremacyCreatesAShipThenWoundsEveryPlayedUnitUntilItDealt13() {
        // p0: 0 supremacy, 1 | p1: 2, 3
        var state = Given.state().hand(0, card(NAVAL_SUPREMACY), unit(1, 1)).hand(1, unit(2, 5), unit(3, 5)).build();
        special(state, 0);
        for (int offer : options(state)) {
            var def = card(offer);
            assertEquals(List.of(CardColor.BRONZE, Faction.SKELLIGE), List.of(def.color(), def.faction()));
            assertTrue(def.categories().contains("Ship"));
        }
        int ship = state.instanceCount();
        choose(state, options(state).getFirst());
        choose(state, Row.RANGED.ordinal());
        assertTrue(state.zoneOf(ship).isRow());
        assertEquals(1, state.counter(0), "the created Ship took 1 too");
        play(state, 2, Row.MELEE);
        assertEquals(4, state.power(2));
        assertEquals(2, state.counter(0));

        // p0: 0 (5), 1 | p1: 2, graveyard 3 supremacy at 12
        var spent = Given.state().hand(0, unit(0, 5), unit(1, 1)).hand(1, unit(2, 1)).graveyard(1, card(NAVAL_SUPREMACY))
                .build();
        spent.setCounter(3, 12);
        play(spent, 0, Row.MELEE);
        assertEquals(4, spent.power(0), "any player's unit");
        assertEquals(Zone.BANISHED, spent.zoneOf(3), "13 dealt");
    }

    @Test
    void abordageHitsAndWithBloodthirstPlaysAPirateAndDraws() {
        // p0: 0 abordage, 1 raiders, 2, deck 3 | p1: 4 (5) melee, 5 (5) melee, 6 (5) melee, 7
        var given = Given.state().hand(0, card(ABORDAGE), card(AN_CRAITE_RAIDERS), unit(2, 1)).deck(0, unit(3, 1))
                .melee(1, unit(4, 5), unit(5, 5), unit(6, 5)).hand(1, unit(7, 1));
        var thirsty = given.build();
        thirsty.setPower(4, 4);
        thirsty.setPower(5, 4);
        special(thirsty, 0);
        choose(thirsty, 6);
        assertEquals(3, thirsty.power(6));
        assertEquals(List.of(1), options(thirsty), "the Pirate in hand");
        choose(thirsty, 1);
        choose(thirsty, Row.MELEE.ordinal());
        assertEquals(Zone.MELEE, thirsty.zoneOf(1));
        assertEquals(Zone.HAND, thirsty.zoneOf(3), "then a draw");

        var calm = given.build();
        special(calm, 0);
        choose(calm, 6);
        assertEquals(3, calm.power(6));
        assertEquals(Zone.HAND, calm.zoneOf(1));
        assertEquals(Zone.DECK, calm.zoneOf(3));
    }

    @Test
    void seaSerpentGrowsForEachOpponentTurnWithRainOrStormThisRound() {
        // p0: 0 serpent, 1 | p1: 2 (10) melee, 3, 4
        var state = Given.state().hand(0, card(SEA_SERPENT), unit(1, 1)).melee(1, unit(2, 10))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.RAIN), 3);
        play(state, 1, Row.MELEE);
        assertEquals(9, state.power(2), "Rain at the start of player 1's turn");
        play(state, 3, Row.RANGED);
        play(state, 0, Row.RANGED);
        assertEquals(card(SEA_SERPENT).power() + 1, state.power(0));
        choose(state, 2);
        assertEquals(9 - 3 - 1, state.power(2), "and Rain again at player 1's next turn");
    }

    @Test
    void anglerfishSurfacesUnderWeatherOnBothEnemyRowsAndDivesWithoutAny() {
        // p0: 0 (1), deck 1 anglerfish | p1: 2
        var surfacing = Given.state().hand(0, unit(0, 1)).deck(0, card(ANGLERFISH)).hand(1, unit(2, 1)).build();
        surfacing.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.RAIN), 3);
        surfacing.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.STORM), 3);
        play(surfacing, 0, Row.MELEE);
        assertEquals(Zone.RANGED, surfacing.zoneOf(1));

        var dry = Given.state().hand(0, unit(0, 1)).deck(0, card(ANGLERFISH)).hand(1, unit(2, 1)).build();
        dry.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.RAIN), 3);
        play(dry, 0, Row.MELEE);
        assertEquals(Zone.DECK, dry.zoneOf(1), "one row is not enough");

        // p0: 0 anglerfish melee, 1, deck 2 | p1: 3
        var diving = Given.state().melee(0, card(ANGLERFISH)).hand(0, unit(1, 1)).deck(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        play(diving, 1, Row.RANGED);
        assertEquals(Zone.DECK, diving.zoneOf(0));
        assertEquals(0, diving.indexOf(0), "the bottom");
    }

    @Test
    void funeralBoatStrikesWhenACardEntersAGraveyardInYourTurn() {
        // p0: 0 boat ranged, 1 slash, 2 (10) melee | p1: 3 (10) melee, 4 slash, 5
        var state = Given.state().ranged(0, card(FUNERAL_BOAT)).hand(0, card(GUTTING_SLASH)).melee(0, unit(2, 10))
                .melee(1, unit(3, 10)).hand(1, card(GUTTING_SLASH), unit(5, 1)).build();
        special(state, 1);
        choose(state, 3);
        assertEquals(10 - 4 - 1, state.power(3), "the slash and its trip to the graveyard");
        special(state, 4);
        choose(state, 2);
        assertEquals(6, state.power(2));
        assertEquals(5, state.power(3), "not in the opponent's turn");
    }

    @Test
    void krakenDragsEnemiesIntoAStormAndComesBackAfterItsDeath() {
        // p0: 0 kraken, 1 | p1: 2 (5) melee, 3 (5) ranged, 4 (5) ranged, 5 slash, 6
        var state = Given.state().hand(0, card(KRAKEN), unit(1, 1)).melee(1, unit(2, 5))
                .ranged(1, unit(3, 5), unit(4, 5)).hand(1, card(GUTTING_SLASH), unit(6, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(1, state.sideOf(0), "Disloyal");
        assertEquals(List.of(3, 4), options(state), "the other enemy row");
        choose(state, 3);
        choose(state, 4);
        assertEquals(List.of(Zone.MELEE, Zone.MELEE), List.of(state.zoneOf(3), state.zoneOf(4)));
        assertEquals(Optional.of(RowEffect.STORM), state.rowEffect(1, Row.MELEE));
        assertEquals(List.of(2, 2), List.of(state.power(3), state.power(4)), "2 damage, then the Storm at player 1's turn");
        special(state, 5);
        choose(state, 0);
        assertEquals(Zone.MELEE, state.zoneOf(0), "back at the turn's end");
        assertEquals(0, state.sideOf(0));
        assertEquals(card(KRAKEN).power() + 1, state.power(0), "one unique allied Beast: itself");
    }

    @Test
    void kelpieRainsByTheBeastsOfTheDeckAndFeedsAnUnboostedBeast() {
        // p0: 0 kelpie, 1, deck 2 serpent, 3 serpent | p1: 4 (5) melee, 5
        var state = Given.state().hand(0, card(KELPIE), unit(1, 1)).deck(0, card(SEA_SERPENT), card(SEA_SERPENT))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, MELEE_1);
        assertEquals(4, state.power(4), "Rain at the start of player 1's turn");
        assertEquals(Optional.empty(), state.rowEffect(1, Row.MELEE), "its one turn spent: 3 Beasts, Kelpie included");
        assertEquals(card(KELPIE).power() + 1, state.power(0));

        // p0: 0 kelpie, 1 | p1: 2
        var alone = Given.state().hand(0, card(KELPIE), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(alone, 0, Row.MELEE);
        assertTrue(alone.pendingChoice().isEmpty(), "0 turns: no Rain");
    }

    @Test
    void hjalmarSeawolfClashesAndTurnsHisCrewsArmorIntoPowerOnARaid() {
        // p0: 0 hjalmar, 1 | p1: 2 (5) melee, 3
        var played = Given.state().hand(0, card(HJALMAR_SEAWOLF), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        play(played, 0, Row.MELEE);
        choose(played, 2);
        assertEquals(card(HJALMAR_SEAWOLF).power() - 5, played.power(0));
        assertEquals(Zone.GRAVEYARD, played.zoneOf(2));

        // p0: 0 (5) melee, 1 hjalmar melee, 2 raiders melee, 3 slash | p1: 4 (10) melee, 5
        var raid = Given.state().melee(0, unit(0, 5), card(HJALMAR_SEAWOLF), card(AN_CRAITE_RAIDERS))
                .hand(0, card(GUTTING_SLASH)).melee(1, unit(4, 10)).hand(1, unit(5, 1)).build();
        raid.setArmor(0, 2);
        raid.setArmor(1, 3);
        raid.setArmor(2, 4);
        int hjalmar = raid.power(1);
        int raiders = raid.power(2);
        special(raid, 3);
        choose(raid, 4);
        assertEquals(List.of(2, 0, 0), List.of(raid.armor(0), raid.armor(1), raid.armor(2)), "not a Pirate or Ship");
        assertEquals(List.of(5, hjalmar + 3, raiders + 4), List.of(raid.power(0), raid.power(1), raid.power(2)));
    }

    @Test
    void kaerTroldeCreatesAnAnCraiteAndArmorsAnAllyForAClash() {
        // p0: 0 trolde, 1 | p1: 2
        var state = Given.state().hand(0, card(KAER_TROLDE), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        assertTrue(state.hasStatus(0, Status.RESILIENCE));
        assertTrue(List.of(AN_CRAITE_WARCRIER, AN_CRAITE_WARRIOR, AN_CRAITE_BLACKSMITH, AN_CRAITE_LONGSHIP,
                AN_CRAITE_ARMORSMITH, AN_CRAITE_GREATSWORD, AN_CRAITE_MARAUDER, AN_CRAITE_RAIDERS).containsAll(options(state)));

        // p0: 0 trolde ranged, 1 (5) melee, 2 | p1: 3 (7) melee, 4
        var clash = Given.state().ranged(0, card(KAER_TROLDE)).melee(0, unit(1, 5)).hand(0, unit(2, 1))
                .melee(1, unit(3, 7)).hand(1, unit(4, 1)).build();
        clash.setCharges(0, 1);
        order(clash, 0);
        assertEquals(List.of(1), options(clash));
        choose(clash, 1);
        assertEquals(6, clash.armor(1));
        choose(clash, 3);
        assertEquals(List.of(0, 4, 2), List.of(clash.armor(1), clash.power(1), clash.power(3)), "6 armor took most of the 7");
    }

    @Test
    void yustiannaWoundsHerselfAndSplitsHerBasePowerAmongEnemies() {
        // p0: 0 yustianna, 1 | p1: 2 (10) melee, 3 (10) melee, 4
        var state = Given.state().hand(0, card(YUSTIANNA_AN_CRAITE), unit(1, 1)).melee(1, unit(2, 10), unit(3, 10))
                .hand(1, unit(4, 1)).build();
        var yustianna = card(YUSTIANNA_AN_CRAITE);
        play(state, 0, Row.MELEE);
        assertEquals(yustianna.armor(), state.power(0), "her armor took as much of her base power");
        assertEquals(20 - yustianna.power(), state.power(2) + state.power(3));
    }

    @Test
    void otkellFallsTo1AndReplaysTheBlessingsDoomed() {
        // p0: 0 otkell, 1, graveyard 2 blessing, 3 blessing | p1: 4
        var state = Given.state().hand(0, card(OTKELL), unit(1, 1)).graveyard(0, card(FREYAS_BLESSING), card(FREYAS_BLESSING))
                .hand(1, unit(4, 1)).build();
        state.setPower(0, 6);
        play(state, 0, Row.RANGED);
        assertEquals(1, state.power(0));
        assertEquals(List.of(Zone.BANISHED, Zone.BANISHED), List.of(state.zoneOf(2), state.zoneOf(3)), "played Doomed");

        var melee = Given.state().hand(0, card(OTKELL), unit(1, 1)).graveyard(0, card(FREYAS_BLESSING))
                .hand(1, unit(4, 1)).build();
        melee.setPower(0, 6);
        play(melee, 0, Row.MELEE);
        assertEquals(6, melee.power(0));
        assertEquals(Zone.GRAVEYARD, melee.zoneOf(2));
    }

    @Test
    void otkellStartsStrongerForEachAlchemyCardAndHeulynFillsTheGraveyard() {
        var cards = new ArrayList<CardDef>();
        for (int i = 0; i < 21; i++) {
            cards.add(unit(800 + i, 2));
        }
        cards.add(card(TEARS_OF_SIREN));
        cards.add(card(FREYAS_BLESSING));
        cards.add(card(OTKELL));
        cards.add(card(HEULYN));
        var deck = new Deck(TestCards.LEADER, TestCards.STRATAGEM, cards);
        var state = ENGINE.newMatch(new MatchSetup(RuleSet.STANDARD, 5, deck, deck)).state();
        assertEquals(card(OTKELL).power() + 2, state.basePower(23));
        var graveyard = state.cards(0, Zone.GRAVEYARD);
        assertEquals(5, graveyard.length);
        for (int id : graveyard) {
            var def = state.def(id);
            assertEquals(List.of(CardColor.BRONZE, Faction.SKELLIGE), List.of(def.color(), def.faction()));
            assertTrue(def.categories().contains("Human"));
            assertFalse(state.fromStartingDeck(id));
        }
    }

    @Test
    void heulynBoostsTheAlliedHumans() {
        // p0: 0 heulyn, 1 raiders melee, 2 (5) melee, 3 | p1: 4
        var state = Given.state().hand(0, card(HEULYN)).melee(0, card(AN_CRAITE_RAIDERS), unit(2, 5)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        int raiders = state.power(1);
        play(state, 0, Row.RANGED);
        assertEquals(List.of(card(HEULYN).power() + 1, raiders + 1, 5), List.of(state.power(0), state.power(1), state.power(2)));
    }
}
