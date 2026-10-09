package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// `CardScript.blocksBoosts` (Dire Bear, slice 3c): while the card is on the board and not Locked, boosts to
/// the board units it names do nothing; cards in hand and other rows are boosted as usual. Ids: player 0's
/// cards in the order added, then player 1's.
class BoostBlockTest {

    /// "Deploy: Boost every unit on the board and in your hand by 2."
    private static final CardDef HORN = unit(981, 1);
    /// "Units on this row and the opposite row can't be boosted."
    private static final CardDef BEAR = unit(982, 7);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            HORN.id(), CardScript.builder().deploy(ctx -> {
                ctx.allUnits().forEach(id -> ctx.boost(id, 2));
                ctx.hand().forEach(id -> ctx.boost(id, 2));
            }).build(),
            BEAR.id(), CardScript.builder().blocksBoosts((state, self, target) -> state.zoneOf(target) == state.zoneOf(self))
                    .build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(HORN, BEAR)));

    @Test
    void unitsTheBlockNamesAreNotBoosted() {
        // p0: 0 bear melee, 1 (3) melee, 2 (3) ranged, 3 horn, 4 (3) | p1: 5 (3) melee, 6 (3) ranged, 7
        var state = Given.state().melee(0, BEAR, unit(1, 3)).ranged(0, unit(2, 3)).hand(0, HORN, unit(4, 3))
                .melee(1, unit(5, 3)).ranged(1, unit(6, 3)).hand(1, unit(7, 1)).build();
        play(state, 3, Row.RANGED);
        assertEquals(List.of(7, 3, 5, 3, 5), List.of(state.power(0), state.power(1), state.power(2), state.power(5),
                state.power(6)), "the melee rows are blocked, the ranged rows boosted");
        assertEquals(5, state.power(4), "a hand card is not on a row");
        assertEquals(3, state.power(3), "the horn on the ranged row");
    }

    @Test
    void aLockedCardBlocksNothing() {
        // p0: 0 bear melee, 1 (3) melee, 2 horn | p1: 3
        var state = Given.state().melee(0, BEAR, unit(1, 3)).hand(0, HORN).hand(1, unit(3, 1)).build();
        state.addStatus(0, Status.LOCK);
        play(state, 2, Row.RANGED);
        assertEquals(9, state.power(0));
        assertEquals(5, state.power(1));
    }

    private void play(GameState state, int id, Row row) {
        engine.apply(state, new PlayCard(id, row, state.zoneSize(state.activePlayer(), row.zone())));
        InvariantChecker.requireValid(state);
    }
}
