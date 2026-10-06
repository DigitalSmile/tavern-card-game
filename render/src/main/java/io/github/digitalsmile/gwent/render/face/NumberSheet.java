package io.github.digitalsmile.gwent.render.face;

import java.util.Objects;

/// gwent.one's power and armor digits as two layers of the face array (ADR 0053), and where they go
/// on a face. Each layer is a grid of cells of one size, [#columns] to a row: the power layer holds
/// power 0 to [#LARGEST] in cells 0 to 20; the armor layer holds armor 0 to [#LARGEST] the same way,
/// and the armor's shield icon at [#iconCell]. A cell holds what lands in its box on the face, so the
/// card shader maps the box onto the cell.
///
/// Boxes and cells are fractions, `u` across from the left and `v` down from the top: boxes of the
/// face, cells of their layer.
///
/// @param powerKey the power layer's face key, asked of the provider like a face
/// @param armorKey the armor layer's face key
/// @param columns  cells to a row of the grid
/// @param cell     the size of a grid cell (`u1`, `v1` from 0, 0)
/// @param power    where a power goes on the face
/// @param armor    where an armor goes on the face
/// @param icon     where the armor's shield icon goes on the face
/// @param iconCell where the icon is on the armor layer
public record NumberSheet(long powerKey, long armorKey, int columns, Box cell, Box power, Box armor, Box icon,
                          Box iconCell) {

    /// The largest number gwent.one draws as a picture: larger ones are painted over the scene.
    public static final int LARGEST = 20;
    /// Cells per kind of number: 0 to [#LARGEST].
    public static final int CELLS = LARGEST + 1;

    /// A box: from `u0, v0` to `u1, v1`.
    public record Box(float u0, float v0, float u1, float v1) {

        public Box {
            if (!(u0 < u1 && v0 < v1)) {
                throw new IllegalArgumentException("an empty box " + u0 + "," + v0 + " to " + u1 + "," + v1);
            }
        }

        public float width() {
            return u1 - u0;
        }

        public float height() {
            return v1 - v0;
        }
    }

    public NumberSheet {
        Objects.requireNonNull(cell, "cell");
        Objects.requireNonNull(power, "power");
        Objects.requireNonNull(armor, "armor");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(iconCell, "iconCell");
        int rows = (CELLS + columns - 1) / Math.max(1, columns);
        if (columns <= 0 || columns * cell.width() > 1.0001f || rows * cell.height() > 1.0001f) {
            throw new IllegalArgumentException(CELLS + " cells of " + cell + ", " + columns + " to a row, do not fit");
        }
    }

    /// The grid cell of `number` (0 to [#LARGEST]) on its layer.
    public Box cellOf(int number) {
        if (number < 0 || number > LARGEST) {
            throw new IllegalArgumentException("no cell for " + number);
        }
        int column = number % columns;
        int row = number / columns;
        return new Box(column * cell.width(), row * cell.height(), (column + 1) * cell.width(), (row + 1) * cell.height());
    }

    /// The card shader's numbers uniform, six float4s: `(power layer, armor layer, columns, 0)`, the
    /// cell's size, then the power, armor and icon boxes and the icon's cell as `(u0, v0, u1, v1)`.
    public float[] uniforms(int powerLayer, int armorLayer) {
        return new float[]{powerLayer, armorLayer, columns, 0, cell.width(), cell.height(), 0, 0,
                power.u0(), power.v0(), power.u1(), power.v1(), armor.u0(), armor.v0(), armor.u1(), armor.v1(),
                icon.u0(), icon.v0(), icon.u1(), icon.v1(), iconCell.u0(), iconCell.v0(), iconCell.u1(), iconCell.v1()};
    }
}
