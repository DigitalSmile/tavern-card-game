package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.event.Event.CardCreated;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// `EffectContext.createInGraveyard` ("Spawn the other in your graveyard", Delirium): a new instance
/// of the card joins the controller's graveyard. Ids: player 0's cards in the order added, then
/// player 1's, then the command zone; created cards follow.
class CreateInGraveyardTest {

    private static final CardDef CORPSE = unit(961, 4);
    private static final CardDef GRAVEDIGGER = unit(962, 1);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            // Deploy: Spawn a Corpse in your graveyard.
            GRAVEDIGGER.id(), CardScript.builder().deploy(ctx -> ctx.createInGraveyard(CORPSE.id())).build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(CORPSE, GRAVEDIGGER)));

    @Test
    void theCardAppearsInTheControllersGraveyard() {
        // p0: 0 gravedigger, 1 | p1: 2; the created card is the last instance
        var state = Given.state().hand(0, GRAVEDIGGER, unit(1, 1)).hand(1, unit(2, 1)).build();
        int before = state.instanceCount();
        var events = engine.apply(state, new PlayCard(0, Row.MELEE, 0));
        InvariantChecker.requireValid(state);
        int corpse = state.instanceCount() - 1;
        assertEquals(before + 1, state.instanceCount());
        assertEquals(Zone.GRAVEYARD, state.zoneOf(corpse));
        assertEquals(0, state.owner(corpse));
        assertEquals(CORPSE.id(), state.def(corpse).id());
        assertEquals(4, state.power(corpse), "a base copy");
        assertTrue(events.contains(new CardCreated(corpse, CORPSE.id(), 0, Zone.GRAVEYARD)));
    }
}
