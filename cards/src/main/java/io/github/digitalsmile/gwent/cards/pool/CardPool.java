package io.github.digitalsmile.gwent.cards.pool;

import io.github.digitalsmile.gwent.cards.script.AbilityScripts;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.card.Rarity;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.stream.Stream;

/// All cards known to the game (the card pool), loaded from `cards.json` written by
/// `gwent-tools card-import`. Implements the rules' [CardCatalog] so replays and saved decks resolve
/// against real card data.
///
/// The `implemented` flag is decided here, not by the importer: a card is implemented when its
/// ability is scripted, or when it is a unit without any ability text (a plain body).
public final class CardPool implements CardCatalog {

    public static final int SCHEMA = 1;

    private final String dumpVersion;
    private final SequencedMap<Integer, PoolEntry> entries;
    private final List<CardDef> creatable;

    private CardPool(String dumpVersion, SequencedMap<Integer, PoolEntry> entries) {
        this.dumpVersion = dumpVersion;
        this.entries = Collections.unmodifiableSequencedMap(entries);
        this.creatable = entries.values().stream().filter(PoolEntry::collectible).map(PoolEntry::def)
                .filter(CardCatalog::canBeCreated).toList();
    }

    public static CardPool load(Path cardsJson, AbilityScripts scripts) throws IOException {
        return parse(JsonReader.read(cardsJson).asObject(), scripts);
    }

    public static CardPool parse(JsonObject document, AbilityScripts scripts) {
        var schema = document.integer("schema");
        if (schema != SCHEMA) {
            throw new IllegalArgumentException("cards.json schema " + schema + " is not supported (expected " + SCHEMA
                    + "); run card-import again");
        }
        var entries = new LinkedHashMap<Integer, PoolEntry>();
        for (var value : document.array("cards").values()) {
            var entry = entry(value.asObject(), scripts);
            if (entries.putIfAbsent(entry.def().id(), entry) != null) {
                throw new IllegalArgumentException("duplicate card id " + entry.def().id());
            }
        }
        return new CardPool(document.string("dumpVersion", ""), entries);
    }

    /// Builds a catalog from definitions directly, e.g. synthetic cards in tests and demos.
    public static CardPool of(Collection<PoolEntry> entries) {
        var map = new LinkedHashMap<Integer, PoolEntry>();
        entries.forEach(e -> map.put(e.def().id(), e));
        return new CardPool("", map);
    }

    private static PoolEntry entry(JsonObject json, AbilityScripts scripts) {
        var id = json.integer("id");
        var type = CardType.valueOf(json.string("type"));
        var hasAbility = json.bool("hasAbility", true);
        var implemented = scripts.covers(id) || (type == CardType.UNIT && !hasAbility);
        var def = new CardDef(
                id,
                Faction.valueOf(json.string("faction")),
                type,
                CardColor.valueOf(json.string("color")),
                Rarity.valueOf(json.string("rarity")),
                json.integer("power"),
                json.integer("armor"),
                json.integer("provision"),
                strings(json, "categories"),
                new LinkedHashSet<>(strings(json, "keywords")),
                json.integer("artId"),
                json.bool("premium", false),
                implemented);
        return new PoolEntry(
                def,
                json.string("set", ""),
                json.bool("token", false),
                hasAbility,
                json.find("audioId").map(JsonValue::asInt).orElse(0),
                json.find("related").map(v -> v.asArray().map(JsonValue::asInt)).orElse(List.of()));
    }

    private static List<String> strings(JsonObject json, String key) {
        return json.find(key).map(v -> v.asArray().map(JsonValue::asText)).orElse(List.of());
    }

    public String dumpVersion() {
        return dumpVersion;
    }

    public int size() {
        return entries.size();
    }

    public Optional<PoolEntry> entry(int cardId) {
        return Optional.ofNullable(entries.get(cardId));
    }

    @Override
    public Optional<CardDef> find(int cardId) {
        return entry(cardId).map(PoolEntry::def);
    }

    public Stream<PoolEntry> entries() {
        return entries.values().stream();
    }

    /// Collectible units and specials, in pool order: what Create effects may offer.
    @Override
    public List<CardDef> creatable() {
        return creatable;
    }

    /// Cards that may be used in decks, rewards and the builder.
    public Stream<PoolEntry> collectible() {
        return entries().filter(PoolEntry::collectible);
    }
}
