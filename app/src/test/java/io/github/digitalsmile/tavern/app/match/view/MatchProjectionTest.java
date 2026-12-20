package io.github.digitalsmile.tavern.app.match.view;

import io.github.digitalsmile.tavern.app.card.CardLooks;
import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.scene.Placement;
import io.github.digitalsmile.tavern.render.scene.SceneCard;
import io.github.digitalsmile.tavern.render.weather.Weather;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchProjectionTest {

    /// The table of `state` seen from `viewer`'s Seat.
    private static MatchProjection.Table table(GameState state, int viewer) {
        return MatchProjection.of(Snapshot.of(state, Viewer.of(viewer)), viewer, CardLooks.standard(),
                id -> "Card " + id, _ -> "text");
    }

    @Test
    void handsAndRowsLieInTheirLanesSeenFromTheViewer() {
        var state = MatchFixture.playedState(21, (played, legal) -> legal.stream().anyMatch(a -> a instanceof PlayCard)
                && played.zoneSize(1, Zone.MELEE) + played.zoneSize(1, Zone.RANGED) > 0);
        var table = table(state, MatchSession.HUMAN);
        int cards = 0;
        for (var side : new int[]{0, 1}) {
            for (var zone : new Zone[]{Zone.HAND, Zone.MELEE, Zone.RANGED}) {
                cards += state.zoneSize(side, zone);
                var lane = MatchProjection.lane(zone, side, MatchSession.HUMAN).orElseThrow();
                for (int id : state.cards(side, zone)) {
                    var card = table.cards().stream().filter(c -> c.key() == id).findFirst().orElseThrow();
                    assertEquals(Placement.in(lane), card.placement(), zone + " of side " + side);
                }
            }
        }
        assertEquals(cards + 2, table.cards().size(), "and the two leaders; decks and graveyards are piles");
    }

    @Test
    void eachLeaderLiesInItsSideSlotAfterTheLanesWithItsCharges() {
        var state = MatchFixture.vanillaState(23);
        var table = table(state, MatchSession.HUMAN);
        int mine = state.leaderInstance(MatchSession.HUMAN);
        int theirs = state.leaderInstance(MatchSession.AI);
        var cards = table.cards();
        assertEquals(mine, cards.get(cards.size() - 2).key());
        assertEquals(theirs, cards.getLast().key());
        assertEquals(Placement.at(BoardLayout.leader(true)), cards.get(cards.size() - 2).placement());
        assertEquals(Placement.at(BoardLayout.leader(false)), cards.getLast().placement());
        var view = table.view(theirs).orElseThrow();
        assertEquals(Zone.COMMAND, view.zone());
        assertFalse(view.hidden(), "a leader is public");
        assertEquals(state.charges(theirs), view.card().orElseThrow().charges());
    }

    @Test
    void theScoreboardCountsThePilesAndShowsTheGraveyardsTopCard() {
        var state = MatchFixture.vanillaState(24);
        int buried = state.cards(MatchSession.AI, Zone.HAND)[0];
        state.moveCard(buried, MatchSession.AI, Zone.GRAVEYARD);
        var board = table(state, MatchSession.HUMAN).board();
        assertEquals(state.round(), board.round());
        assertEquals(Optional.of(TableSide.of(state.activePlayer(), MatchSession.HUMAN)), board.turn());
        assertEquals(state.zoneSize(MatchSession.HUMAN, Zone.DECK), board.player().deck().count());
        assertEquals(MatchProjection.HIDDEN, board.player().deck().top(), "a deck shows its back");
        assertEquals(0, board.player().graveyard().count());
        assertEquals(1, board.opponent().graveyard().count());
        assertEquals(CardLooks.standard().look(state.def(buried), buried * 7919 + state.def(buried).id()),
                board.opponent().graveyard().top());
        assertFalse(board.player().passed());
    }

    @Test
    void theScoreboardShowsTheRowsWeatherFromTheViewersSeat() {
        var state = MatchFixture.vanillaState(25);
        state.setRowEffect(MatchSession.AI, Row.RANGED, Optional.of(RowEffect.FOG), 3);
        state.setRowEffect(MatchSession.HUMAN, Row.MELEE, Optional.of(RowEffect.CATACLYSM), 2);
        assertEquals(Map.of(Lane.OPPONENT_RANGED, Weather.FOG, Lane.PLAYER_MELEE, Weather.CATACLYSM),
                table(state, MatchSession.HUMAN).board().weather());
        assertEquals(Map.of(Lane.PLAYER_RANGED, Weather.FOG, Lane.OPPONENT_MELEE, Weather.CATACLYSM),
                table(state, MatchSession.AI).board().weather(), "the other seat's view");
        for (var effect : RowEffect.values()) {
            assertEquals(effect.name(), RowWeather.of(effect).name(), "each row effect has its look");
        }
    }

    @Test
    void visibleCardsNameTheirCardAndHiddenOnesDoNot() {
        var state = MatchFixture.vanillaState(26);
        var table = table(state, MatchSession.HUMAN);
        for (var card : table.cards()) {
            boolean hidden = table.view(card.key()).orElseThrow().hidden();
            assertEquals(hidden ? SceneCard.NO_CARD : state.def(card.key()).id(), card.card(),
                    "card " + card.key() + (hidden ? ", hidden" : ""));
        }
        assertTrue(table.cards().stream().anyMatch(card -> card.card() == SceneCard.NO_CARD), "the opponent's hand");
    }

    @Test
    void theSeatsAreSeenFromTheViewer() {
        assertEquals(TableSide.PLAYER, TableSide.of(1, 1));
        assertEquals(TableSide.OPPONENT, TableSide.of(0, 1));
        assertEquals(0, TableSide.OPPONENT.side(1));
        assertEquals(TableSide.PLAYER, TableSide.OPPONENT.other());
    }

    @Test
    void theOpponentsHandIsHiddenAndOwnCardsAreKnown() {
        var state = MatchFixture.vanillaState(22);
        var table = table(state, MatchSession.HUMAN);
        int theirs = state.cards(MatchSession.AI, Zone.HAND)[0];
        int mine = state.cards(MatchSession.HUMAN, Zone.HAND)[0];
        var hidden = table.view(theirs).orElseThrow();
        assertTrue(hidden.hidden());
        assertEquals(MatchProjection.HIDDEN, table.cards().stream().filter(c -> c.key() == theirs).findFirst().orElseThrow().look());
        var known = table.view(mine).orElseThrow().card().orElseThrow();
        assertEquals("Card " + state.def(mine).id(), known.name());
        assertEquals("text", known.ability());
        assertEquals(state.power(mine), known.power());
        assertEquals(0, known.powerDelta());
        assertFalse(table(state, MatchSession.AI).view(theirs).orElseThrow().hidden(), "the AI's own seat sees it");
    }

    @ParameterizedTest
    @EnumSource(Lane.class)
    void lanesAndPlacesRoundTrip(Lane lane) {
        for (int viewer : new int[]{0, 1}) {
            var place = MatchProjection.place(lane, viewer);
            assertEquals(Optional.of(lane), MatchProjection.lane(place.zone(), place.side(), viewer));
        }
    }

    @Test
    void zonesOffTheTableHaveNoLane() {
        for (var zone : new Zone[]{Zone.DECK, Zone.GRAVEYARD, Zone.BANISHED, Zone.COMMAND}) {
            assertTrue(MatchProjection.lane(zone, 0, 0).isEmpty(), zone.toString());
        }
    }

    @Test
    void aFaceDownCardShowsItsBackToBothAndItsFaceToItsHolderOnly() {
        var state = MatchFixture.vanillaState(25);
        int mine = state.cards(MatchSession.HUMAN, Zone.HAND)[0];
        int theirs = state.cards(MatchSession.AI, Zone.HAND)[0];
        state.moveCard(mine, MatchSession.HUMAN, Zone.MELEE);
        state.moveCard(theirs, MatchSession.AI, Zone.MELEE);
        state.setFaceDown(mine, true);
        state.setFaceDown(theirs, true);
        var table = table(state, MatchSession.HUMAN);
        var back = CardLooks.standard().back(MatchProjection.faction(Snapshot.of(state, Viewer.of(MatchSession.HUMAN)),
                MatchSession.HUMAN));
        var own = table.cards().stream().filter(c -> c.key() == mine).findFirst().orElseThrow();
        assertEquals(back, own.look(), "its back on the board");
        assertFalse(table.view(mine).orElseThrow().hidden(), "its holder reads it");
        assertTrue(table.view(theirs).orElseThrow().hidden(), "the other player does not");
    }
}
