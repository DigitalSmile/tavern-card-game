package io.github.digitalsmile.tavern.render.card;

/// A premium card's moving art (ADR 0072), by opaque keys: the composed overlay its video plays
/// under (the frame without the art), and the video itself. The renderer asks a
/// [io.github.digitalsmile.tavern.render.face.FaceProvider] for the overlay and a
/// [io.github.digitalsmile.tavern.render.video.VideoProvider] for the video's pictures.
///
/// @param overlay the key of the composed face without its art, [CardLook#NO_FACE] for none
/// @param video   the key of the video, [#NO_VIDEO] for none
public record CardPremium(long overlay, long video) {

    /// No video.
    public static final long NO_VIDEO = 0;
    /// A card without moving art.
    public static final CardPremium NONE = new CardPremium(CardLook.NO_FACE, NO_VIDEO);

    public CardPremium {
        if ((overlay == CardLook.NO_FACE) != (video == NO_VIDEO)) {
            throw new IllegalArgumentException("a video needs its overlay and an overlay its video: "
                    + overlay + ", " + video);
        }
    }

    /// Whether the card has moving art.
    public boolean present() {
        return video != NO_VIDEO;
    }
}
