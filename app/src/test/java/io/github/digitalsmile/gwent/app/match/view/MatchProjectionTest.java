package io.github.digitalsmile.gwent.app.match.view;

import io.github.digitalsmile.gwent.app.card.CardLooks;
import io.github.digitalsmile.gwent.app.match.MatchFixture;
import io.github.digitalsmile.gwent.app.match.MatchSession;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.scene.Placement;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchProjectionTest {

    private static MatchProjection.Table table(MatchSession session, int viewer) {
        return MatchProjection.of(session.state(), viewer, CardLooks.standard(), id -> "Card " + id, _ -> "text");
    }

    @Test
    void handsAndRowsLieInTheirLanesSeenFromTheViewer() {
        var session = MatchFixture.vanilla(21);
        MatchFixture.advance(session, legal -> legal.stream().anyMatch(a -> a instanceof PlayCard)
                && session.state().zoneSize(1, Zone.MELEE) + session.state().zoneSize(1, Zone.RANGED) > 0, 21);
        var state = session.state();
        var table = table(session, MatchSession.HUMAN);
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
        assertEquals(cards, table.cards().size(), "decks and graveyards are not on the table");
    }

    @Test
    void theOpponentsHandIsHiddenAndOwnCardsAreKnown() {
        var session = MatchFixture.vanilla(22);
        var table = table(session, MatchSession.HUMAN);
        int theirs = session.state().cards(MatchSession.AI, Zone.HAND)[0];
        int mine = session.state().cards(MatchSession.HUMAN, Zone.HAND)[0];
        var hidden = table.view(theirs).orElseThrow();
        assertTrue(hidden.hidden());
        assertEquals(MatchProjection.HIDDEN, table.cards().stream().filter(c -> c.key() == theirs).findFirst().orElseThrow().look());
        var known = table.view(mine).orElseThrow().card().orElseThrow();
        assertEquals("Card " + session.state().def(mine).id(), known.name());
        assertEquals("text", known.ability());
        assertEquals(session.state().power(mine), known.power());
        assertEquals(0, known.powerDelta());
        assertFalse(table(session, MatchSession.AI).view(theirs).orElseThrow().hidden(), "the AI's own seat sees it");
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
}
