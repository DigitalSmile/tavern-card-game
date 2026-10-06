package io.github.digitalsmile.gwent.app.card.face;

import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.Objects;

/// What a composed face shows, as the opaque key a card's look carries to the renderer (ADR 0049):
/// a card's front (its id, in a style and a language, since the name is on it) or a faction's back
/// (in a style). [#code] packs it into a `long` that is never 0, `CardLook.NO_FACE`.
///
/// @param side  front or back
/// @param id    the card id of a front; the faction's ordinal of a back
/// @param style how it is drawn
/// @param language the name's language; [Language#ENGLISH] for a back, which has no text
public record FaceKey(Side side, int id, CardStyle style, Language language) {

    /// Which side of a card.
    public enum Side {
        FRONT,
        BACK
    }

    private static final long MARK = 1L << 62;

    public FaceKey {
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(style, "style");
        Objects.requireNonNull(language, "language");
        if (id < 0) {
            throw new IllegalArgumentException("a face of id " + id);
        }
    }

    public static FaceKey front(int cardId, CardStyle style, Language language) {
        return new FaceKey(Side.FRONT, cardId, style, language);
    }

    public static FaceKey back(Faction faction, CardStyle style) {
        return new FaceKey(Side.BACK, faction.ordinal(), style, Language.ENGLISH);
    }

    /// The key as a look carries it.
    public long code() {
        return MARK | (long) side.ordinal() << 48 | (long) style.ordinal() << 44 | (long) language.ordinal() << 40
                | (id & 0xFFFF_FFFFL);
    }

    /// The key a look carries back to what it names.
    ///
    /// @throws IllegalArgumentException for a number no key packs into
    public static FaceKey of(long code) {
        if ((code & MARK) == 0) {
            throw new IllegalArgumentException("not a face key: " + Long.toHexString(code));
        }
        int side = (int) (code >>> 48 & 0xF);
        int style = (int) (code >>> 44 & 0xF);
        int language = (int) (code >>> 40 & 0xF);
        if (side >= Side.values().length || style >= CardStyle.values().length || language >= Language.values().length) {
            throw new IllegalArgumentException("not a face key: " + Long.toHexString(code));
        }
        return new FaceKey(Side.values()[side], (int) (code & 0xFFFF_FFFFL), CardStyle.values()[style],
                Language.values()[language]);
    }

    /// The faction of a back.
    public Faction faction() {
        if (side != Side.BACK) {
            throw new IllegalStateException("a front has no faction of its own");
        }
        return Faction.values()[id];
    }
}
