package io.github.digitalsmile.gwent.app.demo;

import io.github.digitalsmile.gwent.rules.card.CardDef;

import java.util.Objects;

/// What the overlay says about a scene card: its name and definition. The scene knows only the key.
public record CardLabel(int key, String name, CardDef def) {

    public CardLabel {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(def, "def");
    }

    /// `Name (power)` for units, the name alone otherwise.
    public String describe() {
        return def.type().isBoardCard() && def.power() > 0 ? name + " (" + def.power() + ")" : name;
    }
}
