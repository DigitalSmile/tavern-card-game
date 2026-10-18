package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersBaseSetCards.WILD_HUNT_RIDER;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersMasterMirrorCards.*;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.AUBERON_CONQUEROR;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.AUBERON_INVADER;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.RED_RIDERS_CHARGE;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.RED_RIDERS_PRECISION;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.RED_RIDERS_SPREAD;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters cards of the Master Mirror set and their tokens (slice 3d). Ids: player 0's cards in the order
/// added, then player 1's; a spawned card is the newest instance. Playing a card ends the turn (and starts the
/// opponent's, whose row effects tick), so a turn-end ability is reached by playing a filler.
@Tag("data")
class MonstersMasterMirrorCardsTest {

    private static final int ENEMY_MELEE = new RowRef(1, Row.MELEE).code();
    private static final int ENEMY_RANGED = new RowRef(1, Row.RANGED).code();

    private static int power(int cardId) {
        return card(cardId).power();
    }

    private static List<Integer> instancesOf(GameState state, int cardId) {
        return IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == cardId).boxed().toList();
    }

    /// Ends the round with a win for player 1, which starts the next one.
    private static GameState nextRound(Given given) {
        var state = given.melee(1, unit(90, 5)).hand(1, unit(91, 1)).passed(1).build();
        apply(state, new Pass());
        return state;
    }

    @Test
    void auberonKingSpawnsAndPlaysARandomBronzeWildHuntUnit() {
        // p0: 0 auberon | p1: 1 (1) melee, 2
        var state = Given.state().hand(0, card(AUBERON_KING)).melee(1, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, Row.RANGED.ordinal());
        int created = state.instanceCount() - 1;
        assertTrue(state.hasCategory(created, "Wild Hunt"));
        assertEquals(CardColor.BRONZE, state.def(created).color());
        assertEquals(Zone.RANGED, state.zoneOf(created));
    }

    @Test
    void auberonEvolvesIntoTheInvaderAndWithDevotionIntoTheConqueror() {
        var king = nextRound(Given.state().home(0, Faction.MONSTERS).hand(0, card(AUBERON_KING), unit(1, 1)));
        assertEquals(2, king.round());
        assertEquals(AUBERON_INVADER, king.def(0).id());

        var invader = nextRound(Given.state().home(0, Faction.MONSTERS).hand(0, card(AUBERON_INVADER), unit(1, 1)).round(2, 0));
        assertEquals(AUBERON_CONQUEROR, invader.def(0).id(), "Devotion: no Neutral card in the starting deck");
        var neutral = nextRound(Given.state().home(0, Faction.MONSTERS).hand(0, card(AUBERON_INVADER),
                unit(1, 1, Faction.NEUTRAL, CardColor.BRONZE, 4)).round(2, 0));
        assertEquals(AUBERON_INVADER, neutral.def(0).id(), "a Neutral card breaks Devotion");
    }

    @Test
    void auberonInvaderCreatesAndPlaysABronzeWildHuntUnit() {
        // p0: 0 invader | p1: 1 (1) melee, 2
        var state = Given.state().hand(0, card(AUBERON_INVADER)).melee(1, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(3, options(state).size());
        options(state).forEach(id -> assertTrue(card(id).categories().contains("Wild Hunt")));
        choose(state, options(state).getFirst());
        choose(state, Row.RANGED.ordinal());
        assertTrue(state.hasCategory(state.instanceCount() - 1, "Wild Hunt"));
    }

    @Test
    void auberonConquerorPlaysABronzeWildHuntUnitFromTheStartingDeckAndBoostsWildHuntUnits() {
        // p0: 0 conqueror, 1 rider; deck 2 | p1: 3, 4
        var state = Given.state().hand(0, card(AUBERON_CONQUEROR), card(WILD_HUNT_RIDER)).deck(0, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.VEIL));
        assertEquals(List.of(WILD_HUNT_RIDER), options(state));
        choose(state, WILD_HUNT_RIDER);
        choose(state, Row.RANGED.ordinal());
        int spawned = state.instanceCount() - 1;
        assertEquals(power(WILD_HUNT_RIDER) + 1, state.power(spawned), "played, so boosted");
        play(state, 3, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(power(WILD_HUNT_RIDER) + 1, state.power(1));
    }

    @Test
    void eredinFreezesARowAndDominantMakesFrostHitHarder() {
        // p0: 0 eredin | p1: 1 (5) melee, 2
        var dominant = Given.state().hand(0, card(EREDIN_BREACC_GLAS)).melee(1, unit(1, 5)).hand(1, unit(2, 1)).build();
        play(dominant, 0, Row.MELEE);
        choose(dominant, ENEMY_MELEE);
        assertEquals(Optional.of(RowEffect.FROST), dominant.rowEffect(1, Row.MELEE));
        assertEquals(5 - 3, dominant.power(1), "Frost by 2 and 1 with Dominance");

        // p0: 0 eredin | p1: 1 (20) melee, 2
        var weak = Given.state().hand(0, card(EREDIN_BREACC_GLAS)).melee(1, unit(1, 20)).hand(1, unit(2, 1)).build();
        play(weak, 0, Row.MELEE);
        choose(weak, ENEMY_MELEE);
        assertEquals(20 - 2, weak.power(1));
    }

    @Test
    void ardGaethFreezesBothEnemyRowsAndEchoes() {
        // p0: 0 ard gaeth, 1 | p1: 2 (9) melee, 3 (9) ranged, 4
        var state = Given.state().hand(0, card(ARD_GAETH), unit(1, 1)).melee(1, unit(2, 9)).ranged(1, unit(3, 9))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        assertEquals(List.of(7, 7), List.of(state.power(2), state.power(3)));
        assertEquals(3 - 1, state.rowEffectTurns(1, Row.MELEE));
        assertEquals(3 - 1, state.rowEffectTurns(1, Row.RANGED));

        var echo = nextRound(Given.state().graveyard(0, card(ARD_GAETH)).hand(0, unit(1, 1)));
        assertEquals(Zone.HAND, echo.zoneOf(0), "on top of the deck, then drawn at the round's start");
        assertTrue(echo.doomedOffBoard(0));
    }

    @Test
    void winterQueenComesFromTheDeckOnDoubleFrostAndGrowsOnFrostOnceBothPassed() {
        // p0: 0, 1; deck 2 queen | p1: 3, 4
        var state = Given.state().home(0, Faction.MONSTERS).hand(0, unit(0, 1), unit(1, 1)).deck(0, card(WINTER_QUEEN))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 2);
        play(state, 0, Row.MELEE);
        assertEquals(Zone.DECK, state.zoneOf(2), "Frost on one enemy row only");
        state.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 2);
        play(state, 3, Row.MELEE);
        assertEquals(Zone.DECK, state.zoneOf(2), "not at the end of the opponent's turn");

        // p0: 0 filler; deck 1 queen | p1: 2, 3
        var both = Given.state().home(0, Faction.MONSTERS).hand(0, unit(0, 1)).deck(0, card(WINTER_QUEEN)).hand(1, unit(2, 1), unit(3, 1)).build();
        both.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 2);
        both.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 2);
        play(both, 0, Row.MELEE);
        assertEquals(Zone.RANGED, both.zoneOf(1));

        // p0: 0 queen ranged, 1 | p1: 2 (1) melee, 3
        var passing = Given.state().home(0, Faction.MONSTERS).ranged(0, card(WINTER_QUEEN)).hand(0, unit(1, 1)).melee(1, unit(2, 1))
                .hand(1, unit(3, 1)).passed(1).build();
        passing.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.FROST), 2);
        passing.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 3);
        apply(passing, new Pass());
        assertEquals(power(WINTER_QUEEN) + 2 * (2 + 3), passing.roundScore(1, 0), "boosted before the round ends");
    }

    @Test
    void theApiarianPhantomStrikesFromTheMeleeRowOrGrows() {
        // p0: 0 phantom | p1: 1 (9) melee, 2
        var striking = Given.state().hand(0, card(THE_APIARIAN_PHANTOM)).melee(1, unit(1, 9)).hand(1, unit(2, 1)).build();
        play(striking, 0, Row.MELEE);
        assertTrue(striking.hasStatus(0, Status.VEIL));
        order(striking, 0);
        choose(striking, 1);
        assertEquals(6, striking.power(1));
        assertEquals(power(THE_APIARIAN_PHANTOM), striking.power(0), "the Order used");

        // p0: 0 phantom | p1: 1 (9) melee, 2
        var waiting = Given.state().hand(0, card(THE_APIARIAN_PHANTOM)).melee(1, unit(1, 9)).hand(1, unit(2, 1)).build();
        play(waiting, 0, Row.RANGED);
        assertFalse(canUseOrder(waiting, 0));
        assertEquals(power(THE_APIARIAN_PHANTOM) + 1, waiting.power(0), "Order (Melee) unusable on the ranged row");
    }

    @Test
    void redRidersSpawnsAndPlaysTheChosenOption() {
        // p0: 0 red riders | p1: 1 (9) melee, 2 (9) ranged, 3
        var precision = Given.state().hand(0, card(RED_RIDERS)).melee(1, unit(1, 9)).ranged(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        special(precision, 0);
        assertEquals(List.of(RED_RIDERS_PRECISION, RED_RIDERS_CHARGE, RED_RIDERS_SPREAD), options(precision));
        choose(precision, RED_RIDERS_PRECISION);
        choose(precision, ENEMY_RANGED);
        assertEquals(4 - 1, precision.rowEffectTurns(1, Row.RANGED));
        assertTrue(precision.rowEffect(1, Row.MELEE).isEmpty());

        var spread = Given.state().hand(0, card(RED_RIDERS)).melee(1, unit(1, 9)).ranged(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        special(spread, 0);
        choose(spread, RED_RIDERS_SPREAD);
        assertEquals(List.of(2 - 1, 2 - 1), List.of(spread.rowEffectTurns(1, Row.MELEE), spread.rowEffectTurns(1, Row.RANGED)));

        // p0: 0 red riders, 1 rider melee (damaged) | p1: 2 (9) melee, 3
        var charge = Given.state().hand(0, card(RED_RIDERS)).melee(0, card(WILD_HUNT_RIDER)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1)).build();
        charge.setPower(1, 1);
        special(charge, 0);
        choose(charge, RED_RIDERS_CHARGE);
        choose(charge, ENEMY_MELEE);
        assertEquals(List.of(1), options(charge), "a bronze Wild Hunt unit");
        choose(charge, 1);
        choose(charge, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, charge.zoneOf(1));
        assertEquals(power(WILD_HUNT_RIDER), charge.power(1), "replayed: reset");
        assertEquals(2 - 1, charge.rowEffectTurns(1, Row.MELEE));
    }

    @Test
    void wildHuntBruiserMovesAnEnemyAndHurtsItOnAFrostRow() {
        // p0: 0 bruiser | p1: 1 (10) melee, 2 (20) ranged, 3
        var frost = Given.state().hand(0, card(WILD_HUNT_BRUISER)).melee(1, unit(1, 10)).ranged(1, unit(2, 20))
                .hand(1, unit(3, 1)).build();
        frost.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 2);
        play(frost, 0, Row.MELEE);
        choose(frost, 1);
        assertEquals(Zone.RANGED, frost.zoneOf(1));
        assertEquals(10 - 2, frost.power(1), "Frost then hits the higher unit");
        assertEquals(20 - 2, frost.power(2));

        // p0: 0 bruiser | p1: 1 (10) melee, 2
        var dry = Given.state().hand(0, card(WILD_HUNT_BRUISER)).melee(1, unit(1, 10)).hand(1, unit(2, 1)).build();
        play(dry, 0, Row.MELEE);
        choose(dry, 1);
        assertEquals(Zone.RANGED, dry.zoneOf(1));
        assertEquals(10, dry.power(1));
    }

    @Test
    void naglfarCrewFreezesARowAndGrowsFacingFrost() {
        // p0: 0 crew, 1 | p1: 2 (9) melee, 3, 4
        var facing = Given.state().hand(0, card(NAGLFAR_CREW), unit(1, 1)).melee(1, unit(2, 9))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        play(facing, 0, Row.MELEE);
        choose(facing, ENEMY_MELEE);
        assertEquals(power(NAGLFAR_CREW) + 1, facing.power(0));
        play(facing, 3, Row.RANGED);
        play(facing, 1, Row.RANGED);
        assertEquals(power(NAGLFAR_CREW) + 2, facing.power(0), "one more turn of Frost");

        // p0: 0 crew | p1: 1 (9) melee, 2
        var away = Given.state().hand(0, card(NAGLFAR_CREW)).melee(1, unit(1, 9)).hand(1, unit(2, 1)).build();
        play(away, 0, Row.RANGED);
        choose(away, ENEMY_MELEE);
        assertEquals(power(NAGLFAR_CREW), away.power(0));
    }

    @Test
    void naglfarTaskmasterPurifiesAnEnemyOrWithDominanceAnyUnit() {
        // p0: 0 taskmaster, 1 (1) melee | p1: 2 (1) melee, 3
        var dominant = Given.state().hand(0, card(NAGLFAR_TASKMASTER)).melee(0, unit(1, 1)).melee(1, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        dominant.addStatus(2, Status.SHIELD);
        play(dominant, 0, Row.MELEE);
        assertEquals(List.of(1, 2), options(dominant));
        choose(dominant, 2);
        assertFalse(dominant.hasStatus(2, Status.SHIELD));

        // p0: 0 taskmaster, 1 (1) melee | p1: 2 (20) melee, 3
        var weak = Given.state().hand(0, card(NAGLFAR_TASKMASTER)).melee(0, unit(1, 1)).melee(1, unit(2, 20))
                .hand(1, unit(3, 1)).build();
        play(weak, 0, Row.MELEE);
        assertEquals(List.of(2), options(weak));
    }

    @Test
    void aenElleConquerorDestroysItselfWithoutDevotion() {
        // p0: 0 conqueror | p1: 1
        var devoted = Given.state().home(0, Faction.MONSTERS).hand(0, card(AEN_ELLE_CONQUEROR)).hand(1, unit(1, 1)).build();
        play(devoted, 0, Row.MELEE);
        assertEquals(Zone.MELEE, devoted.zoneOf(0));
        assertTrue(devoted.hasStatus(0, Status.VEIL));

        // p0: 0 conqueror, 1 neutral | p1: 2
        var neutral = Given.state().home(0, Faction.MONSTERS).hand(0, card(AEN_ELLE_CONQUEROR), unit(1, 1, Faction.NEUTRAL, CardColor.BRONZE, 4))
                .hand(1, unit(2, 1)).build();
        play(neutral, 0, Row.MELEE);
        assertEquals(Zone.GRAVEYARD, neutral.zoneOf(0));
    }
}
