package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// `Reaction.UNIT_TRANSFORMED` (slice 3e): a board card that becomes another card is reported with its side, as
/// the new card; a transform off the board is not. Ids: player 0's cards in the order added, then player 1's.
class UnitTransformedTest {

    /// "Deploy: Transform every other unit and every card in your hand into a Beast."
    private static final CardDef SHAPER = unit(991, 1);
    /// "Whenever a unit transforms, boost self by 10 if it is now a Beast on your side, by 1 otherwise."
    private static final CardDef WATCHER = unit(992, 1);
    private static final CardDef BEAST = unit(993, 4);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            SHAPER.id(), CardScript.builder()
                    .deploy(ctx -> {
                        ctx.otherUnits().stream().filter(id -> id != 0).forEach(id -> ctx.transform(id, BEAST.id()));
                        ctx.hand().forEach(id -> ctx.transform(id, BEAST.id()));
                    })
                    .build(),
            WATCHER.id(), CardScript.builder()
                    .whenever(Reaction.UNIT_TRANSFORMED, (ctx, side, unit, _) -> ctx.boost(ctx.self(),
                            side == ctx.side() && ctx.state().def(unit).id() == BEAST.id() ? 10 : 1))
                    .build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(SHAPER, WATCHER, BEAST)));

    @Test
    void boardTransformsAreReportedHandOnesNot() {
        // p0: 0 watcher ranged, 1 (3) melee, 2 shaper, 3 | p1: 4 (3) melee, 5
        var state = Given.state().ranged(0, WATCHER).melee(0, unit(1, 3)).hand(0, SHAPER, unit(3, 1))
                .melee(1, unit(4, 3)).hand(1, unit(5, 1)).build();
        engine.apply(state, new PlayCard(2, Row.MELEE, state.zoneSize(0, Row.MELEE.zone())));
        InvariantChecker.requireValid(state);
        assertEquals(List.of(BEAST.id(), BEAST.id(), BEAST.id()),
                List.of(state.def(1).id(), state.def(4).id(), state.def(3).id()));
        assertEquals(1 + 10 + 1, state.power(0), "the allied Beast, the enemy one; not the hand card");
    }
}
