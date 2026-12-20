package io.github.digitalsmile.tavern.render.board.art;

import java.util.Arrays;
import java.util.Optional;

/// The table objects' pictures (board-art.md 6, ADR 0119): the faces the board's signs wear. Blue
/// is the near side's, red the far side's. A picture's layer in the signs' texture array is its
/// ordinal.
public enum TablePicture {

    COIN_NEAR("coin-blue"),
    COIN_FAR("coin-red"),
    MELEE_NEAR("row-melee-blue"),
    MELEE_FAR("row-melee-red"),
    RANGED_NEAR("row-ranged-blue"),
    RANGED_FAR("row-ranged-red"),
    /// A row's score tile (ADR 0150): the row tile with its emblem painted out, the count over it.
    SCORE_NEAR("row-score-blue"),
    SCORE_FAR("row-score-red"),
    MEDALLION_NEAR("medallion-blue"),
    MEDALLION_FAR("medallion-red"),
    PILE("pile-diamond"),
    /// The crowns are painted with depth: camera-facing sprites, not faces of a flat mesh.
    CROWN_LIT("crown-lit"),
    CROWN_UNLIT("crown-unlit");

    /// What a sign's face has in place of a layer when it wears no picture.
    public static final int NONE = -1;
    /// The size every picture is brought to: one layer of the array.
    public static final int SIZE = 512;

    private final String key;

    TablePicture(String key) {
        this.key = key;
    }

    /// The picture's key in the art manifest (`table[].key`).
    public String key() {
        return key;
    }

    /// The layer of this picture in the signs' array.
    public int layer() {
        return ordinal();
    }

    /// The picture the manifest names `key`.
    public static Optional<TablePicture> of(String key) {
        return Arrays.stream(values()).filter(picture -> picture.key.equals(key)).findFirst();
    }
}
