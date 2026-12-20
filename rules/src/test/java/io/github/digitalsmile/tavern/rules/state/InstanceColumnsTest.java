package io.github.digitalsmile.tavern.rules.state;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.hash.Fnv1a64;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.script.MatchScripts;
import io.github.digitalsmile.tavern.rules.script.ScriptTable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstanceColumnsTest {

    @Test
    void addGrowsEveryColumnAndTakesPowerAndArmorFromTheDefinition() {
        // given
        var columns = new InstanceColumns(1);
        // when
        for (int i = 0; i < 10; i++) {
            assertEquals(i, columns.add(unit(1 + i, 2 + i), i % 2, Zone.DECK));
        }
        // then
        assertEquals(10, columns.count);
        assertEquals(List.of(11, 1, 11), List.of(columns.power[9], columns.owner[9], columns.basePower[9]));
        assertEquals(Zone.DECK, columns.zoneOf(9));
        assertEquals(1, columns.side[9]);
        assertEquals(Optional.empty(), columns.playedFrom(9));
        assertThrows(IllegalArgumentException.class, () -> columns.zoneOf(10));
    }

    @Test
    void aCopyClonesEveryColumnAndListAndSharesTheMemo() {
        // given
        var columns = withTwo();
        var memo = memo();
        columns.definitionsMemo = memo;
        columns.remember(0, 1);
        columns.addCategory(0, "Cultist");
        // when
        var copy = columns.copy();
        copy.power[0] = 9;
        copy.remember(0, 0);
        copy.forget(0, 1);
        copy.addCategory(1, "Witcher");
        // then
        assertEquals(1, columns.power[0]);
        assertEquals(List.of(1), columns.remembered(0));
        assertEquals(List.of(0), copy.remembered(0));
        assertEquals(List.of("Cultist"), columns.categoryNames);
        assertTrue(copy.hasCategory(1, "Witcher"));
        assertSame(memo, copy.definitionsMemo);
    }

    @Test
    void anAddedInstanceOrAReplacedDefinitionDropsTheMemo() {
        var columns = withTwo();
        columns.definitionsMemo = memo();
        columns.setDef(0, unit(7, 5));
        assertNull(columns.definitionsMemo);
        assertEquals(5, columns.basePower[0]);

        columns.definitionsMemo = memo();
        columns.add(unit(8, 1), 0, Zone.HAND);
        assertNull(columns.definitionsMemo);
    }

    @Test
    void boardDataIsClearedTogether() {
        var columns = withTwo();
        columns.statuses[0] = 1;
        columns.faceDown[0] = true;
        columns.counter[0] = 3;
        assertTrue(columns.hasBoardData(0));
        columns.clearBoardData(0);
        assertFalse(columns.hasBoardData(0));
        assertEquals(3, columns.counter[0], "a counter is not board data");
    }

    @Test
    void eachColumnIsInItsHash() {
        List<Consumer<InstanceColumns>> changes = List.of(
                c -> c.power[1] = 7,
                c -> c.basePower[1] = 7,
                c -> c.zone[1] = (byte) Zone.HAND.ordinal(),
                c -> c.faceDown[1] = true,
                c -> c.pendingStatuses[1] = 2,
                c -> c.remember(1, 0),
                c -> c.startingCards = 1,
                c -> c.setDef(1, unit(9, 1)));
        var base = withTwo();
        for (var change : changes) {
            var copy = base.copy();
            change.accept(copy);
            assertNotEquals(columnsHash(base), columnsHash(copy));
            assertEquals(namesHash(base), namesHash(copy), "the names are hashed apart");
        }
        var named = base.copy();
        named.addCategory(0, "Cultist");
        assertNotEquals(namesHash(base), namesHash(named));
    }

    private static InstanceColumns withTwo() {
        var columns = new InstanceColumns(2);
        columns.add(unit(1, 1), 0, Zone.MELEE);
        columns.add(unit(2, 2), 1, Zone.MELEE);
        columns.startingCards = 2;
        return columns;
    }

    /// A memo of a match without scripts.
    private static MatchScripts memo() {
        return MatchScripts.of(ScriptTable.of(CardScripts.of(Map.of())), Given.state().build());
    }

    private static long columnsHash(InstanceColumns columns) {
        var h = new Fnv1a64();
        columns.hashColumns(h);
        return h.value();
    }

    private static long namesHash(InstanceColumns columns) {
        var h = new Fnv1a64();
        columns.hashCategoryNames(h);
        return h.value();
    }
}
