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

/// `Status.DEFENDER` (ADR 0028): the opponent can't pick the other cards on a Defender's row.
class DefenderTest {

    private static final CardDef PICKER = unit(941, 1);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            PICKER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.choose(1))
                    .choice(1, ctx -> ctx.otherUnits(), (ctx, target) -> ctx.damage(target, 1))
                    .build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(PICKER)));

    @Test
    void theOpponentCanPickOnlyTheDefenderOnItsRow() {
        // p0: 0 picker, 1, 2 (ally) ranged | p1: 3 defender melee, 4 melee, 5 ranged, 6
        var state = Given.state().hand(0, PICKER, unit(1, 1)).ranged(0, unit(2, 5))
                .melee(1, unit(3, 5), unit(4, 5)).ranged(1, unit(5, 5)).hand(1, unit(6, 1)).build();
        state.addStatus(3, Status.DEFENDER);
        play(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(List.of(2, 3, 5), state.pendingChoice().orElseThrow().options(),
                "the ally, the Defender and the enemy's other row");
    }

    @Test
    void aDefenderDoesNotShieldItsOwnSideFromItsOwner() {
        // p0: 0 picker, 1, 2 defender ranged, 3 ranged | p1: 4 melee, 5
        var state = Given.state().hand(0, PICKER, unit(1, 1)).ranged(0, unit(2, 5), unit(3, 5))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        state.addStatus(2, Status.DEFENDER);
        play(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(List.of(2, 3, 4), state.pendingChoice().orElseThrow().options());
    }

    private void play(GameState state, PlayCard action) {
        engine.apply(state, action);
        InvariantChecker.requireValid(state);
    }
}
