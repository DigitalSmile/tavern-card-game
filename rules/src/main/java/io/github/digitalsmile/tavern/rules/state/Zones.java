package io.github.digitalsmile.tavern.rules.state;

import io.github.digitalsmile.tavern.rules.hash.Hash64;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;

import java.util.Optional;

/// Where the cards of one [GameState] lie, and what lies on the rows: an [IntList] of instance ids per
/// side and zone (index 0 is the leftmost card of a row, the first card of the hand, the bottom card of
/// the deck), and per side and row the [RowEffect] (ordinal + 1, 0 for none) with its remaining turns.
///
/// Which zone holds an instance is also in its columns ([InstanceColumns]); [GameState] keeps the two in
/// step. A [#copy()] copies every list and array.
final class Zones {

    private static final int ZONES = Zone.values().length;
    private static final int ROWS = Row.values().length;
    private static final RowEffect[] ROW_EFFECT_VALUES = RowEffect.values();

    private final IntList[][] lists;
    private final int[] rowEffects;
    private final int[] rowEffectTurns;

    /// Empty zones, each list sized for half of `capacity` instances.
    Zones(int capacity) {
        lists = new IntList[GameState.PLAYERS][ZONES];
        rowEffects = new int[GameState.PLAYERS * ROWS];
        rowEffectTurns = new int[GameState.PLAYERS * ROWS];
        for (var sideZones : lists) {
            for (int z = 0; z < ZONES; z++) {
                sideZones[z] = new IntList(capacity / 2);
            }
        }
    }

    private Zones(Zones other) {
        lists = new IntList[GameState.PLAYERS][ZONES];
        for (int s = 0; s < GameState.PLAYERS; s++) {
            for (int z = 0; z < ZONES; z++) {
                lists[s][z] = new IntList(other.lists[s][z]);
            }
        }
        rowEffects = other.rowEffects.clone();
        rowEffectTurns = other.rowEffectTurns.clone();
    }

    /// Deep copy.
    Zones copy() {
        return new Zones(this);
    }

    /// The list of `zone` (by ordinal) on `side`.
    IntList list(int side, int zone) {
        return lists[side][zone];
    }

    /// The list of `zone` on `side`.
    IntList list(int side, Zone zone) {
        return lists[side][zone.ordinal()];
    }

    Optional<RowEffect> rowEffect(int side, Row row) {
        int value = rowEffects[rowIndex(side, row)];
        return value == 0 ? Optional.empty() : Optional.of(ROW_EFFECT_VALUES[value - 1]);
    }

    int rowEffectTurns(int side, Row row) {
        return rowEffectTurns[rowIndex(side, row)];
    }

    /// Puts `effect` on `row` of `side` for `turns` turns; an empty `effect` (or `turns` ≤ 0) clears it.
    void setRowEffect(int side, Row row, Optional<RowEffect> effect, int turns) {
        int index = rowIndex(side, row);
        boolean present = effect.isPresent() && turns > 0;
        rowEffects[index] = present ? effect.get().ordinal() + 1 : 0;
        rowEffectTurns[index] = present ? turns : 0;
    }

    /// Hashes the row effects and their turns, row by row: the first part of the state's hash that is theirs.
    void hashRowEffects(Hash64 h) {
        for (int i = 0; i < rowEffects.length; i++) {
            h.putInt(rowEffects[i]).putInt(rowEffectTurns[i]);
        }
    }

    /// Hashes every zone's list, side 0's zones first: the second part of the state's hash that is theirs.
    void hashLists(Hash64 h) {
        for (var sideZones : lists) {
            for (var list : sideZones) {
                list.putInto(h);
            }
        }
    }

    private static int rowIndex(int side, Row row) {
        return side * ROWS + row.ordinal();
    }
}
