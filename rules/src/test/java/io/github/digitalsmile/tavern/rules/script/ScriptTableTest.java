package io.github.digitalsmile.tavern.rules.script;

import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScriptTableTest {

    private static final CardScript DEPLOY = CardScript.builder().deploy(_ -> {
    }).build();
    private static final CardScript REACTOR = CardScript.builder()
            .whenever(Reaction.BOOSTED, (_, _, _, _) -> {
            })
            .grace(5, _ -> {
            })
            .wheneverIn(Zone.HAND, Reaction.UNIT_PLAYED, (_, _, _, _) -> {
            })
            .build();

    @Test
    void cardIdsOfOneSetAreStoredDensely() {
        var table = ScriptTable.of(CardScripts.of(Map.of(112103, DEPLOY, 203262, REACTOR)));
        assertTrue(table.dense());
        assertLooksUp(table, 112103, 203262);
    }

    @Test
    void widelySpreadIdsAreProbed() {
        var table = ScriptTable.of(CardScripts.of(Map.of(-5, DEPLOY, 1 << 30, REACTOR)));
        assertFalse(table.dense());
        assertLooksUp(table, -5, 1 << 30);
    }

    @Test
    void probedIdsThatCollideAreAllFound() {
        // sparse ids in a small table: linear probing must keep each one apart
        var scripts = new HashMap<Integer, CardScript>();
        for (int i = 0; i < 64; i++) {
            scripts.put(i * (ScriptTable.MAX_DENSE_SPAN + 1), i % 2 == 0 ? DEPLOY : REACTOR);
        }
        var table = ScriptTable.of(CardScripts.of(scripts));
        assertFalse(table.dense());
        assertEquals(64, table.size());
        scripts.forEach((id, script) -> assertSame(script, table.get(id)));
        assertNull(table.get(7));
    }

    @Test
    void findHandsOutTheSameOptionalEveryTime() {
        var table = ScriptTable.of(CardScripts.of(Map.of(10, DEPLOY)));
        assertSame(table.find(10), table.find(10));
        assertSame(DEPLOY, table.find(10).orElseThrow());
        assertTrue(table.find(11).isEmpty());
    }

    @Test
    void masksAnswerTriggersAndBoardReactions() {
        var table = ScriptTable.of(CardScripts.of(Map.of(1, DEPLOY, 2, REACTOR)));
        assertTrue(table.has(1, Trigger.DEPLOY));
        assertFalse(table.has(1, Trigger.GRACE));
        assertTrue(table.has(2, Trigger.GRACE));
        assertTrue(table.reactsTo(2, Reaction.BOOSTED));
        assertFalse(table.reactsTo(2, Reaction.UNIT_PLAYED), "a hand reaction is not a board reaction");
        assertFalse(table.reactsTo(1, Reaction.BOOSTED));
        assertFalse(table.has(3, Trigger.DEPLOY), "no script, no ability");
        assertEquals(Set.of(Zone.HAND), table.reactionZones());
    }

    @Test
    void heardCoversBoardAndZoneReactionsAndInfusions() {
        var infusion = CardScript.builder().whenever(Reaction.UNIT_DAMAGED, (_, _, _, _) -> {
        }).build();
        var table = ScriptTable.of(CardScripts.of(Map.of(1, DEPLOY, 2, REACTOR), Map.of(0, infusion)));
        assertTrue(table.heard(Reaction.BOOSTED), "on the board");
        assertTrue(table.heard(Reaction.UNIT_PLAYED), "from the hand");
        assertTrue(table.heard(Reaction.UNIT_DAMAGED), "by an infusion");
        assertFalse(table.heard(Reaction.BOOSTED_BY_OTHER));
        assertFalse(ScriptTable.of(CardScripts.NONE).heard(Reaction.BOOSTED));
    }

    @Test
    void zoneMasksAnswerReactionsOffTheBoard() {
        var table = ScriptTable.of(CardScripts.of(Map.of(1, DEPLOY, 2, REACTOR)));
        assertTrue(table.reactsIn(2, Zone.HAND, Reaction.UNIT_PLAYED));
        assertFalse(table.reactsIn(2, Zone.DECK, Reaction.UNIT_PLAYED), "only from the hand");
        assertFalse(table.reactsIn(2, Zone.HAND, Reaction.BOOSTED), "a board reaction is not a hand reaction");
        assertFalse(table.reactsIn(2, Zone.MELEE, Reaction.BOOSTED), "rows are reactsTo's");
        assertFalse(table.reactsIn(1, Zone.HAND, Reaction.UNIT_PLAYED));
        assertFalse(table.reactsIn(3, Zone.HAND, Reaction.UNIT_PLAYED), "no script, no reaction");
        assertTrue(table.heardIn(Zone.HAND, Reaction.UNIT_PLAYED));
        assertFalse(table.heardIn(Zone.HAND, Reaction.BOOSTED));
        assertFalse(table.heardIn(Zone.GRAVEYARD, Reaction.UNIT_PLAYED));
    }

    @Test
    void anEmptyTableHasNoScripts() {
        var table = ScriptTable.of(CardScripts.NONE);
        assertEquals(0, table.size());
        assertNull(table.get(0));
        assertTrue(table.find(112103).isEmpty());
        assertFalse(table.has(0, Trigger.DEPLOY));
        assertTrue(table.reactionZones().isEmpty());
    }

    private static void assertLooksUp(ScriptTable table, int deployId, int reactorId) {
        assertEquals(2, table.size());
        assertSame(DEPLOY, table.get(deployId));
        assertSame(REACTOR, table.get(reactorId));
        assertNull(table.get(deployId - 1), "below the smallest id");
        assertNull(table.get(reactorId + 1), "above the largest id");
        assertNull(table.get(deployId + 1), "inside the span, not scripted");
        assertNull(table.get(Integer.MIN_VALUE));
        assertNull(table.get(Integer.MAX_VALUE));
    }

    @Test
    void aCardsZoneReactionsAreAMaskOfBits() {
        var table = ScriptTable.of(CardScripts.of(Map.of(112103, DEPLOY, 203262, REACTOR)));
        assertEquals(ScriptTable.bit(Reaction.UNIT_PLAYED), table.zoneReactions(203262, Zone.HAND));
        assertEquals(0, table.zoneReactions(203262, Zone.DECK), "it hears nothing from the deck");
        assertEquals(0, table.zoneReactions(203262, Zone.MELEE), "a row is no reaction zone");
        assertEquals(0, table.zoneReactions(112103, Zone.HAND), "no zone reaction");
        assertEquals(0, table.zoneReactions(1, Zone.HAND), "no script");
    }

    @Test
    void everyReactionHasItsOwnBitWhateverItsOrdinal() {
        // ADR 0113: the masks are longs, so reactions past the 32nd are told apart too
        assertTrue(Reaction.values().length <= ScriptTable.MAX_REACTIONS);
        assertTrue(Trigger.values().length <= ScriptTable.MAX_TRIGGERS);
        for (var reaction : Reaction.values()) {
            var table = ScriptTable.of(CardScripts.of(Map.of(7, CardScript.builder()
                    .whenever(reaction, (_, _, _, _) -> {
                    })
                    .wheneverIn(Zone.HAND, reaction, (_, _, _, _) -> {
                    }).build())));
            for (var other : Reaction.values()) {
                assertEquals(other == reaction, table.reactsTo(7, other), reaction + " / " + other);
                assertEquals(other == reaction, table.reactsIn(7, Zone.HAND, other), reaction + " / " + other);
                assertEquals(other == reaction, table.heard(other), reaction + " / " + other);
            }
        }
    }
}
