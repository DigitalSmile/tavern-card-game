package io.github.digitalsmile.tavern.render.sign;

/// A side of the table as the scene sees it (ADR 0056): the near one, the viewer's, at +z, and the
/// far one.
public enum Side {
    NEAR,
    FAR;

    public Side other() {
        return this == NEAR ? FAR : NEAR;
    }
}
