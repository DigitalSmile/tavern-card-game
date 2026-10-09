package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// The reaction `BLEEDING_APPLIED` (ADR 0112). Ids: player 0's cards in the order added, then player 1's.
class BleedingAppliedTest {

    /// "Deploy: Give each unit on the opposite row Bleeding (3)."
    private static final CardDef BLEEDER = unit(961, 1);
    /// "Whenever Bleeding is applied to an enemy unit (in hand), increase the counter by the amount."
    private static final CardDef TALLY = unit(962, 1);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            BLEEDER.id(), CardScript.builder().deploy(ctx -> ctx.oppositeRow().forEach(id -> ctx.giveBleeding(id, 3)))
                    .build(),
            TALLY.id(), CardScript.builder().wheneverIn(Zone.HAND, Reaction.BLEEDING_APPLIED,
                    (ctx, side, _, amount) -> ctx.addCounter(ctx.self(), side == ctx.enemy() ? amount : 100)).build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(BLEEDER, TALLY)));

    @Test
    void bleedingAppliedIsReactedToWithTheTurnsUnlessAVitalityCancelsIt() {
        // p0: 0 bleeder, 1 tally, 2 | p1: 3 (5) melee, 4 (5) melee vitality 5, 5 (5) melee vitality 1, 6
        var state = Given.state().hand(0, BLEEDER, TALLY, unit(2, 1))
                .melee(1, unit(3, 5), unit(4, 5), unit(5, 5)).hand(1, unit(6, 1)).build();
        state.setVitality(4, 5);
        state.setVitality(5, 1);
        engine.apply(state, new PlayCard(0, Row.MELEE, 0));
        InvariantChecker.requireValid(state);
        assertEquals(List.of(-3, 2, -2), List.of(state.vitality(3), state.vitality(4), state.vitality(5)));
        assertEquals(6, state.counter(1), "3 on the plain unit, 3 on the one whose Vitality 1 it cancelled");
        engine.apply(state, new PlayCard(6, Row.RANGED, 0));
        // p1's turn end ticked the Bleeding and the Vitality: no application
        assertEquals(List.of(-2, 1, -1), List.of(state.vitality(3), state.vitality(4), state.vitality(5)));
        assertEquals(6, state.counter(1));
    }

    @Test
    void bloodMoonAppliesBleeding() {
        // p0: 0 (5) melee, 1 tally, 2 | p1: 3, 4
        var state = Given.state().melee(0, unit(0, 5)).hand(0, TALLY, unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).turnOf(1).build();
        state.setRowEffect(0, Row.MELEE, Optional.of(RowEffect.BLOOD_MOON), 3);
        engine.apply(state, new PlayCard(3, Row.MELEE, 0));
        InvariantChecker.requireValid(state);
        assertEquals(-2, state.vitality(0));
        assertEquals(100, state.counter(1), "an allied unit: the tally's other branch");
    }
}
