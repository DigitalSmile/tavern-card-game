package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.special;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// `ROW_EFFECT_APPLIED` ("Whenever you apply a row effect, boost self by its duration", Ancient
/// Foglet): the side of the card that spawned the effect sees it, with the turns as the amount.
class RowEffectReactionTest {

    private static final CardDef WEATHERMAN = unit(961, 1);
    private static final CardDef FROST = special(962);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            WEATHERMAN.id(), CardScript.builder().whenever(Reaction.ROW_EFFECT_APPLIED, (ctx, player, _, turns) -> {
                if (player == ctx.side()) {
                    ctx.boost(ctx.self(), turns);
                }
            }).build(),
            FROST.id(), CardScript.builder().deploy(ctx -> ctx.spawnRowEffect(
                    new RowRef(ctx.enemy(), Row.MELEE).code(), RowEffect.FROST, 3)).build()));
    private static final CardCatalog CATALOG = CardCatalog.of(List.of(WEATHERMAN, FROST));

    private final Engine engine = new Engine(SCRIPTS, CATALOG);

    private void apply(GameState state, Action action) {
        engine.apply(state, action);
        InvariantChecker.requireValid(state);
    }

    @Test
    void theApplyingSideSeesTheRowEffectWithItsDuration() {
        // p0: 0 weatherman ranged, 1 frost, 2 | p1: 3 weatherman ranged, 4
        var state = Given.state().ranged(0, WEATHERMAN).hand(0, FROST, unit(2, 1)).ranged(1, WEATHERMAN)
                .hand(1, unit(4, 1)).build();
        apply(state, new PlaySpecial(1));
        assertEquals(Optional.of(RowEffect.FROST), state.rowEffect(1, Row.MELEE));
        assertEquals(List.of(1 + 3, 1), List.of(state.power(0), state.power(3)));
    }
}
