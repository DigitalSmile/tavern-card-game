package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.Harness.apply;
import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelMasterMirrorCards.*;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.DRYADS_CARESS;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.EITHNE_MOTHER;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.EITHNE_WRATH_OF_BROKILON;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.SHAPING_NATURE_BOOST;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.SHAPING_NATURE_VEIL;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.SHAPING_NATURE_VITALITY;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.WANDERING_TREANT;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelTokenCards.YOUNG_DRYAD;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Scoia'tael cards of the Master Mirror set. Ids: player 0's cards in the order added, then
/// player 1's; created cards follow.
@Tag("data")
class ScoiataelMasterMirrorCardsTest {

    /// A Neutral unit: a starting deck with it has no Devotion.
    private static final CardDef NEUTRAL = unit(50, 1, Faction.NEUTRAL, CardColor.BRONZE, 4);

    private static List<Integer> row(GameState state, int side, Row row) {
        return Arrays.stream(state.cards(side, row.zone())).boxed().toList();
    }

    private static List<Integer> cardIds(GameState state, List<Integer> ids) {
        return ids.stream().map(id -> state.def(id).id()).toList();
    }

    @Test
    void eithneYoungQueenSpawnsAYoungDryadOnItsRow() {
        // p0: 0 eithne, 1 | p1: 2
        var state = Given.state().hand(0, card(EITHNE_YOUNG_QUEEN), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(EITHNE_YOUNG_QUEEN, YOUNG_DRYAD), cardIds(state, row(state, 0, Row.RANGED)));
    }

    @Test
    void eithneEvolvesIntoMotherThenIntoWrathOnlyWithDevotion() {
        for (boolean devotion : new boolean[]{true, false}) {
            // p0: 0 eithne, 1 (5) melee, 2 neutral? | p1: 3 (3) melee, 4 (passed)
            var given = Given.state().home(0, Faction.SCOIATAEL).hand(0, card(EITHNE_YOUNG_QUEEN)).melee(0, unit(1, 5));
            if (!devotion) {
                given.deck(0, NEUTRAL);
            }
            var state = given.melee(1, unit(3, 3)).hand(1, unit(4, 1)).passed(1).build();
            apply(state, new Pass());
            assertEquals(2, state.round());
            assertEquals(EITHNE_MOTHER, state.def(0).id(), "at the start of round 2");
            assertEquals(card(EITHNE_MOTHER).power(), state.power(0));
        }
        // p0: 0 mother, 1 | p1: 2 (passed)
        var devoted = Given.state().home(0, Faction.SCOIATAEL).hand(0, card(EITHNE_MOTHER), unit(1, 1)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).passed(1).round(2, 0).build();
        apply(devoted, new Pass());
        assertEquals(EITHNE_WRATH_OF_BROKILON, devoted.def(0).id(), "Devotion");

        var neutral = Given.state().home(0, Faction.SCOIATAEL).hand(0, card(EITHNE_MOTHER), NEUTRAL).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).passed(1).round(2, 0).build();
        apply(neutral, new Pass());
        assertEquals(EITHNE_MOTHER, neutral.def(0).id(), "no Devotion with a Neutral card");
    }

    @Test
    void eithneMotherSpawnsTwoYoungDryads() {
        // p0: 0 mother, 1 | p1: 2
        var state = Given.state().hand(0, card(EITHNE_MOTHER), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(EITHNE_MOTHER, YOUNG_DRYAD, YOUNG_DRYAD), cardIds(state, row(state, 0, Row.MELEE)));
    }

    @Test
    void eithneWrathOfBrokilonIsImmuneAndCountsAsThreeSymbioses() {
        // p0: 0 wrath melee, 1 caress, 2 | p1: 3
        var state = Given.state().melee(0, card(EITHNE_WRATH_OF_BROKILON)).hand(0, card(DRYADS_CARESS), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        special(state, 1);
        choose(state, 0);
        int treant = state.instanceCount() - 1;
        assertEquals(WANDERING_TREANT, state.def(treant).id(), "one Treant");
        assertEquals(3, state.power(treant), "Symbiosis 3");

        // p0: 0 wrath | p1: 1
        var played = Given.state().hand(0, card(EITHNE_WRATH_OF_BROKILON), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(played, 0, Row.MELEE);
        assertTrue(played.hasStatus(0, Status.IMMUNITY));
    }

    @Test
    void forestProtectorPlaysABronzeNatureCardFromTheGraveyard() {
        // p0: 0 protector, 1, grave 2 circle of life, 3 shaping nature (gold) | p1: 4 (6) melee, 5
        var state = Given.state().hand(0, card(FOREST_PROTECTOR), unit(1, 1))
                .graveyard(0, card(CIRCLE_OF_LIFE), card(SHAPING_NATURE)).melee(1, unit(4, 6)).hand(1, unit(5, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state), "bronze Nature only");
        choose(state, 2);
        assertEquals(List.of(4), options(state), "Circle of Life's target");
        choose(state, 4);
        assertEquals(3, state.power(4));
    }

    @Test
    void shapingNatureOffersItsThreeModes() {
        // p0: 0 shaping, 1 (3) melee, 2 | p1: 3
        var state = Given.state().hand(0, card(SHAPING_NATURE)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        special(state, 0);
        assertEquals(List.of(SHAPING_NATURE_VEIL, SHAPING_NATURE_BOOST, SHAPING_NATURE_VITALITY), options(state));
        choose(state, SHAPING_NATURE_VEIL);
        choose(state, 1);
        assertEquals(3 + 7, state.power(1));
        assertTrue(state.hasStatus(1, Status.VEIL));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));

        var boost = Given.state().hand(0, card(SHAPING_NATURE)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        special(boost, 0);
        choose(boost, SHAPING_NATURE_BOOST);
        choose(boost, 1);
        assertEquals(3 + 9, boost.power(1));

        var vitality = Given.state().hand(0, card(SHAPING_NATURE)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        special(vitality, 0);
        choose(vitality, SHAPING_NATURE_VITALITY);
        choose(vitality, 1);
        assertEquals(3 + 6 + 1, vitality.power(1), "one tick at the end of the turn");
        assertEquals(5, vitality.vitality(1));
    }

    @Test
    void shapingNatureEchoesBackIntoTheDeckDoomed() {
        // p0: 0 shaping grave, 1 (5) melee | p1: 2 (3) melee, 3 (passed)
        var state = Given.state().graveyard(0, card(SHAPING_NATURE)).melee(0, unit(1, 5)).melee(1, unit(2, 3))
                .hand(1, unit(3, 1)).passed(1).build();
        apply(state, new Pass());
        assertEquals(Zone.HAND, state.zoneOf(0), "on top of the deck, then drawn at the start of round 2");
        assertTrue(state.doomedOffBoard(0));
    }

    @Test
    void shapingNatureModesArePlayableCards() {
        // p0: 0 boost, 1 (3) melee, 2 | p1: 3
        var state = Given.state().hand(0, card(SHAPING_NATURE_BOOST)).melee(0, unit(1, 3)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        special(state, 0);
        choose(state, 1);
        assertEquals(3 + 9, state.power(1));
    }

    @Test
    void freixenetSpawnsAYoungDryadFromTheRangedRowAtOnce() {
        // p0: 0 freixenet, 1 | p1: 2
        var state = Given.state().hand(0, card(FREIXENET), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        assertTrue(canUseOrder(state, 0), "Zeal");
        order(state, 0);
        assertEquals(List.of(FREIXENET, YOUNG_DRYAD), cardIds(state, row(state, 0, Row.RANGED)));
        assertEquals(4, state.cooldown(0));

        // p0: 0 freixenet melee, 1 | p1: 2
        var melee = Given.state().melee(0, card(FREIXENET)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        melee.setCharges(0, -1);
        assertFalse(canUseOrder(melee, 0), "Order (Ranged)");
    }

    @Test
    void freixenetWithDevotionCutsItsCooldownByItsVitality() {
        for (boolean devotion : new boolean[]{true, false}) {
            // p0: 0 freixenet ranged, 1, 2 neutral? | p1: 3
            var given = Given.state().home(0, Faction.SCOIATAEL).ranged(0, card(FREIXENET)).hand(0, unit(1, 1));
            if (!devotion) {
                given.deck(0, NEUTRAL);
            }
            var state = given.hand(1, unit(3, 1)).build();
            state.setCharges(0, -1);
            state.setCooldown(0, 4);
            state.setVitality(0, 3);
            play(state, 1, Row.MELEE);
            assertEquals(devotion ? 1 : 4, state.cooldown(0), "devotion: " + devotion);
        }
    }

    @Test
    void duncaDamagesFromMeleeAndBoostsTheHandWhileItsOrderIsUnused() {
        // p0: 0 dunca, 1, 2 neutral | p1: 3 (5) melee, 4
        var state = Given.state().hand(0, card(DUNCA), unit(1, 1), NEUTRAL).melee(1, unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertTrue(state.hasStatus(0, Status.VEIL));
        apply(state, new EndTurn());
        assertEquals(2, state.power(1), "the non-Neutral unit in hand");
        assertEquals(1, state.power(2));

        play(state, 4, Row.MELEE);
        order(state, 0);
        choose(state, 3);
        assertEquals(2, state.power(3));
        play(state, 2, Row.RANGED);
        assertEquals(2, state.power(1), "the Order is used");
    }

    @Test
    void circleOfLifeDamagesThenBoostsARandomNonNeutralHandUnit() {
        // p0: 0 circle, 1, 2 neutral | p1: 3 (5) melee, 4
        var state = Given.state().hand(0, card(CIRCLE_OF_LIFE), unit(1, 1), NEUTRAL).melee(1, unit(3, 5))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(2, state.power(3));
        assertEquals(1 + 2, state.power(1));
        assertEquals(1, state.power(2), "not Neutral");
    }

    @Test
    void circleOfLifeWithADeathblowLetsYouChooseTheHandUnit() {
        // p0: 0 circle, 1, 2 | p1: 3 (3) melee, 4
        var state = Given.state().hand(0, card(CIRCLE_OF_LIFE), unit(1, 1), unit(2, 1)).melee(1, unit(3, 3))
                .hand(1, unit(4, 1)).build();
        special(state, 0);
        choose(state, 3);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(List.of(1, 2), options(state));
        choose(state, 2);
        assertEquals(List.of(1, 3), List.of(state.power(1), state.power(2)), "only the chosen one");
        assertEquals(0, state.counter(0));
    }

    @Test
    void hamadryadGrowsAtTheEndOfTheTurnWhileItHasVitality() {
        // p0: 0 hamadryad melee, 1 | p1: 2
        var state = Given.state().melee(0, card(HAMADRYAD)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setVitality(0, 1);
        play(state, 1, Row.RANGED);
        assertEquals(card(HAMADRYAD).power() + 1 + 1, state.power(0), "Vitality and its own boost");

        var bare = Given.state().melee(0, card(HAMADRYAD)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(bare, 1, Row.RANGED);
        assertEquals(card(HAMADRYAD).power(), bare.power(0));
    }

    @Test
    void hamadryadHasSymbiosis() {
        // p0: 0 hamadryad melee, 1 caress, 2 | p1: 3
        var state = Given.state().melee(0, card(HAMADRYAD)).hand(0, card(DRYADS_CARESS), unit(2, 1))
                .hand(1, unit(3, 1)).build();
        special(state, 1);
        choose(state, 0);
        assertEquals(WANDERING_TREANT, state.def(state.instanceCount() - 1).id());
    }

    @Test
    void duenCanellGuardianIsVeiledWithSymbiosisAndAnOrder() {
        // p0: 0 guardian melee, 1 | p1: 2 (5) melee, 3
        var state = Given.state().melee(0, card(DUEN_CANELL_GUARDIAN)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        state.setCharges(0, 1);
        order(state, 0);
        choose(state, 2);
        assertEquals(3, state.power(2));
        assertFalse(canUseOrder(state, 0));

        // p0: 0 guardian, 1 | p1: 2
        var played = Given.state().hand(0, card(DUEN_CANELL_GUARDIAN), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(played, 0, Row.MELEE);
        assertTrue(played.hasStatus(0, Status.VEIL));
        assertTrue(card(DUEN_CANELL_GUARDIAN).keywords().contains(ScoiataelKeywords.SYMBIOSIS));
    }

    @Test
    void oakcrittersBleedsFromMeleeAndCopiesItselfFromRanged() {
        // p0: 0 oakcritters, 1, 2 neutral | p1: 3 (6) melee, 4
        var melee = Given.state().hand(0, card(OAKCRITTERS), unit(1, 1), NEUTRAL).melee(1, unit(3, 6))
                .hand(1, unit(4, 1)).build();
        play(melee, 0, Row.MELEE);
        choose(melee, 3);
        assertEquals(4, melee.vitality(3) * -1);
        assertEquals(List.of(OAKCRITTERS), cardIds(melee, row(melee, 0, Row.MELEE)));

        var ranged = Given.state().hand(0, card(OAKCRITTERS), unit(1, 1), NEUTRAL).melee(1, unit(3, 6))
                .hand(1, unit(4, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(OAKCRITTERS, OAKCRITTERS), cardIds(ranged, row(ranged, 0, Row.RANGED)));
        assertEquals(0, ranged.vitality(3));
    }

    @Test
    void oakcrittersWithDevotionDoesBoth() {
        // p0: 0 oakcritters, 1 | p1: 2 (6) melee, 3
        var state = Given.state().home(0, Faction.SCOIATAEL).hand(0, card(OAKCRITTERS), unit(1, 1)).melee(1, unit(2, 6)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.RANGED);
        choose(state, 2);
        assertEquals(-4, state.vitality(2));
        assertEquals(List.of(OAKCRITTERS, OAKCRITTERS), cardIds(state, row(state, 0, Row.RANGED)));
    }

    @Test
    void abandonedGirlBecomesAYoungDryadKeepingHerPowerWithVitalityPerDryad() {
        // p0: 0 girl, 1 young dryad, 2 hamadryad melee, 3 | p1: 4
        var state = Given.state().melee(0, card(ABANDONED_GIRL), card(YOUNG_DRYAD), card(HAMADRYAD))
                .hand(0, unit(3, 1)).hand(1, unit(4, 1)).build();
        state.setCharges(0, 1);
        state.setPower(0, 7);
        order(state, 0);
        assertEquals(YOUNG_DRYAD, state.def(0).id());
        assertEquals(7, state.power(0), "without changing power");
        assertEquals(3, state.vitality(0), "three Dryads on the row");
        assertTrue(state.hasStatus(0, Status.DOOMED));
    }
}
