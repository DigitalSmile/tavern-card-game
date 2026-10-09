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

/// `Reaction.HEALED` (slice 3d): a Heal that restores power is seen with the healer's side and the power
/// restored; a Heal of an undamaged unit is none. Ids: player 0's cards in the order added, then player 1's.
class HealedReactionTest {

    /// "Deploy: Heal every other unit on this row by 3."
    private static final CardDef MEDIC = unit(985, 1);
    /// "Whenever a unit is healed, boost self by the power restored if you healed it; by 100 if not."
    private static final CardDef WATCHER = unit(986, 1);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            MEDIC.id(), CardScript.builder()
                    .deploy(ctx -> ctx.thisRow().stream().filter(id -> id != ctx.self()).forEach(id -> ctx.heal(id, 3)))
                    .build(),
            WATCHER.id(), CardScript.builder()
                    .whenever(Reaction.HEALED, (ctx, healer, _, restored) ->
                            ctx.boost(ctx.self(), healer == ctx.side() ? restored : 100))
                    .build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(MEDIC, WATCHER)));

    @Test
    void theHealersSideSeesThePowerRestored() {
        // p0: 0 watcher ranged, 1 (5) melee, 2 (5) melee, 3 medic, 4 | p1: 5
        var state = Given.state().ranged(0, WATCHER).melee(0, unit(1, 5), unit(2, 5)).hand(0, MEDIC, unit(4, 1))
                .hand(1, unit(5, 1)).build();
        state.setPower(1, 1);
        state.setPower(2, 4);
        play(state, 3);
        assertEquals(List.of(4, 5), List.of(state.power(1), state.power(2)));
        assertEquals(1 + 3 + 1, state.power(0), "3 restored, then 1");
    }

    @Test
    void anUndamagedUnitIsNotHealed() {
        // p0: 0 (5) melee, 1 medic, 2 | p1: 3 watcher ranged, 4
        var state = Given.state().melee(0, unit(0, 5)).hand(0, MEDIC, unit(2, 1)).ranged(1, WATCHER)
                .hand(1, unit(4, 1)).build();
        play(state, 1);
        assertEquals(1, state.power(3), "nothing restored");
    }

    @Test
    void theEnemyWatcherSeesAHealOfTheOtherSide() {
        // p0: 0 (5) melee, 1 medic, 2 | p1: 3 watcher ranged, 4
        var state = Given.state().melee(0, unit(0, 5)).hand(0, MEDIC, unit(2, 1)).ranged(1, WATCHER)
                .hand(1, unit(4, 1)).build();
        state.setPower(0, 2);
        play(state, 1);
        assertEquals(5, state.power(0));
        assertEquals(1 + 100, state.power(3), "the healer is the other side");
    }

    private void play(GameState state, int id) {
        engine.apply(state, new PlayCard(id, Row.MELEE, state.zoneSize(state.activePlayer(), Row.MELEE.zone())));
        InvariantChecker.requireValid(state);
    }
}
