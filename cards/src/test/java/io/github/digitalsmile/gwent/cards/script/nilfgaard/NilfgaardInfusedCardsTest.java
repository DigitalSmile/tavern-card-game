package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static io.github.digitalsmile.gwent.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.GAUNTER_ODIMM;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.CAHIR_DYFFRYN;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.IMPRISONMENT;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.VANHEMAR;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardInfusedCards.*;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards.ALBA_PIKEMAN;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Nilfgaard cards of M2 slice 9 (Infused, the Cultists of The Eternal Eclipse).
@Tag("data")
class NilfgaardInfusedCardsTest {

    private static boolean has(GameState state, int id, int infusion) {
        return (state.infusions(id) & 1 << infusion) != 0;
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
    void vanMoorlehemServantCopiesStatusesBetweenEnemies() {
        // p0: 0 servant, 1 | p1: 2 (shield, lock) melee, 3 melee, 4
        var state = Given.state().hand(0, card(VAN_MOORLEHEM_SERVANT), unit(1, 1)).melee(1, unit(2, 5), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        state.addStatus(2, Status.SHIELD);
        state.addStatus(2, Status.LOCK);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        choose(state, 3);
        assertTrue(state.hasStatus(3, Status.SHIELD) && state.hasStatus(3, Status.LOCK));
        assertEquals(5, state.power(0), "3 + 2 statuses");
    }

    @Test
    void theEternalEclipseGathersItsCultists() {
        // p0: 0 eclipse, 1 master, 2 deacon, 3 | p1: 4, 5, 6
        var state = Given.state().hand(0, card(THE_ETERNAL_ECLIPSE), card(MASTER_OF_CEREMONIES),
                card(ETERNAL_ECLIPSE_DEACON), unit(3, 1)).hand(1, unit(4, 1), unit(5, 1), unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        int initiate = state.cardAt(0, Zone.MELEE, 1);
        assertEquals(ETERNAL_ECLIPSE_INITIATE, state.def(initiate).id(), "Prologue");
        play(state, 4, Row.MELEE);
        play(state, 1, Row.MELEE);
        apply(state, new EndTurn());
        assertEquals(1, state.counter(0), "a gold Cultist: Chapter 1");
        assertTrue(has(state, initiate, Infusions.CULTIST_FERVOR) && has(state, 1, Infusions.CULTIST_FERVOR)
                && has(state, 2, Infusions.CULTIST_FERVOR), "on the board and in the hand");
        assertFalse(has(state, 3, Infusions.CULTIST_FERVOR), "not a Cultist");
        play(state, 5, Row.MELEE);
        play(state, 2, Row.RANGED);
        choose(state, 3);
        assertTrue(state.hasCategory(3, Infusions.CULTIST), "the Deacon made a Cultist in the hand");
        assertEquals(List.of(4, 7, 1), List.of(state.power(initiate), state.power(1), state.counter(1)),
                "a bronze Cultist: boost 1, then the value grows");
    }

    @Test
    void masterOfCeremoniesPicksTwoGoldUnitsAtTheStartOfTheGame() {
        var cards = new ArrayList<CardDef>();
        cards.add(card(MASTER_OF_CEREMONIES));
        cards.add(card(CAHIR_DYFFRYN));
        cards.add(card(VANHEMAR));
        cards.add(card(TIBOR_EGGEBRACHT));
        IntStream.range(0, 21).forEach(i -> cards.add(unit(900 + i, 1)));
        var deck = new Deck(card(IMPRISONMENT), card(TACTICAL_ADVANTAGE), cards);
        var state = ENGINE.newMatch(new MatchSetup(RuleSet.STANDARD, 7, deck, deck)).state();
        for (int player = 0; player < 2; player++) {
            int owner = player;
            var picked = IntStream.range(0, state.instanceCount())
                    .filter(id -> state.owner(id) == owner && has(state, id, Infusions.CEREMONY)).boxed().toList();
            assertEquals(2, picked.size());
            picked.forEach(id -> assertTrue(state.hasCategory(id, Infusions.CULTIST)));
            picked.forEach(id -> assertTrue(List.of(CAHIR_DYFFRYN, VANHEMAR, TIBOR_EGGEBRACHT).contains(state.def(id).id())));
        }
    }

    @Test
    void theCeremonyHitsTheWeakestInfusedEnemyWithThreeCultists() {
        // p0: 0 cahir (hand, ceremony), 1, 2 deacons (melee) | p1: 3 (6, infused) melee, 4 (2) melee, 5
        var state = Given.state().hand(0, card(CAHIR_DYFFRYN))
                .melee(0, card(ETERNAL_ECLIPSE_DEACON), card(ETERNAL_ECLIPSE_DEACON))
                .melee(1, unit(3, 6), unit(4, 2)).hand(1, unit(5, 1)).build();
        state.addCategory(0, Infusions.CULTIST);
        state.setInfusions(0, 1 << Infusions.CEREMONY);
        state.setInfusions(3, 1 << Infusions.TOXIN);
        play(state, 0, Row.RANGED);
        while (state.pendingChoice().isPresent()) {
            choose(state, state.pendingChoice().get().options().getFirst());
        }
        assertEquals(List.of(3, 2), List.of(state.power(3), state.power(4)), "the infused one, not the weakest");
    }

    @Test
    void theInitiatesMarkHurtsAndReturnsAsACultist() {
        // p0: 0 initiate (melee), 1 deacon, 2 | p1: 3 (4) melee, 4
        var state = Given.state().melee(0, card(ETERNAL_ECLIPSE_INITIATE)).hand(0, card(ETERNAL_ECLIPSE_DEACON), unit(2, 1))
                .melee(1, unit(3, 4)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 3);
        assertTrue(has(state, 3, Infusions.INITIATE_MARK));
        play(state, 1, Row.MELEE);
        choose(state, 2);
        assertEquals(3, state.power(3), "its opponent played a Cultist");
        state.setPower(3, 1);
        play(state, 4, Row.RANGED);
        play(state, 2, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        int copy = state.cardAt(0, Zone.MELEE, state.zoneSize(0, Zone.MELEE) - 1);
        assertEquals(state.def(3).id(), state.def(copy).id(), "a base copy on the opposite row");
        assertTrue(state.hasCategory(copy, Infusions.CULTIST));
        assertEquals(4, state.power(copy), "initiate, deacon, the new Cultist and the copy itself");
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
}
