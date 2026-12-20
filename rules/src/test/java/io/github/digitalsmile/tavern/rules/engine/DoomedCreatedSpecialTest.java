package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.event.Event.MarkedDoomed;
import io.github.digitalsmile.tavern.rules.fixture.EngineHarness;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.special;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A special created and played with Doomed ("play a copy and give it Doomed", Francesca) is banished
/// after it resolves, not buried (ADR 0114). Ids: player 0's cards in the order added, then player 1's.
class DoomedCreatedSpecialTest {

    /// "Create and play a Spark with Doomed."
    private static final CardDef FORGE = special(961);
    /// "Damage the highest enemy unit by 2."
    private static final CardDef SPARK = special(962);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            FORGE.id(), CardScript.builder().deploy(ctx -> ctx.createAndPlay(SPARK.id(), -1, Status.DOOMED)).build(),
            SPARK.id(), CardScript.builder().deploy(ctx -> ctx.enemyUnits().stream().findFirst()
                    .ifPresent(id -> ctx.damage(id, 2))).build()));

    private final EngineHarness harness = new EngineHarness(SCRIPTS, CardCatalog.of(List.of(FORGE, SPARK)));

    @Test
    void theCopyIsBanishedAfterItResolves() {
        // p0: 0 forge, 1 | p1: 2 (5) melee, 3
        var state = Given.state().hand(0, FORGE, unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        var events = harness.apply(state, new PlaySpecial(0));
        int spark = state.instanceCount() - 1;
        assertEquals(SPARK.id(), state.def(spark).id());
        assertEquals(3, state.power(2), "it resolved");
        assertEquals(Zone.BANISHED, state.zoneOf(spark));
        assertTrue(events.contains(new MarkedDoomed(spark)));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0), "the forge itself is not Doomed");
    }
}
