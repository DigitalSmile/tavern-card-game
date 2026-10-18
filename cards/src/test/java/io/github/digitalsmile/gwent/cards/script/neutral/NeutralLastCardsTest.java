package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.event.Event.DeckShuffled;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.resolution.ChoiceKind;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralBaseSetCards.ALE_OF_THE_ANCESTORS;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralBaseSetCards.SUMMONING_CIRCLE;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.MAHAKAM_ALE;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards.SWALLOW;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCursedToadCards.MYSTERIOUS_PUZZLE_BOX;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralCursedToadCards.THING_FROM_THE_BOX;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralIronJudgmentCards.LIVING_ARMOR;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralIronJudgmentCards.OLGIERD_IMMORTAL;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralLeaderCards.LAMP_DJINN;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralWayOfTheWitcherCards.MAXII_VAN_DEKKAR;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Neutral cards of M2 slice 22 (the last in-scope cards, ADR 0034). Ids: player 0's cards in the order
/// added, then player 1's, then the four command-zone cards; created cards follow.
@Tag("data")
class NeutralLastCardsTest {

    @Test
    void summoningCircleChoosesAUnitAndCountsDownByItsNeighbours() {
        // p0: 0 (1) melee, 1 circle, deck 2 (cost 4), 3 | p1: 4
        var state = Given.state().melee(0, unit(0, 1)).hand(0, card(SUMMONING_CIRCLE)).deck(0, unit(2, 1), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 1, Row.MELEE);
        assertEquals(List.of(3, 2), options(state), "top first");
        choose(state, 2);
        assertEquals(List.of(2), state.remembered(1));
        assertEquals(4 - 1, state.counter(1), "one adjacent unit at the end of the turn");
    }

    @Test
    void summoningCircleSummonsTheChosenUnitAtZero() {
        // p0: 0 (1), 1 circle melee, 2, deck 3 | p1: 4
        var state = Given.state().melee(0, unit(0, 1), card(SUMMONING_CIRCLE)).hand(0, unit(2, 1)).deck(0, unit(3, 2))
                .hand(1, unit(4, 1)).build();
        state.remember(1, 3);
        state.setCounter(1, 1);
        play(state, 2, Row.RANGED);
        assertEquals(List.of(Zone.MELEE, Zone.GRAVEYARD), List.of(state.zoneOf(3), state.zoneOf(1)));
    }

    @Test
    void aleOfTheAncestorsMakesMahakamAleTasteBetter() {
        // p0: 0 ale, 1 (3) melee, 2 mahakam ale, 3 | p1: 4
        var state = Given.state().melee(0, card(ALE_OF_THE_ANCESTORS), unit(1, 3)).hand(0, card(MAHAKAM_ALE), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 1);
        assertEquals(3 + 3, state.power(1));
        assertEquals(1 << Infusions.ANCESTRAL_ALE, state.infusions(1));
        special(state, 2);
        choose(state, 1);
        assertEquals(6 + 2 + 5, state.power(1));
    }

    @Test
    void olgierdIgnoresOtherAbilitiesAndLivingArmorIsItsArmor() {
        // p0: 0 olgierd melee, 1 swallow, 2 living armor, 3 | p1: 4, 5
        var state = Given.state().melee(0, card(OLGIERD_IMMORTAL)).hand(0, card(SWALLOW), card(LIVING_ARMOR), unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        special(state, 1);
        choose(state, 0);
        assertEquals(10, state.power(0));
        play(state, 4, Row.MELEE);
        play(state, 2, Row.MELEE);
        assertEquals(List.of(10, 10), List.of(state.power(2), state.armor(2)));
    }

    @Test
    void maxiiMayShuffleThenSendsACardToTheBottom() {
        // p0: 0 maxii, 1, deck 2, 3, 4 (top) | p1: 5
        var keep = Given.state().hand(0, card(MAXII_VAN_DEKKAR), unit(1, 1)).deck(0, unit(2, 1), unit(3, 1), unit(4, 1))
                .hand(1, unit(5, 1)).build();
        var shuffle = keep.copy();
        play(keep, 0, Row.MELEE);
        assertEquals(List.of(ChoiceKind.OPTION, EffectContext.YES_NO),
                List.of(keep.pendingChoice().orElseThrow().kind(), options(keep)));
        choose(keep, 0);
        assertEquals(List.of(4, 3, 2), options(keep));
        choose(keep, 4);
        assertEquals(List.of(4, 2, 3), List.of(keep.cardAt(0, Zone.DECK, 0), keep.cardAt(0, Zone.DECK, 1),
                keep.cardAt(0, Zone.DECK, 2)));
        play(shuffle, 0, Row.MELEE);
        assertTrue(choose(shuffle, 1).contains(new DeckShuffled(0)));
        choose(shuffle, options(shuffle).getFirst());
        assertTrue(shuffle.pendingChoice().isEmpty());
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
