package io.github.digitalsmile.tavern.app.premium;

/// A card's board video as the opaque key its look carries to the renderer (ADR 0072): the card id
/// under a mark of its own, never 0 (`CardPremium.NO_VIDEO`) and never a face key.
public final class VideoKey {

    private static final long MARK = 0x2000_0000_0000_0000L;

    private VideoKey() {
    }

    /// The key of `cardId`'s board video.
    public static long board(int cardId) {
        if (cardId < 0) {
            throw new IllegalArgumentException("a video of card " + cardId);
        }
        return MARK | cardId;
    }

    /// The card a key names.
    ///
    /// @throws IllegalArgumentException for a number no key packs into
    public static int cardId(long key) {
        if ((key & ~0xFFFF_FFFFL) != MARK) {
            throw new IllegalArgumentException("not a video key: " + Long.toHexString(key));
        }
        return (int) key;
    }
}
