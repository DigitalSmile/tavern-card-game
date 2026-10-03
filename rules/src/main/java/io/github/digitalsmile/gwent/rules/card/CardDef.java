package io.github.digitalsmile.gwent.rules.card;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/// Static data of one card (plan section 4.2: CardDef vs. CardInstance).
///
/// Strings (name, ability text) are not part of the definition; they are looked up by `id`
/// in the localized string tables so that rules stay locale-free.
///
/// @param id          gwent.one card id
/// @param faction     owning faction
/// @param type        card type
/// @param color       bronze, gold or leader
/// @param rarity      collection rarity
/// @param power       base power, 0 for non-units
/// @param armor       base armor
/// @param provision   provision cost; for leader abilities the provision bonus of the deck
/// @param categories  category keys in English, e.g. `Witcher`, `Soldier`
/// @param keywords    keyword keys from the ability markup, e.g. `deploy`, `order`
/// @param artId       picture id of the asset dump
/// @param premium     whether a premium video exists
/// @param implemented coverage gate (plan section 5): only implemented cards reach decks
public record CardDef(
        int id,
        Faction faction,
        CardType type,
        CardColor color,
        Rarity rarity,
        int power,
        int armor,
        int provision,
        List<String> categories,
        Set<String> keywords,
        int artId,
        boolean premium,
        boolean implemented) {

    public CardDef {
        Objects.requireNonNull(faction, "faction");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(rarity, "rarity");
        if (power < 0 || armor < 0 || provision < 0) {
            throw new IllegalArgumentException("negative stat on card " + id);
        }
        categories = List.copyOf(categories);
        keywords = Set.copyOf(keywords);
    }

    public CardDef withImplemented(boolean value) {
        return new CardDef(id, faction, type, color, rarity, power, armor, provision,
                categories, keywords, artId, premium, value);
    }
}
