package io.github.digitalsmile.tavern.cards.script.neutral.shupe;

import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.ruleset.RuleVariant;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;

import static io.github.digitalsmile.tavern.cards.script.Harness.DATA;
import static io.github.digitalsmile.tavern.cards.script.Harness.REGISTRY;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.shupe.ShupeCards.*;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.artifact;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Shupe's Day Off and Shupe's adventures (M2 slice 12, ADR 0022). Ids: player 0's cards in the
/// order added, then player 1's; created cards follow.
@Tag("data")
class ShupeCardsTest {

    // ---------------------------------------------------------------- the dump

    @Test
    void theAdventuresMatchTheDumpsRelatedCards() {
        var dayOff = DATA.pool().entry(SHUPES_DAY_OFF).orElseThrow();
        var all = Arrays.stream(Adventure.values())
                .flatMap(adventure -> IntStream.concat(IntStream.of(adventure.card()),
                        adventure.units().stream().mapToInt(Integer::intValue)).boxed())
                .sorted().toList();
        assertEquals(all, dayOff.related().stream().sorted().toList());
        for (var adventure : Adventure.values()) {
            var entry = DATA.pool().entry(adventure.card()).orElseThrow();
            assertEquals(adventure.units(), entry.related(), adventure + " offers its related units");
            for (int unit : adventure.units()) {
                var def = DATA.pool().require(unit);
                assertEquals(DATA.name(adventure.card()), DATA.name(unit), "named like the adventure");
                assertEquals(CardType.UNIT, def.type());
                assertEquals(Faction.NEUTRAL, def.faction());
                assertTrue(DATA.pool().entry(unit).map(PoolEntry::token).orElseThrow(), unit + " is a token");
                assertTrue(REGISTRY.covers(unit), unit + " has a script");
            }
        }
    }

    // ---------------------------------------------------------------- Shupe's Day Off

    @Test
    void shupesDayOffSendsShupeOnAChosenAdventureWithASingletonDeck() {
        // p0: 0 day off, 1 | p1: 2 (9) melee, 3
        var state = Given.state().hand(0, card(SHUPES_DAY_OFF), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        special(state, 0);
        assertEquals(List.of(SHUPE_MAGE, SHUPE_HUNTER, SHUPE_KNIGHT), options(state));
        choose(state, SHUPE_KNIGHT);
        assertEquals(Adventure.KNIGHT.units(), options(state));
        choose(state, KNIGHT_DAMAGE);
        choose(state, Row.MELEE.ordinal());
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        assertEquals(5, state.power(2));
        int shupe = state.cardAt(0, Zone.MELEE, 0);
        assertEquals(KNIGHT_DAMAGE, state.def(shupe).id());
        assertEquals(10, state.power(shupe));
    }

    @Test
    void withTheVariantAnAdventureOffersThreeOfItsFiveShupesAtRandom() {
        // p0: 0 day off, 1 | p1: 2 (9) melee, 3
        var state = Given.state().rules(RuleSet.STANDARD.with(RuleVariant.SHUPE_THREE_OF_FIVE))
                .hand(0, card(SHUPES_DAY_OFF), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1)).build();
        special(state, 0);
        assertEquals(3, options(state).size(), "all three adventures still");
        choose(state, SHUPE_KNIGHT);
        var offered = options(state);
        assertEquals(3, offered.size());
        assertEquals(3, new HashSet<>(offered).size(), "distinct");
        assertTrue(Adventure.KNIGHT.units().containsAll(offered));
    }

    @Test
    void shupesDayOffDoesNothingWithADuplicateInTheStartingDeck() {
        // p0: 0 day off, 1 and 2 the same card | p1: 3
        var state = Given.state().hand(0, card(SHUPES_DAY_OFF), unit(1, 1)).deck(0, unit(1, 1)).hand(1, unit(3, 1))
                .build();
        special(state, 0);
        assertTrue(state.pendingChoice().isEmpty());
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0));
        assertEquals(List.of(), Board.units(state, 0));
    }

    // ---------------------------------------------------------------- Mage

    @Test
    void mageTransformsTheRightmostCardOfEachHandIntoASpecial() {
        // p0: 0 shupe, 1, 2 | p1: 3, 4
        var state = Given.state().hand(0, card(MAGE_HANDS), unit(1, 1), unit(2, 1)).hand(1, unit(3, 1), unit(4, 1))
                .build();
        play(state, 0, Row.MELEE);
        assertEquals(CardType.SPECIAL, state.def(2).type());
        assertEquals(CardType.SPECIAL, state.def(4).type());
        assertEquals(List.of(1, 3), List.of(state.def(1).id(), state.def(3).id()), "only the rightmost cards");
    }

    @Test
    void mageMovesARandomOtherUnitToTheOppositeRow() {
        // p0: 0 shupe, 1 | p1: 2 melee, 3
        var state = Given.state().hand(0, card(MAGE_MOVE), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(Zone.MELEE, state.zoneOf(2));
        assertEquals(0, state.sideOf(2), "across the board, the same row");
        assertFalse(state.hasStatus(2, Status.SPYING), "a move, not a Seize");
        assertEquals(0, state.sideOf(0), "not Shupe himself");
    }

    @Test
    void mageSpawnsARowEffectOnEveryRow() {
        // p0: 0 shupe, 1 | p1: 2
        var state = Given.state().hand(0, card(MAGE_ROW_EFFECTS), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.RANGED);
        for (int side : new int[]{0, 1}) {
            for (var row : Row.values()) {
                assertTrue(state.rowEffect(side, row).isPresent(), side + " " + row);
                assertEquals(side == 0 ? 3 : 2, state.rowEffectTurns(side, row), "ticked at the opponent's turn start");
            }
        }
    }

    @Test
    void mageSplitsThirteenDamageBetweenTheOtherUnits() {
        // p0: 0 shupe, 1 (20) melee, 2 | p1: 3 (20), 4 (20) melee, 5
        var state = Given.state().hand(0, card(MAGE_SPLIT)).melee(0, unit(1, 20)).hand(0, unit(2, 1))
                .melee(1, unit(3, 20), unit(4, 20)).hand(1, unit(5, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(60 - 13, state.power(1) + state.power(3) + state.power(4));
        assertEquals(4, state.power(0), "Shupe takes none");
    }

    @Test
    void mageSplitStopsWhenNoOtherUnitIsLeft() {
        // p0: 0 shupe, 1 | p1: 2 (3) melee, 3
        var state = Given.state().hand(0, card(MAGE_SPLIT), unit(1, 1)).melee(1, unit(2, 3)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.RANGED);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
        assertEquals(4, state.power(0));
        assertTrue(state.pendingChoice().isEmpty());
    }

    @Test
    void mageSpawnsARandomUnitOnEachSide() {
        // p0: 0 shupe, 1 | p1: 2
        var state = Given.state().hand(0, card(MAGE_SPAWN), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(2, Board.units(state, 0).size(), "Shupe and a spawned unit");
        assertEquals(1, Board.units(state, 1).size());
        int spawned = Board.units(state, 1).getFirst();
        assertEquals(CardType.UNIT, state.def(spawned).type());
        assertFalse(state.fromStartingDeck(spawned));
    }

    // ---------------------------------------------------------------- Hunter

    @Test
    void hunterPlaysARandomCardFromTheDeck() {
        // p0: 0 shupe, deck 1 (3), 2 | p1: 3
        var state = Given.state().hand(0, card(HUNTER_PLAY)).deck(0, unit(1, 3)).hand(0, unit(2, 1))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, Row.RANGED.ordinal());
        assertEquals(Zone.RANGED, state.zoneOf(1));
    }

    @Test
    void hunterDamagesThreeDifferentRandomEnemiesByThree() {
        // p0: 0 shupe, 1 | p1: 2..5 (5) melee, 6
        var state = Given.state().hand(0, card(HUNTER_DAMAGE), unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 5), unit(4, 5), unit(5, 5)).hand(1, unit(6, 1)).build();
        play(state, 0, Row.MELEE);
        var powers = IntStream.rangeClosed(2, 5).map(state::power).sorted().boxed().toList();
        assertEquals(List.of(2, 2, 2, 5), powers);
    }

    @Test
    void hunterDestroysAnEnemyArtifact() {
        // p0: 0 shupe, 1 | p1: 2 artifact, 3 melee, 4
        var state = Given.state().hand(0, card(HUNTER_ARTIFACT), unit(1, 1)).melee(1, artifact(2), unit(3, 5))
                .hand(1, unit(4, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(2), options(state), "artifacts only");
        choose(state, 2);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(2));
    }

    @Test
    void hunterDestroysARandomEnemyUnit() {
        // p0: 0 shupe, 1 (9) melee, 2 | p1: 3 (9) melee, 4
        var state = Given.state().hand(0, card(HUNTER_DESTROY)).melee(0, unit(1, 9)).hand(0, unit(2, 1))
                .melee(1, unit(3, 9)).hand(1, unit(4, 1)).build();
        play(state, 0, Row.RANGED);
        assertEquals(Zone.GRAVEYARD, state.zoneOf(3));
        assertEquals(Zone.MELEE, state.zoneOf(1));
    }

    @Test
    void hunterSpawnsARandomRowEffectOnTheChosenEnemyRow() {
        // p0: 0 shupe, 1 | p1: 2
        var state = Given.state().hand(0, card(HUNTER_ROW_EFFECT), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        int ranged = new RowRef(1, Row.RANGED).code();
        assertEquals(List.of(new RowRef(1, Row.MELEE).code(), ranged), options(state));
        choose(state, ranged);
        assertTrue(state.rowEffect(1, Row.RANGED).isPresent());
        assertEquals(2, state.rowEffectTurns(1, Row.RANGED), "3 turns, ticked once at the opponent's turn start");
        assertTrue(state.rowEffect(1, Row.MELEE).isEmpty());
    }

    // ---------------------------------------------------------------- Knight

    @Test
    void knightDamagesLocksAndBoosts() {
        // p0: 0 shupe, 1 | p1: 2 (9) melee, 3
        var state = Given.state().hand(0, card(KNIGHT_DAMAGE), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(5, state.power(2));

        var lock = Given.state().hand(0, card(KNIGHT_LOCK), unit(1, 1)).melee(1, unit(2, 9)).hand(1, unit(3, 1))
                .build();
        play(lock, 0, Row.MELEE);
        choose(lock, 2);
        assertTrue(lock.hasStatus(2, Status.LOCK));

        var boost = Given.state().hand(0, card(KNIGHT_BOOST), unit(1, 1)).melee(0, unit(2, 2)).hand(1, unit(3, 1))
                .build();
        play(boost, 0, Row.MELEE);
        assertEquals(List.of(2), options(boost), "not Shupe himself");
        choose(boost, 2);
        assertEquals(6, boost.power(2));
    }

    @Test
    void knightBoostsARandomHandUnitOrGainsResilience() {
        // p0: 0 shupe, 1 (3), 2 special | p1: 3
        var state = Given.state().hand(0, card(KNIGHT_HAND_BOOST), unit(1, 3), card(SHUPES_DAY_OFF))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(5, state.power(1), "the only unit in hand");

        var resilient = Given.state().hand(0, card(KNIGHT_RESILIENCE), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(resilient, 0, Row.RANGED);
        assertTrue(resilient.hasStatus(0, Status.RESILIENCE));
    }
}
