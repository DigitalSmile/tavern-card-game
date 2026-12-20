package io.github.digitalsmile.tavern.render.face;

import java.util.Objects;

/// the card database's power and armor digits and the armor's shield icon as three layers of the face array
/// (ADR 0053), and where they go on a face. The power and armor layers are grids of cells of one
/// size, [#columns] to a row, power or armor 0 to [#LARGEST] in cells 0 to 20; the icon has a layer
/// of its own. Each cell holds what lands in its box on a face, inside a transparent gutter, so the
/// card shader maps the box onto the cell's inside and a mip level as coarse as the gutter allows
/// never reads a neighbour.
///
/// Boxes and cells are fractions, `u` across from the left and `v` down from the top: boxes of the
/// face, cells of their layer.
///
/// @param powerKey the power layer's face key, asked of the provider like a face
/// @param armorKey the armor layer's face key
/// @param iconKey  the icon layer's face key
/// @param columns  cells to a row of the grids
/// @param stride   a grid cell with its gutter (`u1`, `v1` from 0, 0)
/// @param gutter   the gutter on each side of a cell's inside (`u1`, `v1` from 0, 0)
/// @param power    where a power goes on the face
/// @param armor    where an armor goes on the face
/// @param icon     where the armor's shield icon goes on the face
/// @param iconCell where the icon is on its layer
public record NumberSheet(long powerKey, long armorKey, long iconKey, int columns, Box stride, Box gutter, Box power,
                          Box armor, Box icon, Box iconCell) {

    /// The largest number the card database draws as a picture: larger ones are painted over the scene.
    public static final int LARGEST = 20;
    /// Cells per kind of number: 0 to [#LARGEST].
    public static final int CELLS = LARGEST + 1;

    /// A box: from `u0, v0` to `u1, v1`.
    public record Box(float u0, float v0, float u1, float v1) {

        public Box {
            if (!(u0 <= u1 && v0 <= v1)) {
                throw new IllegalArgumentException("a box " + u0 + "," + v0 + " to " + u1 + "," + v1);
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
        Objects.requireNonNull(stride, "stride");
        Objects.requireNonNull(gutter, "gutter");
        Objects.requireNonNull(power, "power");
        Objects.requireNonNull(armor, "armor");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(iconCell, "iconCell");
        int rows = (CELLS + columns - 1) / Math.max(1, columns);
        if (columns <= 0 || columns * stride.width() > 1.0001f || rows * stride.height() > 1.0001f) {
            throw new IllegalArgumentException(CELLS + " cells of " + stride + ", " + columns + " to a row, do not fit");
        }
        if (2 * gutter.width() >= stride.width() || 2 * gutter.height() >= stride.height()) {
            throw new IllegalArgumentException("a gutter " + gutter + " leaves no inside to a cell of " + stride);
        }
    }

    /// The inside of the grid cell of `number` (0 to [#LARGEST]) on its layer.
    public Box cellOf(int number) {
        if (number < 0 || number > LARGEST) {
            throw new IllegalArgumentException("no cell for " + number);
        }
        float u = (number % columns) * stride.width();
        float v = (number / columns) * stride.height();
        return new Box(u + gutter.width(), v + gutter.height(), u + stride.width() - gutter.width(),
                v + stride.height() - gutter.height());
    }

    /// The card shader's numbers uniform, six float4s: `(power layer, armor layer, columns, icon
    /// layer)`, the stride and the gutter, then the power, armor and icon boxes and the icon's cell as
    /// `(u0, v0, u1, v1)`.
    public float[] uniforms(int powerLayer, int armorLayer, int iconLayer) {
        return new float[]{powerLayer, armorLayer, columns, iconLayer,
                stride.width(), stride.height(), gutter.width(), gutter.height(),
                power.u0(), power.v0(), power.u1(), power.v1(), armor.u0(), armor.v0(), armor.u1(), armor.v1(),
                icon.u0(), icon.v0(), icon.u1(), icon.v1(), iconCell.u0(), iconCell.v0(), iconCell.u1(), iconCell.v1()};
    }
}
