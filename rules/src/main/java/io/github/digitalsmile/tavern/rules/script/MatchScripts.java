package io.github.digitalsmile.tavern.rules.script;

import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Zone;

/// What the scripts of one match's cards do, worked out from the instances' definitions alone (ADR 0176):
/// the reactions some card hears from each zone besides the board, and whether a card has a Grace.
///
/// The engine keeps it in the state (`GameState.definitionsMemo()`) until an instance is added or a
/// definition replaced. Copies of the state share it, so it never changes once made.
public final class MatchScripts {

    private final ScriptTable table;
    private final long[] heard;
    private final boolean graces;

    private MatchScripts(ScriptTable table, long[] heard, boolean graces) {
        this.table = table;
        this.heard = heard;
        this.graces = graces;
    }

    /// Works out what `table`'s scripts do for the instances of `state` as they are now.
    public static MatchScripts of(ScriptTable table, GameView state) {
        long[] heard = new long[Zone.values().length];
        boolean graces = false;
        for (int id = 0, count = state.instanceCount(); id < count; id++) {
            int cardId = state.def(id).id();
            for (var zone : CardScript.REACTION_ZONES) {
                heard[zone.ordinal()] |= table.zoneReactions(cardId, zone);
            }
            graces |= table.has(cardId, Trigger.GRACE);
        }
        return new MatchScripts(table, heard, graces);
    }

    /// Whether this was worked out for `table`'s scripts.
    public boolean isFor(ScriptTable table) {
        return this.table == table;
    }

    /// What some card of the match hears from `zone` ([ScriptTable#zoneReactions]), as a mask of
    /// [ScriptTable#bit]s; 0 for a row. A reaction no card hears from a zone spares the scan of that zone.
    public long heardIn(Zone zone) {
        return heard[zone.ordinal()];
    }

    /// Whether a card of the match has a Grace: without one, the board is not scanned for Graces after
    /// every event.
    public boolean graces() {
        return graces;
    }
}
