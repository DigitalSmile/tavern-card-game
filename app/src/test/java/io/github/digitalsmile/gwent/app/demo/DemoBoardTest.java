package io.github.digitalsmile.gwent.app.demo;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.scene.BoardScene;
import io.github.digitalsmile.gwent.render.scene.Placement;
import io.github.digitalsmile.gwent.render.scene.SceneCard;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class DemoBoardTest {

    @Test
    void fillsEachLaneFromItsDeck() {
        var board = DemoBoardFixture.board();
        var counts = lanes(board.cards());
        assertEquals(DemoBoard.PLAYER_MELEE, counts.get(Lane.PLAYER_MELEE));
        assertEquals(DemoBoard.PLAYER_RANGED, counts.get(Lane.PLAYER_RANGED));
        assertEquals(DemoBoard.PLAYER_HAND, counts.get(Lane.PLAYER_HAND));
        assertEquals(DemoBoard.OPPONENT_MELEE, counts.get(Lane.OPPONENT_MELEE));
        assertEquals(DemoBoard.OPPONENT_RANGED, counts.get(Lane.OPPONENT_RANGED));
        assertEquals(DemoBoard.OPPONENT_HAND, counts.get(Lane.OPPONENT_HAND));
        for (var card : board.cards()) {
            var label = board.label(card.key()).orElseThrow();
            if (card.placement() instanceof Placement.InLane(var lane) && lane.isRow()) {
                assertEquals(CardType.UNIT, label.def().type(), "only units on rows");
            }
        }
    }

    @Test
    void labelsNameEachCardAndUnitsShowTheirPower() {
        var board = DemoBoardFixture.board();
        assertEquals("Unit 1 (2)", board.label(0).orElseThrow().describe());
        var hand = board.cards().stream()
                .filter(card -> card.placement().equals(Placement.in(Lane.PLAYER_HAND))).findFirst().orElseThrow();
        assertEquals("Special 51", board.label(hand.key()).orElseThrow().describe());
        assertTrue(board.label(9999).isEmpty());
    }

    @Test
    void goldCardsGetAGoldFrameAndFactionsTheirTint() {
        var board = DemoBoardFixture.board();
        for (var card : board.cards()) {
            var def = board.label(card.key()).orElseThrow().def();
            assertEquals(FactionTints.tint(def.faction()), card.look().tint());
            assertEquals(def.color() != CardColor.BRONZE, card.look().gold());
        }
        assertTrue(board.cards().stream().anyMatch(card -> card.look().gold()));
    }

    @Test
    void theSceneTakesTheBoard() {
        var scene = BoardScene.board();
        scene.cards(DemoBoardFixture.board().cards());
        assertEquals(29, scene.instances().size());
    }

    @Test
    void stressAddsFloatingCardsWithTheirOwnKeys() {
        var board = DemoBoardFixture.board().withStress(500);
        assertEquals(529, board.cards().size());
        var keys = new HashSet<Integer>();
        board.cards().forEach(card -> assertTrue(keys.add(card.key())));
        assertTrue(board.cards().subList(29, 529).stream().allMatch(card -> card.placement() instanceof Placement.Free));
        assertTrue(board.label(528).isPresent());
        assertEquals(DemoBoardFixture.board(), DemoBoardFixture.board().withStress(0));
        var scene = BoardScene.board();
        scene.cards(board.cards());
        assertEquals(529, scene.instances().size());
    }

    @Test
    void refusesDecksTooSmallForTheBoard() {
        var decks = DemoBoardFixture.decks();
        assertThrows(IllegalArgumentException.class,
                () -> DemoBoard.of(List.of(unit(1, 1)), decks.get(1), DemoBoardFixture::name));
        assertThrows(IllegalArgumentException.class,
                () -> DemoBoard.of(decks.get(0).subList(0, 10), decks.get(1), DemoBoardFixture::name));
    }

    /// The real starter decks from the dump (ADR 0013, 0017): every card has its English name.
    @Test
    void theStarterBoardHasRealNames() {
        var board = DemoBoard.starter(CardData.standard());
        assertEquals(29, board.cards().size());
        board.labels().values().forEach(label -> assertFalse(label.name().startsWith("#"), label.name()));
        assertTrue(board.cards().stream().anyMatch(card -> card.look().gold()), "the hand shows gold cards");
    }

    private static Map<Lane, Integer> lanes(List<SceneCard> cards) {
        var counts = new EnumMap<Lane, Integer>(Lane.class);
        for (var card : cards) {
            if (card.placement() instanceof Placement.InLane(var lane)) {
                counts.merge(lane, 1, Integer::sum);
            }
        }
        return counts;
    }
}
