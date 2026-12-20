package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.ALZURS_THUNDER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.MASTERCRAFTED_SPEAR;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeVeteranCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Skellige base set's Veteran cards (ADR 0111). Ids: player 0's cards in the order added, then
/// player 1's.
@Tag("data")
class SkelligeVeteranCardsTest {

    @Test
    void aVeteranGrowsItsBasePowerAtTheStartOfTheSecondRoundWhereverItIs() {
        // p0: 0 greatsword, 1 | p1: 2, 3
        var state = Given.state().hand(0, card(AN_CRAITE_GREATSWORD), unit(1, 1)).hand(1, unit(2, 1), unit(3, 1)).build();
        apply(state, new Pass());
        apply(state, new Pass());
        assertEquals(2, state.round());
        assertEquals(11, state.basePower(0));
        assertEquals(11, state.power(0));
    }

    @Test
    void anCraiteGreatswordWoundsItselfAndHealsWheneverAnEnemyTakesDamage() {
        // p0: 0 greatsword, 1 thunder, 2 | p1: 3 (20) melee, 4, 5
        var state = Given.state().hand(0, card(AN_CRAITE_GREATSWORD), card(ALZURS_THUNDER), unit(2, 1))
                .melee(1, unit(3, 20)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(4, state.power(0));
        play(state, 4, Row.MELEE);
        special(state, 1);
        choose(state, 3);
        assertEquals(15, state.power(3));
        assertEquals(5, state.power(0), "healed by 1");
    }

    @Test
    void kingBranCountsExcessDamageOnEnemiesFromTheHand() {
        // p0: 0 spear, 1 bran | p1: 2 (2) melee, 3 (5) melee, 4
        var state = Given.state().hand(0, card(MASTERCRAFTED_SPEAR), card(KING_BRAN)).melee(1, unit(2, 2), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 2);
        choose(state, 3);
        assertEquals(1, state.power(3), "the Spear's excess");
        assertEquals(1, state.counter(1), "one excess, wherever Bran waits");
        play(state, 4, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(6, state.power(1), "5, boosted by the value");
    }

    @Test
    void kingBranTriggersTheVeteranAbilityOfTheStartingDeckAtTheStartOfTheGame() {
        // p0's deck: 0 bran, 1 greatsword, 2 a plain unit
        var deck0 = new Deck(TestCards.LEADER, TestCards.STRATAGEM,
                List.of(card(KING_BRAN), card(AN_CRAITE_GREATSWORD), unit(3, 3)));
        var deck1 = new Deck(TestCards.LEADER_NG, TestCards.STRATAGEM, List.of(unit(4, 4), unit(5, 5)));
        var state = ENGINE.newMatch(new MatchSetup(RuleSet.STANDARD, 11, deck0, deck1)).state();
        assertEquals(6, state.basePower(0));
        assertEquals(11, state.basePower(1));
        assertEquals(3, state.basePower(2), "not a Veteran");
    }

    @Test
    void eistTuirseachDrawsDiscardsAndSummonsTheDiscardedUnit() {
        // p0: 0 eist, 1 (3); deck 2 (6) | p1: 3, 4, 5 damaged melee, 6
        var state = Given.state().hand(0, card(EIST_TUIRSEACH), unit(1, 3)).deck(0, unit(2, 6))
                .melee(1, unit(3, 5), unit(4, 5), unit(5, 5)).hand(1, unit(6, 1)).build();
        List.of(3, 4, 5).forEach(id -> state.setPower(id, 4));
        play(state, 0, Row.MELEE);
        assertEquals(Zone.HAND, state.zoneOf(2), "Bloodthirst 3: drawn");
        assertEquals(List.of(1, 2), options(state));
        choose(state, 1);
        assertEquals(Zone.MELEE, state.zoneOf(1), "Discarded, then Summoned to Eist's row");
        assertEquals(1, state.counter(0));
    }

    @Test
    void draigBonDhuBuriesAWarriorAndTriggersAVeteranInTheGraveyard() {
        // p0: 0 draig, 1; deck 2 greatsword, 3 | p1: 4, 5
        var state = Given.state().hand(0, card(DRAIG_BON_DHU), unit(1, 1)).deck(0, card(AN_CRAITE_GREATSWORD), unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state), "a bronze Warrior");
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertTrue(canUseOrder(state, 0), "Zeal");
        order(state, 0);
        choose(state, 2);
        assertEquals(11, state.basePower(2));
    }
}
