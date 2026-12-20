package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;

import java.util.Optional;

/// What the Scoia'tael Characters' rules ask of the rows (ADR 0116).
final class ScoiataelPlays {

    private ScoiataelPlays() {
    }

    /// The units on `side`'s `row`.
    static int units(GameState state, int side, Row row) {
        int units = 0;
        for (int id : state.cards(side, row.zone())) {
            units += state.def(id).type() == CardType.UNIT ? 1 : 0;
        }
        return units;
    }

    /// `side`'s row with more units than the other; none while they hold as many.
    static Optional<Row> fullest(GameState state, int side) {
        int melee = units(state, side, Row.MELEE);
        int ranged = units(state, side, Row.RANGED);
        return melee == ranged ? Optional.empty() : Optional.of(melee > ranged ? Row.MELEE : Row.RANGED);
    }
}
