package io.github.digitalsmile.gwent.cards.script;

import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.card.Rarity;
import io.github.digitalsmile.gwent.rules.script.CardScript;

import java.util.Objects;

/// A card's script together with a reference definition of its stats (dump 14.4.0).
///
/// The reference lets demos, the fuzzing batch and tests build decks without the dump. A real
/// match takes its definitions from `cards.json`; only the script comes from here. Categories
/// and keywords come from [ReferenceTags].
///
/// @param reference stats as in the dump: faction, type, color, power, armor, provision
/// @param label     English name for logs, the console and tests; the game shows the localized
///                  name from the string tables
/// @param script    the ability
public record ScriptedCard(CardDef reference, String label, CardScript script) {

    public ScriptedCard {
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(script, "script");
    }

    public int id() {
        return reference.id();
    }

    public static ScriptedCard unit(int id, String label, Faction faction, CardColor color, int power, int armor,
                                    int provision, CardScript.Builder script) {
        return new ScriptedCard(def(id, faction, CardType.UNIT, color, power, armor, provision), label, script.build());
    }

    public static ScriptedCard special(int id, String label, Faction faction, CardColor color, int provision,
                                       CardScript.Builder script) {
        return new ScriptedCard(def(id, faction, CardType.SPECIAL, color, 0, 0, provision), label, script.build());
    }

    /// An artifact: placed on a row like a unit, but it has no power and doesn't score.
    public static ScriptedCard artifact(int id, String label, Faction faction, CardColor color, int provision,
                                        CardScript.Builder script) {
        return new ScriptedCard(def(id, faction, CardType.ARTIFACT, color, 0, 0, provision), label, script.build());
    }

    /// A leader ability; `provision` is the bonus it adds to the deck's provision limit.
    public static ScriptedCard leader(int id, String label, Faction faction, int provision, CardScript.Builder script) {
        return new ScriptedCard(def(id, faction, CardType.LEADER_ABILITY, CardColor.LEADER, 0, 0, provision), label,
                script.build());
    }

    public static ScriptedCard stratagem(int id, String label, Faction faction, CardScript.Builder script) {
        return new ScriptedCard(def(id, faction, CardType.STRATAGEM, CardColor.GOLD, 0, 0, 0), label, script.build());
    }

    private static CardDef def(int id, Faction faction, CardType type, CardColor color, int power, int armor,
                               int provision) {
        var rarity = color == CardColor.BRONZE ? Rarity.COMMON : Rarity.LEGENDARY;
        var tags = ReferenceTags.of(id);
        return new CardDef(id, faction, type, color, rarity, power, armor, provision, tags.categories(), tags.keywords(),
                0, false, true);
    }
}
