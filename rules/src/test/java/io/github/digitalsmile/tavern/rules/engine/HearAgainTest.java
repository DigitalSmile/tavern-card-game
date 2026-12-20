package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.fixture.EngineHarness;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// `EffectContext.hearAgain`: one board card hears an event once more, its own reaction and its
/// infusions', no other card; and `EffectContext.playFromGraveyard(target, player)`, a graveyard play for the
/// opponent. Ids: player 0's cards in the order added, then player 1's.
class HearAgainTest {

    /// "Deploy: every other allied unit hears this play again."
    private static final CardDef SHOUTER = unit(989, 1);
    /// "Whenever you play a unit, boost self by 1."
    private static final CardDef LISTENER = unit(990, 1);
    /// "Deploy: your opponent plays the oldest unit of your graveyard."
    private static final CardDef GIVER = unit(991, 1);
    /// Infusion: "Whenever you play a unit, boost self by 10."
    private static final int LOUD = 0;

    private static final ReactionAbility HEARD = (ctx, player, _, _) -> {
        if (player == ctx.side()) {
            ctx.boost(ctx.self(), 1);
        }
    };

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            SHOUTER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.otherAllyUnits()
                            .forEach(id -> ctx.hearAgain(id, Reaction.UNIT_PLAYED, ctx.side(), ctx.self(), 0)))
                    .build(),
            LISTENER.id(), CardScript.builder().whenever(Reaction.UNIT_PLAYED, HEARD).build(),
            GIVER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.playFromGraveyard(ctx.state().cardAt(ctx.side(), Zone.GRAVEYARD, 0), ctx.enemy()))
                    .build()), Map.of(
            LOUD, CardScript.builder().whenever(Reaction.UNIT_PLAYED, (ctx, player, _, _) -> {
                if (player == ctx.side()) {
                    ctx.boost(ctx.self(), 10);
                }
            }).build()));

    private final EngineHarness harness = new EngineHarness(SCRIPTS, CardCatalog.of(List.of(SHOUTER, LISTENER, GIVER)));

    @Test
    void aCardHearsThePlayAgainWithItsInfusions() {
        // p0: 0 listener melee, 1 (5) melee, 2 shouter, 3 | p1: 4 listener melee, 5
        var state = Given.state().melee(0, LISTENER, unit(1, 5)).hand(0, SHOUTER, unit(3, 1))
                .melee(1, LISTENER).hand(1, unit(5, 1)).build();
        state.setInfusions(0, 1 << LOUD);
        harness.apply(state, new PlayCard(2, Row.RANGED, 0));
        assertEquals(1 + 2 * (1 + 10), state.power(0), "the play, then once more, the infusion each time");
        assertEquals(5, state.power(1), "a unit without the reaction hears nothing");
        assertEquals(1, state.power(4), "the other side's listener is not asked again, and the play was not its own");
    }

    @Test
    void aLockedCardDoesNotHearIt() {
        // p0: 0 listener melee, 1 shouter, 2 | p1: 3
        var state = Given.state().melee(0, LISTENER).hand(0, SHOUTER, unit(2, 1)).hand(1, unit(3, 1)).build();
        state.addStatus(0, Status.LOCK);
        harness.apply(state, new PlayCard(1, Row.RANGED, 0));
        assertEquals(1, state.power(0));
    }

    @Test
    void theOpponentPlaysAUnitFromYourGraveyard() {
        // p0: 0 giver, 1, graveyard 2 (4) | p1: 3
        var state = Given.state().hand(0, GIVER, unit(1, 1)).graveyard(0, unit(2, 4)).hand(1, unit(3, 1)).build();
        harness.apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(1, state.pendingChoice().orElseThrow().player(), "the opponent places it");
        harness.apply(state, new Choose(List.of(Row.RANGED.ordinal())));
        assertEquals(Zone.RANGED, state.zoneOf(2));
        assertEquals(1, state.sideOf(2));
        assertEquals(Optional.of(Zone.GRAVEYARD), state.playedFrom(2));
    }
}
