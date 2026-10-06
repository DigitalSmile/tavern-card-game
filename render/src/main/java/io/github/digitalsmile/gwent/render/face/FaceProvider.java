package io.github.digitalsmile.gwent.render.face;

import java.util.Optional;

/// Where the faces the scene asks for come from (ADR 0049). A card's look names its face and back by
/// an opaque key; the renderer asks for the keys it has no layer for, on the UI thread, every frame,
/// so an answer must never block.
@FunctionalInterface
public interface FaceProvider {

    /// No faces: every card keeps the procedural face.
    FaceProvider NONE = _ -> Optional.empty();

    /// The face of `key` when it is ready, handed over once; empty while it is being made (making it
    /// if nobody has asked yet) or when there is none.
    Optional<FaceImage> take(long key);
}
