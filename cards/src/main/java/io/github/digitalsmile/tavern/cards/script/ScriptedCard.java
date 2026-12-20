package io.github.digitalsmile.tavern.cards.script;

import io.github.digitalsmile.tavern.rules.script.CardScript;

import java.util.Objects;

/// A card's ability script, keyed by card id. Everything else about the card (faction, type,
/// color, power, armor, provision, categories, keywords, name) comes from the dump at runtime
/// ([io.github.digitalsmile.tavern.cards.data.CardData], ADR 0017).
///
/// @param id     card id of the dump
/// @param script the ability
public record ScriptedCard(int id, CardScript script) {

    public ScriptedCard {
        Objects.requireNonNull(script, "script");
    }

    public static ScriptedCard card(int id, CardScript.Builder script) {
        return new ScriptedCard(id, script.build());
    }
}
