package io.github.digitalsmile.tavern.cards.script.monsters;

import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;

/// Row choices the Monsters base-set tests share.
final class MonstersBaseSetFixtures {

    private MonstersBaseSetFixtures() {
    }

    /// The choice option of `side`'s melee row.
    static int melee(int side) {
        return new RowRef(side, Row.MELEE).code();
    }

    /// The choice option of `side`'s ranged row.
    static int ranged(int side) {
        return new RowRef(side, Row.RANGED).code();
    }
}
