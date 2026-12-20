package io.github.digitalsmile.tavern.rules.state;

import java.util.Objects;

/// One row of one side, as the option of a row choice ("damage all units on a row"). Its
/// [#code()] (`side * 2 + row ordinal`) is the int the choice carries.
///
/// @param side the side the row belongs to
/// @param row  melee or ranged
public record RowRef(int side, Row row) {

    public RowRef {
        Objects.requireNonNull(row, "row");
        if (side < 0 || side >= GameState.PLAYERS) {
            throw new IllegalArgumentException("no side " + side);
        }
    }

    /// The int a choice carries for this row.
    public int code() {
        return side * Row.values().length + row.ordinal();
    }

    /// The row a choice option stands for.
    public static RowRef of(int code) {
        int rows = Row.values().length;
        return new RowRef(code / rows, Row.values()[code % rows]);
    }
}
