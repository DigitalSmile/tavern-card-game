package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.invariant.InvariantChecker;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersBaseSetCards.DEVANA_RUNESTONE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.STAMMELFORDS_TREMORS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.THUNDERBOLT;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCursedToadCards.*;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.LAMP_DJINN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.DAZHBOG_RUNESTONE;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.ZORIA_RUNESTONE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.MORANA_RUNESTONE;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.STRIBOG_RUNESTONE;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests of [NeutralCursedToadCards] (the Cursed Toad set, ADR 0031). Ids: player 0's cards in the order added, then
/// player 1's; created cards follow.
@Tag("data")
class NeutralCursedToadCardsTest {

    @Test
    void aerondightBoostsTheWeakestAllyByTheExcessDamage() {
        // p0: 0 aerondight (damage 5), 1, 2 (2), 3 (4) melee | p1: 4 (3) melee, 5
        var state = Given.state().hand(0, card(AERONDIGHT), unit(1, 1)).melee(0, unit(2, 2), unit(3, 4))
                .melee(1, unit(4, 3)).hand(1, unit(5, 1)).build();
        state.setCounter(0, 5);
        special(state, 0);
        choose(state, 4);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(4));
        assertEquals(List.of(2 + 2, 4), List.of(state.power(2), state.power(3)), "5 damage on 3 power: 2 excess");
    }

    @Test
    void aerondightSharpensWhereverItIsWhileItsOwnerLeads() {
        // p0: 0 aerondight hand, 1, deck 2 aerondight, graveyard 3 aerondight, 4 (5) melee | p1: 5 (1) melee, 6
        var state = Given.state().hand(0, card(AERONDIGHT), unit(1, 1)).deck(0, card(AERONDIGHT))
                .graveyard(0, card(AERONDIGHT)).melee(0, unit(4, 5)).melee(1, unit(5, 1)).hand(1, unit(6, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(List.of(1, 1, 1), List.of(state.counter(0), state.counter(2), state.counter(3)));
        play(state, 6, Row.MELEE);
        assertEquals(1, state.counter(0), "not at the end of the opponent's turn");

        // p0: 0 aerondight, 1 | p1: 2 (9) melee, 3
        var behind = Given.state().hand(0, card(AERONDIGHT), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        play(behind, 1, Row.MELEE);
        assertEquals(0, behind.counter(0));
    }

    @Test
    void arcaneTomePlaysASpecialAndCrossesToTheOpponentWhoLosesItUnused() {
        // p0: 0 tome, 1, deck 2 tremors | p1: 3 (5) melee, 4, 5
        var state = Given.state().hand(0, card(ARCANE_TOME), unit(1, 1)).deck(0, card(STAMMELFORDS_TREMORS))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        order(state, 0);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(4, state.power(3));
        assertEquals(List.of(1, Zone.MELEE), List.of(state.sideOf(0), state.zoneOf(0)));
        assertEquals(1, state.activePlayer());
        play(state, 4, Row.MELEE);
        apply(state, new EndTurn());
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0), "not used on its Cooldown-free turn");
        assertEquals(0, state.owner(0));
    }

    @Test
    void arcaneTomeIsDestroyedUnusedOrWithoutRoomAcross() {
        // p0: 0 tome, 1 | p1: 2
        var unused = Given.state().hand(0, card(ARCANE_TOME), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(unused, 0, Row.MELEE);
        apply(unused, new EndTurn());
        assertEquals(Zone.GRAVEYARD, unused.zoneOf(0));

        // p0: 0 tome, 1 | p1: a full melee row, then a hand card
        int limit = RuleSet.STANDARD.rowLimit();
        var full = Given.state().hand(0, card(ARCANE_TOME), unit(1, 1))
                .melee(1, IntStream.range(0, limit).mapToObj(i -> unit(10 + i, 1)).toArray(CardDef[]::new))
                .hand(1, unit(2, 1)).build();
        play(full, 0, Row.MELEE);
        order(full, 0);
        assertEquals(Zone.GRAVEYARD, full.zoneOf(0));
    }

    @Test
    void vialBoostsAndGivesVitality() {
        // p0: 0 vial, 1 (3) melee, 2 | p1: 3
        var state = Given.state().melee(0, card(VIAL_OF_FORBIDDEN_KNOWLEDGE), unit(1, 3)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 1);
        assertEquals(List.of(7, 4), List.of(state.power(1), state.vitality(1)));
    }

    @Test
    void vialsUnsealThemselvesWhenBothPlayersBringOne() {
        var both = newMatch(true);
        for (int vial : List.of(24, 49)) {
            assertTrue(both.zoneOf(vial).isRow(), "summoned " + vial);
            assertEquals(VIAL_OF_FORBIDDEN_KNOWLEDGE_UNSEALED, both.def(vial).id());
            assertTrue(both.hasStatus(vial, Status.DOOMED));
        }
        var one = newMatch(false);
        assertFalse(one.zoneOf(24).isRow());
        assertEquals(VIAL_OF_FORBIDDEN_KNOWLEDGE, one.def(24).id());
    }

    @Test
    void ornateCenserBoostsByTheDamageDealtOrDamagesByTheBoostGiven() {
        // p0: 0 censer, 1, 2 (2) melee | p1: 3 (5) melee, 4
        var state = Given.state().hand(0, card(ORNATE_CENSER), unit(1, 1)).melee(0, unit(2, 2)).melee(1, unit(3, 5))
                .hand(1, unit(4, 1)).build();
        state.addDamageThisTurn(1, 3);
        state.addBoostThisTurn(0, 2);
        var other = state.copy();
        special(state, 0);
        assertEquals(List.of(2, 3), options(state));
        choose(state, 2);
        assertEquals(2 + 3, state.power(2));
        special(other, 0);
        choose(other, 3);
        assertEquals(5 - 2, other.power(3));
    }

    @Test
    void trollPorterTradesTheHandOnTheMeleeRowOnly() {
        // p0: 0 porter, 1, 2, deck 3, 4, 5 (top) | p1: 6
        var state = Given.state().hand(0, card(TROLL_PORTER), unit(1, 1), unit(2, 1))
                .deck(0, unit(3, 1), unit(4, 1), unit(5, 1)).hand(1, unit(6, 1)).build();
        var ranged = state.copy();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(Zone.BANISHED, Zone.BANISHED), List.of(state.zoneOf(1), state.zoneOf(2)));
        assertEquals(List.of(Zone.DECK, Zone.HAND, Zone.HAND), List.of(state.zoneOf(3), state.zoneOf(4), state.zoneOf(5)));
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(Zone.HAND, Zone.HAND), List.of(ranged.zoneOf(1), ranged.zoneOf(2)));
    }

    @Test
    void runemageWidensCreateAndPlaysARunestone() {
        // p0: 0 runemage, 1 | p1: 2
        var state = Given.state().hand(0, card(RUNEMAGE), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(5, state.createOffers(0));
        assertEquals(GameState.DEFAULT_CREATE_OFFERS, state.createOffers(1));
        assertEquals(Set.of(ZORIA_RUNESTONE, DAZHBOG_RUNESTONE, DEVANA_RUNESTONE, MORANA_RUNESTONE, STRIBOG_RUNESTONE),
                Set.copyOf(options(state)),
                "the scripted Runestones");
        choose(state, ZORIA_RUNESTONE);
        assertEquals(5, options(state).size(), "the Runestone's own Create shows 5 options");
    }

    @Test
    void goldenNekkerPlaysTheTopUnitSpecialAndArtifactOfACheapDeck() {
        // p0: 0 nekker, 1, deck 2 thunderbolt, 3, 4 tremors, 5 (3, top) | p1: 6 (4) melee, 7
        var state = Given.state().hand(0, card(GOLDEN_NEKKER), unit(1, 1))
                .deck(0, card(THUNDERBOLT), unit(3, 2), card(STAMMELFORDS_TREMORS), unit(5, 3))
                .melee(1, unit(6, 4)).hand(1, unit(7, 1)).build();
        special(state, 0);
        choose(state, Row.MELEE.ordinal());
        assertEquals(List.of(Zone.MELEE, Zone.GRAVEYARD), List.of(state.zoneOf(5), state.zoneOf(4)));
        assertEquals(3, state.power(6), "Tremors hit the enemy");
        choose(state, Row.RANGED.ordinal());
        choose(state, 5);
        assertEquals(List.of(Zone.RANGED, Zone.DECK), List.of(state.zoneOf(2), state.zoneOf(3)));
        assertEquals(3 + 3, state.power(5), "Thunderbolt's Deploy boosted the unit");
    }

    @Test
    void goldenNekkerDoesNothingWithATenProvisionCard() {
        // p0: 0 nekker, 1 (10 provisions), deck 2 | p1: 3
        var state = Given.state().hand(0, card(GOLDEN_NEKKER), unit(1, 1, Faction.NEUTRAL, CardColor.GOLD, 10))
                .deck(0, unit(2, 1)).hand(1, unit(3, 1)).build();
        special(state, 0);
        assertEquals(Zone.DECK, state.zoneOf(2));
    }

    @Test
    void yenneferSpawnsHerIllusionAndItsBasePowerStrikesTheWeakestEnemy() {
        // p0: 0 yennefer, 1 | p1: 2 (3), 3 (6) melee, 4; then the illusion
        var state = Given.state().hand(0, card(YENNEFER_ILLUSIONIST), unit(1, 1)).melee(1, unit(2, 3), unit(3, 6))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        int illusion = state.instanceCount() - 1;
        assertEquals(YENNEFERS_ILLUSION, state.def(illusion).id());
        assertEquals(List.of(0, illusion), List.of(state.cardAt(0, Zone.MELEE, 0), state.cardAt(0, Zone.MELEE, 1)));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2), "4 damage from the Illusion's base power");
        assertEquals(5 + 1, state.power(0), "Deathblow");
        assertEquals(6, state.power(3));
    }

    @Test
    void theIllusionVanishesWhenItTakesDamage() {
        // p0: 0 illusion melee, 1 | p1: 2 tremors, 3
        var state = Given.state().melee(0, card(YENNEFERS_ILLUSION)).hand(0, unit(1, 1))
                .hand(1, card(STAMMELFORDS_TREMORS), unit(3, 1)).turnOf(1).build();
        state.addStatus(0, Status.DOOMED);
        special(state, 2);
        assertEquals(Zone.BANISHED, state.zoneOf(0));
    }

    @Test
    void trissDamagesAnEnemyRowFromMeleeAndBoostsAnAlliedRowFromRanged() {
        // p0: 0 triss, 1 | p1: 2 (5), 3 (4) melee, 4 (6) ranged, 5
        var melee = Given.state().hand(0, card(TRISS_METEOR_SHOWER), unit(1, 1)).melee(1, unit(2, 5), unit(3, 4))
                .ranged(1, unit(4, 6)).hand(1, unit(5, 1)).build();
        play(melee, 0, Row.MELEE);
        assertEquals(List.of(new RowRef(1, Row.MELEE).code(), new RowRef(1, Row.RANGED).code()), options(melee));
        choose(melee, new RowRef(1, Row.MELEE).code());
        assertEquals(List.of(3, 2, 6), List.of(melee.power(2), melee.power(3), melee.power(4)));

        // p0: 0 triss, 1, 2 (5) melee | p1: 3
        var ranged = Given.state().hand(0, card(TRISS_METEOR_SHOWER), unit(1, 1)).melee(0, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        play(ranged, 0, Row.RANGED);
        choose(ranged, new RowRef(0, Row.MELEE).code());
        assertEquals(5 + 2, ranged.power(2));
    }

    /// A match of 24 units and a Vial for player 0, and for player 1 the same deck with or without it.
    private static GameState newMatch(boolean bothVials) {
        var cards = new ArrayList<CardDef>();
        IntStream.range(0, 24).forEach(i -> cards.add(unit(900 + i, 1)));
        var other = new ArrayList<>(cards);
        cards.add(card(VIAL_OF_FORBIDDEN_KNOWLEDGE));
        other.add(bothVials ? card(VIAL_OF_FORBIDDEN_KNOWLEDGE) : unit(950, 1));
        var state = ENGINE.newMatch(new MatchSetup(RuleSet.STANDARD, 3,
                new Deck(TestCards.LEADER, TestCards.STRATAGEM, cards),
                new Deck(TestCards.LEADER, TestCards.STRATAGEM, other))).state();
        InvariantChecker.requireValid(state);
        return state;
    }

    @Test
    void eltibaldCursesAnEnemyAndCursedCardsCutItsCooldown() {
        // p0: 0 eltibald (melee), 1, 2 | p1: 3 (6) melee, 4, 5
        var state = Given.state().melee(0, card(ELTIBALD)).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 6)).hand(1, unit(4, 1), unit(5, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 3);
        assertEquals(3, state.cooldown(0));
        play(state, 1, Row.MELEE);
        assertEquals(5, state.power(3), "the infused unit's opponent (Eltibald's side) played a card");
        play(state, 4, Row.MELEE);
        assertEquals(5, state.power(3), "its own side's plays don't hurt");
    }

    @Test
    void thePuzzleBoxTurnsTheDearestChosenCardIntoTheThing() {
        // p0: 0 box, 1 (cost 10), 2, 3 | p1: 4, 5
        var state = Given.state().hand(0, card(MYSTERIOUS_PUZZLE_BOX), unit(1, 1, Faction.NEUTRAL, CardColor.GOLD, 10),
                unit(2, 1), unit(3, 1)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(1, Zone.MELEE), List.of(state.sideOf(0), state.zoneOf(0)), "Disloyal");
        int djinn = state.cardAt(0, Zone.MELEE, 0);
        assertEquals(List.of(LAMP_DJINN, 7), List.of(state.def(djinn).id(), state.power(djinn)));
        assertEquals(List.of(1, 2, 3), options(state));
        choose(state, 1);
        assertEquals(1, state.activePlayer());
        play(state, 4, Row.MELEE);
        order(state, 0);
        assertEquals(List.of(5), options(state), "the opponent picks from their own hand");
        choose(state, 5);
        assertEquals(List.of(THING_FROM_THE_BOX, 5), List.of(state.def(1).id(), state.def(5).id()),
                "only the highest provision cost");
        assertEquals(Zone.BANISHED, state.zoneOf(0));
    }

    @Test
    void thePuzzleBoxBreaksWithAdrenaline() {
        // p0: 0 box, 1 | p1: 2
        var state = Given.state().hand(0, card(MYSTERIOUS_PUZZLE_BOX), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.pendingChoice().isEmpty());
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        assertEquals(LAMP_DJINN, state.def(state.cardAt(0, Zone.MELEE, 0)).id());
    }
}
