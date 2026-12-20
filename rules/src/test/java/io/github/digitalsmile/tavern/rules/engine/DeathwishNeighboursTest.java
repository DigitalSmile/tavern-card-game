package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.effect.Effect.Fire;
import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.fixture.EngineHarness;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.artifact;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// A Deathwish knows the neighbours the unit had ("Deathwish: Boost adjacent allied units by 2",
/// Siren): the `Fire` carries them packed in its memo, `EffectContext.neighboursAtDeath()` reads them.
class DeathwishNeighboursTest {

    private static final CardDef MOURNED = unit(951, 3);
    private static final CardDef KILLER = unit(952, 1);
    private static final CardDef MOURNED_ARTIFACT = artifact(953);
    private static final CardDef BREAKER = unit(954, 1);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            MOURNED.id(), CardScript.builder()
                    .deathwish(ctx -> ctx.neighboursAtDeath().forEach(id -> ctx.boost(id, 2))).build(),
            KILLER.id(), CardScript.builder().deploy(ctx -> ctx.enemyUnits().stream()
                    .filter(id -> ctx.state().def(id).id() == MOURNED.id()).forEach(ctx::destroy)).build(),
            MOURNED_ARTIFACT.id(), CardScript.builder()
                    .deathwish(ctx -> ctx.neighboursAtDeath().forEach(id -> ctx.boost(id, 2))).build(),
            BREAKER.id(), CardScript.builder().deploy(ctx -> Board.cards(ctx.state(), ctx.enemy()).stream()
                    .filter(id -> ctx.state().def(id).id() == MOURNED_ARTIFACT.id()).forEach(ctx::destroy)).build()));
    private static final CardCatalog CATALOG = CardCatalog.of(List.of(MOURNED, KILLER, MOURNED_ARTIFACT, BREAKER));

    private final EngineHarness harness = new EngineHarness(SCRIPTS, CATALOG);

    @Test
    void theDeathwishBoostsTheUnitsThatStoodNextToIt() {
        // p0: 0 (4) melee, 1 mourned melee, 2 (4) melee, 3 (4) melee, 4 | p1: 5 killer, 6
        var state = Given.state().melee(0, unit(0, 4), MOURNED, unit(2, 4), unit(3, 4)).hand(0, unit(4, 1))
                .hand(1, KILLER, unit(6, 1)).turnOf(1).build();
        harness.apply(state, new PlayCard(5, Row.MELEE, 0));
        assertEquals(List.of(6, 6, 4), List.of(state.power(0), state.power(2), state.power(3)));
    }

    @Test
    void aUnitAtTheEndOfTheRowHasOneNeighbour() {
        // p0: 0 mourned melee, 1 (4) melee, 2 | p1: 3 killer, 4
        var state = Given.state().melee(0, MOURNED, unit(1, 4)).hand(0, unit(2, 1)).hand(1, KILLER, unit(4, 1))
                .turnOf(1).build();
        harness.apply(state, new PlayCard(3, Row.MELEE, 0));
        assertEquals(6, state.power(1));
    }

    @Test
    void anArtifactsDeathwishHasTheRowsFirstUnitAsItsRightNeighbour() {
        // p0: 0 (4) melee, 1 mourned artifact melee, 2 (4) melee, 3 | p1: 4 breaker, 5
        var state = Given.state().melee(0, unit(0, 4), MOURNED_ARTIFACT, unit(2, 4)).hand(0, unit(3, 1))
                .hand(1, BREAKER, unit(5, 1)).turnOf(1).build();
        harness.apply(state, new PlayCard(4, Row.MELEE, 0));
        assertEquals(List.of(6, 4), List.of(state.power(0), state.power(2)),
                "the artifact is not among the row's units: no left neighbour, the row's first unit on its right");
    }

    @Test
    void theMemoPacksBothNeighbours() {
        assertEquals(List.of(7, 12), List.of(Fire.leftOf(Fire.neighbours(7, 12)), Fire.rightOf(Fire.neighbours(7, 12))));
        assertEquals(List.of(-1, -1), List.of(Fire.leftOf(Fire.neighbours(-1, -1)), Fire.rightOf(Fire.neighbours(-1, -1))));
        assertEquals(new Fire(1, Trigger.DEATHWISH, 0, Zone.MELEE).stableHash(),
                new Fire(1, Trigger.DEATHWISH, 0, Zone.MELEE, PendingChoice.NO_MEMO).stableHash(),
                "no memo hashes as before");
    }
}
