package io.github.digitalsmile.gwent.tools.cardimport;

import io.github.digitalsmile.gwent.json.JsonArray;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.rules.card.CardDef;

import java.util.List;

/// A card as card-import writes it: the rules definition plus import-only metadata.
///
/// @param set        expansion name from the dump
/// @param token      `NonOwnable`: created by other cards, never collected or deck-built
/// @param hasAbility whether the card has any ability text (no card of the 14.x dump is vanilla)
/// @param audioId    voice set id of the dump
/// @param related    cards this card creates or refers to
public record ImportedCard(CardDef def, String set, boolean token, boolean hasAbility, int audioId, List<Integer> related) {

    public ImportedCard {
        related = List.copyOf(related);
    }

    public JsonObject toJson() {
        return JsonObject.builder()
                .put("id", def.id())
                .put("faction", def.faction().name())
                .put("type", def.type().name())
                .put("color", def.color().name())
                .put("rarity", def.rarity().name())
                .put("power", def.power())
                .put("armor", def.armor())
                .put("provision", def.provision())
                .put("categories", JsonArray.ofStrings(def.categories()))
                .put("keywords", JsonArray.ofStrings(def.keywords().stream().sorted().toList()))
                .put("artId", def.artId())
                .put("audioId", audioId)
                .put("premium", def.premium())
                .put("set", set)
                .put("token", token)
                .put("hasAbility", hasAbility)
                .put("related", JsonArray.ofLongs(related))
                .build();
    }
}
