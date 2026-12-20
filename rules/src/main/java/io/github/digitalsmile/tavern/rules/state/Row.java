package io.github.digitalsmile.tavern.rules.state;

/// The two board rows of each side (plan section 3). Units may be played on either row.
public enum Row {
    MELEE,
    RANGED;

    /// The zone holding this row's cards.
    public Zone zone() {
        return switch (this) {
            case MELEE -> Zone.MELEE;
            case RANGED -> Zone.RANGED;
        };
    }

    /// The other row of the same side (target of "move to the other row").
    public Row other() {
        return this == MELEE ? RANGED : MELEE;
    }
}
