package io.github.digitalsmile.tavern.roster.character;

import java.util.Arrays;

/// The game a Character comes from (game-flow section 6).
public enum Origin {
    /// The Witcher.
    W1("W1"),
    /// The Witcher 2.
    W2("W2"),
    /// The Witcher 3.
    W3("W3"),
    /// Hearts of Stone.
    HEARTS_OF_STONE("HoS"),
    /// Blood and Wine.
    BLOOD_AND_WINE("B&W");

    private final String code;

    Origin(String code) {
        this.code = code;
    }

    /// Game-flow's code: `W3`, `HoS`, `B&W`.
    public String code() {
        return code;
    }

    public static Origin parse(String code) {
        return Arrays.stream(values()).filter(origin -> origin.code.equals(code)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no origin " + code));
    }
}
