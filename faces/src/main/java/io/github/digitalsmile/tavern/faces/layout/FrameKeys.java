package io.github.digitalsmile.tavern.faces.layout;

import io.github.digitalsmile.tavern.rules.card.CardType;

import java.util.Locale;

/// The frame set's card space and how its sprite keys are spelled (ADR 0040): the baker writes
/// them, the game's face composer (ADR 0049) reads them.
public final class FrameKeys {

    /// the card database's card space: the size of the "maximum" layers and of the art.
    public static final int CARD_WIDTH = 992;
    public static final int CARD_HEIGHT = 1424;

    private FrameKeys() {
    }

    /// The key part of an enum constant: its name in lower case (`northern_realms`).
    public static String key(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    /// The key of a type's trinket (the leader ability's crown is `trinket.leader`).
    public static String trinketKey(CardType type) {
        return type == CardType.LEADER_ABILITY ? "leader" : key(type);
    }
}
