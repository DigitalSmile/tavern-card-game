package io.github.digitalsmile.tavern.render.sign;

/// The shapes the board's signs are made of (ADR 0056; [SignMesh]).
public enum SignShape {
    /// The turn coin: a disc, its top one side's colour, its bottom the other's, its rim a third.
    COIN,
    /// The flat glow ring around the coin on the near side's turn.
    RING,
    /// A score medallion: a rounded plate; also its trim, a size larger under it.
    PLATE,
    /// A row's tile at the end of the row: an octagon.
    TILE,
    /// The diamond on a pile that carries its count.
    DIAMOND,
    /// A round's crown: spikes, a band and a gem.
    CROWN,
    /// A picture standing on the table, turned to the camera: a crown painted with depth (ADR 0119).
    SPRITE
}
