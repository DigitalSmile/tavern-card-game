package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// `Reaction.UNIT_PLAYED_EARLY` (slice 3e): every card hears it before any card hears `UNIT_PLAYED`, so what it does
/// to the played unit is seen by the `UNIT_PLAYED` reactions, wherever the cards stand. Ids: player 0's cards in the
/// order added, then player 1's.
class UnitPlayedEarlyTest {

    /// "Whenever you play a unit, boost it by 2 first."
    private static final CardDef BOOSTER = unit(987, 1);
    /// "Whenever you play a unit with more power than this one, boost self by 1."
    private static final CardDef THRIVER = unit(988, 3);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            BOOSTER.id(), CardScript.builder()
                    .whenever(Reaction.UNIT_PLAYED_EARLY, (ctx, player, played, _) -> {
                        if (player == ctx.side()) {
                            ctx.boost(played, 2);
                        }
                    })
                    .build(),
            THRIVER.id(), CardScript.builder()
                    .whenever(Reaction.UNIT_PLAYED, (ctx, player, played, _) -> {
                        if (player == ctx.side() && ctx.state().power(played) > ctx.state().power(ctx.self())) {
                            ctx.boost(ctx.self(), 1);
                        }
                    })
                    .build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(BOOSTER, THRIVER)));

    @Test
    void theEarlyBoostIsSeenByAReactionOfACardStandingBefore() {
        // p0: 0 thriver melee, 1 booster ranged, 2 (2), 3 | p1: 4
        var state = Given.state().melee(0, THRIVER).ranged(0, BOOSTER).hand(0, unit(2, 2), unit(3, 1))
                .hand(1, unit(4, 1)).build();
        play(state, 2, Row.MELEE);
        assertEquals(4, state.power(2), "boosted by 2 first");
        assertEquals(3 + 1, state.power(0), "4 is more than 3: the thriver in front of the booster saw it");
    }

    @Test
    void aCardDoesNotHearItsOwnPlay() {
        // p0: 0 booster, 1 | p1: 2
        var state = Given.state().hand(0, BOOSTER, unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(1, state.power(0));
    }

    private void play(GameState state, int id, Row row) {
        engine.apply(state, new PlayCard(id, row, state.zoneSize(state.activePlayer(), row.zone())));
        InvariantChecker.requireValid(state);
    }
}
