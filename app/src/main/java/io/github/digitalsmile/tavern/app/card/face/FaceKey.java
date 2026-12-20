package io.github.digitalsmile.tavern.app.card.face;

import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.Objects;

/// What a composed layer of the face array shows, as the opaque key a card's look carries to the
/// renderer (ADR 0049, ADR 0053): a card's front (its id, in a style), a premium card's overlay (the
/// front without its art, which its video plays under; ADR 0072), a faction's back (in a style),
/// or one of the number sheet's three layers. Faces carry no text, so no language. [#code] packs it
/// into a `long` that is never 0, `CardLook.NO_FACE`.
///
/// @param kind  what it shows
/// @param id    the card id of a front; the faction's ordinal of a back; 0 for a sheet
/// @param style how it is drawn
public record FaceKey(Kind kind, int id, CardStyle style) {

    /// What a layer shows.
    public enum Kind {
        FRONT,
        BACK,
        /// the card database's power digits, 0 to 20.
        POWER_DIGITS,
        /// the card database's armor digits, 0 to 20.
        ARMOR_DIGITS,
        /// The armor's shield icon.
        ARMOR_ICON,
        /// The digits the board's signs write their counts in (ADR 0056).
        SCORE_DIGITS,
        /// A premium card's front without its art (ADR 0072).
        OVERLAY
    }

    private static final long MARK = 1L << 62;

    public FaceKey {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(style, "style");
        if (id < 0) {
            throw new IllegalArgumentException("a face of id " + id);
        }
    }

    public static FaceKey front(int cardId, CardStyle style) {
        return new FaceKey(Kind.FRONT, cardId, style);
    }

    /// The overlay a premium card's video plays under: its artwork front without the art.
    public static FaceKey overlay(int cardId) {
        return new FaceKey(Kind.OVERLAY, cardId, CardStyle.ARTWORK);
    }

    public static FaceKey back(Faction faction, CardStyle style) {
        return new FaceKey(Kind.BACK, faction.ordinal(), style);
    }

    /// The power layer of the number sheet.
    public static FaceKey powerDigits() {
        return new FaceKey(Kind.POWER_DIGITS, 0, CardStyle.ARTWORK);
    }

    /// The armor layer of the number sheet.
    public static FaceKey armorDigits() {
        return new FaceKey(Kind.ARMOR_DIGITS, 0, CardStyle.ARTWORK);
    }

    /// The icon layer of the number sheet.
    public static FaceKey armorIcon() {
        return new FaceKey(Kind.ARMOR_ICON, 0, CardStyle.ARTWORK);
    }

    /// The digit sheet of the board's signs.
    public static FaceKey scoreDigits() {
        return new FaceKey(Kind.SCORE_DIGITS, 0, CardStyle.ARTWORK);
    }

    /// The key as a look carries it.
    public long code() {
        return MARK | (long) kind.ordinal() << 48 | (long) style.ordinal() << 44 | (id & 0xFFFF_FFFFL);
    }

    /// The key a look carries back to what it names.
    ///
    /// @throws IllegalArgumentException for a number no key packs into
    public static FaceKey of(long code) {
        int kind = (int) (code >>> 48 & 0xF);
        int style = (int) (code >>> 44 & 0xF);
        if ((code & MARK) == 0 || kind >= Kind.values().length || style >= CardStyle.values().length
                || (code >>> 32 & 0xFFF) != 0) {
            throw new IllegalArgumentException("not a face key: " + Long.toHexString(code));
        }
        return new FaceKey(Kind.values()[kind], (int) (code & 0xFFFF_FFFFL), CardStyle.values()[style]);
    }

    /// The faction of a back.
    public Faction faction() {
        if (kind != Kind.BACK) {
            throw new IllegalStateException(kind + " has no faction");
        }
        return Faction.values()[id];
    }
}
