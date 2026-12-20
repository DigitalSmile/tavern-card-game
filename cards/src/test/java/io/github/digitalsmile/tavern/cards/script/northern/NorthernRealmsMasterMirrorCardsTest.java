package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.GameState;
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
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.STAMMELFORDS_TREMORS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMerchantsOfOfirCards.KING_COBRA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BALLISTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_ELITE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMasterMirrorCards.*;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsPriceOfPowerCards.BAN_ARD_STUDENT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsPriceOfPowerCards.TISSAIA_DE_VRIES;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NorthernRealmsMasterMirrorCards] (the Master Mirror set, ADR 0033). Ids: player 0's cards in the order
/// added, then player 1's.
@Tag("data")
class NorthernRealmsMasterMirrorCardsTest {

    @Test
    void amphibiousAssaultPlaysACheapFactionUnitBoostedByTheSavings() {
        // p0: 0 assault, 1, deck 2 (cost 4), 3 (Neutral), 4 (cost 10) | p1: 5
        var state = Given.state().hand(0, card(AMPHIBIOUS_ASSAULT), unit(1, 1))
                .deck(0, unit(2, 1), unit(3, 1, Faction.NEUTRAL, CardColor.BRONZE, 4),
                        unit(4, 1, Faction.NORTHERN_REALMS, CardColor.GOLD, 10))
                .hand(1, unit(5, 1)).build();
        special(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertEquals(1 + 5, state.power(2));
    }

    @Test
    void kingBelohunRaisesWeakPlaysToFiveOrSixWithDevotion() {
        // p0: 0 belohun melee, 1 (2), 2 | p1: 3, 4
        var devoted = Given.state().melee(0, card(KING_BELOHUN)).hand(0, unit(1, 2), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(devoted, 1, Row.MELEE);
        play(devoted, 3, Row.MELEE);
        assertEquals(List.of(6, 1), List.of(devoted.power(1), devoted.power(3)));

        // p0: 0 belohun melee, 1 (2), 2 (Neutral) | p1: 3
        var neutral = Given.state().melee(0, card(KING_BELOHUN))
                .hand(0, unit(1, 2), unit(2, 1, Faction.NEUTRAL, CardColor.BRONZE, 4)).hand(1, unit(3, 1)).build();
        play(neutral, 1, Row.MELEE);
        assertEquals(5, neutral.power(1));
    }

    @Test
    void kerackMarineBoostsMoreWithDevotion() {
        // p0: 0 marine (melee), 1 (1) melee, 2 | p1: 3
        var devoted = Given.state().melee(0, card(KERACK_MARINE), unit(1, 1)).hand(0, unit(2, 1)).hand(1, unit(3, 1))
                .build();
        devoted.setCharges(0, 1);
        order(devoted, 0);
        choose(devoted, 1);
        assertEquals(5, devoted.power(1));
        // a Neutral card in the starting deck breaks Devotion
        var mixed = Given.state().melee(0, card(KERACK_MARINE), unit(1, 1)).hand(0, unit(2, 1)).deck(0, card(KING_COBRA))
                .hand(1, unit(4, 1)).build();
        mixed.setCharges(0, 1);
        order(mixed, 0);
        choose(mixed, 1);
        assertEquals(3, mixed.power(1));
    }

    @Test
    void kerackCityGuardGrowsWhileItsOrderIsUnused() {
        // p0: 0 guard (melee), 1, 2 | p1: 3 (5) melee, 4, 5
        var state = Given.state().melee(0, card(KERACK_CITY_GUARD)).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1), unit(5, 1)).build();
        state.setCharges(0, 1);
        play(state, 1, Row.RANGED);
        apply(state, new EndTurn());
        assertEquals(4, state.power(0));
        play(state, 4, Row.RANGED);
        order(state, 0);
        choose(state, 3);
        assertEquals(Zone.RANGED, state.zoneOf(3));
        play(state, 2, Row.RANGED);
        assertEquals(4, state.power(0), "the Order was used");
    }

    @Test
    void egmundBoostsTheRightUnitWhileItsOrderIsUnused() {
        var state = Given.state().melee(0, card(EGMUND), unit(1, 1)).hand(0, unit(2, 1), unit(3, 1))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1), unit(6, 1)).build();
        state.setCharges(0, 1);
        play(state, 2, Row.RANGED);
        apply(state, new EndTurn());
        assertEquals(2, state.power(1));
        play(state, 5, Row.RANGED);
        order(state, 0);
        choose(state, 4);
        assertEquals(6, state.power(4));
    }

    @Test
    void kerackFrigateSpawnsVolunteers() {
        var state = Given.state().melee(0, card(KERACK_FRIGATE)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        assertEquals(VOLUNTEER, state.def(state.cardAt(0, Zone.MELEE, 1)).id());
        assertEquals(2, state.cooldown(0));
    }

    @Test
    void viraxasResetsAnAlliedOrderAndTheKingBoostsSoldiers() {
        // p0: 0 prince (melee), 1 student (melee, spent), 2 vanilla (melee), 3 | p1: 4
        var state = Given.state().melee(0, card(VIRAXAS_PRINCE), card(BAN_ARD_STUDENT), unit(2, 1))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        assertEquals(List.of(1), options(state), "allied non-Neutral units with an Order, without itself");
        choose(state, 1);
        assertEquals(1, state.charges(1));

        // p0: 0 king, 1 elite | p1: 2, 3
        var king = Given.state().hand(0, card(VIRAXAS_KING), card(REDANIAN_ELITE)).hand(1, unit(2, 1), unit(3, 1)).build();
        play(king, 0, Row.RANGED);
        assertTrue(king.hasStatus(0, Status.VEIL));
        assertEquals(8, king.power(0), "Formation on the ranged row");
        play(king, 2, Row.MELEE);
        play(king, 1, Row.MELEE);
        assertEquals(8, king.power(1), "Elite 1 + Deploy 6 + King 1");
    }

    @Test
    void viraxasEvolvesFromTheHandAtTheStartOfTheNextRounds() {
        var state = Given.state().hand(0, card(VIRAXAS_PRINCE), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .passed(1).build();
        apply(state, new Pass());
        assertEquals(2, state.round());
        assertEquals(VIRAXAS_OUTCAST, state.def(0).id());

        assertEquals(VIRAXAS_KING, nextRound(Given.state().hand(0, card(VIRAXAS_OUTCAST), unit(1, 1))).def(0).id(),
                "Devotion: no Neutral card in the starting deck");
        assertEquals(VIRAXAS_OUTCAST, nextRound(Given.state().hand(0, card(VIRAXAS_OUTCAST), card(STAMMELFORDS_TREMORS)))
                .def(0).id(), "a Neutral card breaks Devotion");
    }

    @Test
    void ildikoGivesZealToNonNeutralUnits() {
        // p0: 0 ildiko (board), 1 ballista, 2 | p1: 3 (5) board, 4
        var state = Given.state().melee(0, card(ILDIKO)).hand(0, card(BALLISTA), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 3);
        assertTrue(state.hasStatus(1, Status.ZEAL));
        assertEquals(0, state.activePlayer(), "the Zealous Ballista's order keeps the turn open");
    }

    @Test
    void kerackCutthroatMakesAnEnemyBleed() {
        // p0: 0 cutthroat, 1 | p1: 2 (5), 3
        var state = Given.state().hand(0, card(KERACK_CUTTHROAT), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        order(state, 0);
        choose(state, 2);
        assertEquals(-3, state.vitality(2));
        assertEquals(1, state.activePlayer(), "order spent: the turn ended");
    }

    @Test
    void tissaiaResetsTheOrdersOfMagesUsedThisTurn() {
        // p0: 0 ildiko, 1 (2) melee, 2 tissaia, 3 | p1: 4
        var state = Given.state().melee(0, card(ILDIKO), unit(1, 2)).hand(0, card(TISSAIA_DE_VRIES), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(0, state.charges(0));
        play(state, 2, Row.RANGED);
        assertEquals(1, state.activePlayer());
        assertEquals(1, state.charges(0));
    }

    /// Ends round 2 with a win for player 1, which starts round 3.
    private static GameState nextRound(Given given) {
        var state = given.melee(1, unit(2, 5)).hand(1, unit(3, 1)).round(2, 0).passed(1).build();
        apply(state, new Pass());
        assertEquals(3, state.round());
        return state;
    }
}
