package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// `Reaction.GRAVEYARD_CHANGED` (slice 3e): a card entering a graveyard (destroyed, discarded, created there, a
/// special played) or leaving it (returned to a hand, Summoned, played) is reported with the graveyard's side and
/// the direction. Ids: player 0's cards in the order added, then player 1's.
class GraveyardChangedTest {

    /// "Deploy: Destroy the enemy units, Discard your hand, create a Beast in your graveyard, return the oldest
    /// graveyard card to your hand and Summon the next one to your Ranged row."
    private static final CardDef DIGGER = unit(991, 1);
    /// "Whenever a card enters a graveyard, boost self by 10; whenever one leaves, by 1; by 100 more if it is the
    /// opponent's graveyard."
    private static final CardDef WATCHER = unit(992, 1);
    private static final CardDef BEAST = unit(993, 4);
    private static final CardDef RITE = TestCards.special(994);

    private static final int ENTERED = 10;
    private static final int OPPONENTS = 100;

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            DIGGER.id(), CardScript.builder()
                    .deploy(ctx -> {
                        ctx.enemyUnits().forEach(ctx::destroy);
                        ctx.hand().forEach(ctx::discard);
                        ctx.createInGraveyard(BEAST.id());
                        var graveyard = ctx.state().cards(ctx.side(), Zone.GRAVEYARD);
                        ctx.returnToHand(graveyard[0]);
                        ctx.summonFrom(graveyard[1], Zone.GRAVEYARD, Row.RANGED, -1);
                    })
                    .build(),
            RITE.id(), CardScript.builder().deploy(_ -> {
            }).build(),
            WATCHER.id(), CardScript.builder()
                    .whenever(Reaction.GRAVEYARD_CHANGED, (ctx, side, _, direction) -> ctx.boost(ctx.self(),
                            (direction > 0 ? ENTERED : 1) + (side == ctx.side() ? 0 : OPPONENTS)))
                    .build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(DIGGER, WATCHER, BEAST, RITE)));

    @Test
    void cardsEnteringAndLeavingAreReported() {
        // p0: 0 watcher ranged, 1 digger, 2, graveyard 3, 4 | p1: 5 (3) melee, 6
        var state = Given.state().ranged(0, WATCHER).hand(0, DIGGER, unit(2, 1)).graveyard(0, unit(3, 2), unit(4, 2))
                .melee(1, unit(5, 3)).hand(1, unit(6, 1)).build();
        engine.apply(state, new PlayCard(1, Row.MELEE, 0));
        InvariantChecker.requireValid(state);
        assertEquals(List.of(Zone.GRAVEYARD, Zone.GRAVEYARD, Zone.HAND, Zone.RANGED),
                List.of(state.zoneOf(5), state.zoneOf(2), state.zoneOf(3), state.zoneOf(4)));
        assertEquals(1 + (ENTERED + OPPONENTS) + ENTERED + ENTERED + 1 + 1, state.power(0),
                "the enemy unit, the discard and the created Beast entered; two cards left");
    }

    @Test
    void aPlayedSpecialEntersTheGraveyard() {
        // p0: 0 watcher ranged, 1 rite, 2 | p1: 3
        var state = Given.state().ranged(0, WATCHER).hand(0, RITE, unit(2, 1)).hand(1, unit(3, 1)).build();
        engine.apply(state, new PlaySpecial(1));
        InvariantChecker.requireValid(state);
        assertEquals(1 + ENTERED, state.power(0));
    }
}
