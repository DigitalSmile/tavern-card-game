package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Mulligan;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// The `CARD_DISCARDED` reaction (the Skellige base set): a card an effect moves from a hand to its
/// owner's graveyard is seen by the board, for the owner, and by the card itself from the graveyard;
/// a mulligan is no Discard. Ids: player 0's cards in the order added, then player 1's.
class DiscardReactionTest {

    private static final CardDef WATCHER = unit(951, 1);
    private static final CardDef DISCARDER = unit(952, 1);
    private static final CardDef RETURNER = unit(953, 2);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            // Whenever you Discard a card, boost self by 1.
            WATCHER.id(), CardScript.builder().whenever(Reaction.CARD_DISCARDED, (ctx, player, _, _) -> {
                if (player == ctx.side()) {
                    ctx.boost(ctx.self(), 1);
                }
            }).build(),
            // Deploy: Discard the rightmost card in your hand.
            DISCARDER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.hand().reversed().stream().findFirst().ifPresent(ctx::discard)).build(),
            // When this unit is Discarded, Summon it from your graveyard to your Melee row.
            RETURNER.id(), CardScript.builder()
                    .wheneverIn(Zone.GRAVEYARD, Reaction.CARD_DISCARDED, (ctx, _, card, _) -> {
                        if (card == ctx.self()) {
                            ctx.summonFrom(ctx.self(), Zone.GRAVEYARD, Row.MELEE, -1);
                        }
                    }).build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(WATCHER, DISCARDER, RETURNER)));

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    @Test
    void aDiscardIsSeenByItsOwnersBoardAndByTheCardItself() {
        // p0: 0 watcher melee, 1 discarder, 2 returner | p1: 3 watcher melee, 4
        var state = Given.state().melee(0, WATCHER).hand(0, DISCARDER, RETURNER).melee(1, WATCHER)
                .hand(1, unit(4, 1)).build();
        apply(state, new PlayCard(1, Row.MELEE, 1));
        assertEquals(Zone.MELEE, state.zoneOf(2), "discarded, then summoned back from the graveyard");
        assertEquals(2, state.power(0), "the owner's board saw the discard");
        assertEquals(1, state.power(3), "the other side did not");
    }

    @Test
    void aMulliganIsNoDiscard() {
        // p0: 0 watcher melee, 1 returner, 2; deck 3 | p1: 4
        var state = Given.state().melee(0, WATCHER).hand(0, RETURNER, unit(2, 1)).deck(0, unit(3, 1))
                .hand(1, unit(4, 1)).mulliganOf(0, 1).build();
        apply(state, new Mulligan(1));
        assertEquals(Zone.DECK, state.zoneOf(1));
        assertEquals(1, state.power(0), "nothing was discarded");
    }
}
