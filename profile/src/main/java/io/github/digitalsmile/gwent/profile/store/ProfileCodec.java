package io.github.digitalsmile.gwent.profile.store;

import io.github.digitalsmile.gwent.json.JsonArray;
import io.github.digitalsmile.gwent.json.JsonException;
import io.github.digitalsmile.gwent.json.JsonObject;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.collection.CardCollection;
import io.github.digitalsmile.gwent.profile.deck.SavedDeck;
import io.github.digitalsmile.gwent.profile.deck.SavedDecks;
import io.github.digitalsmile.gwent.profile.record.Record;
import io.github.digitalsmile.gwent.profile.save.SavedGame;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.replay.DeckList;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Optional;
import java.util.TreeMap;

/// The profile file's format (ADR 0075), schema 2 (ADR 0100: the `record`, [RecordCodec]); schema 1
/// had no Record and reads with an empty one:
///
/// ```json
/// {
///   "schema": 2,
///   "starter": "northern-realms",           (absent for a profile that began empty, ADR 0096)
///   "collection": [{"card": 122101, "copies": 2}],
///   "decks": {"selected": 0, "list": [{"name": "Siege Engineers", "leader": 202181, "stratagem": 202140, "cards": [122101]}]},
///   "freePlay": {"selected": 0, "list": []},
///   "record": {"ladders": {"modes": {}, "classic": {}, "ratings": {}}, "dossiers": {}},
///   "save": {...}                           (an unfinished Random game, ADR 0102: [SaveCodec])
/// }
/// ```
///
/// Cards are kept by id only; their values come from the dump when the profile is used.
public final class ProfileCodec {

    /// The schema this game writes, and the newest it reads.
    public static final int SCHEMA = 2;

    private ProfileCodec() {
    }

    public static JsonValue write(Profile profile) {
        var collection = new ArrayList<JsonValue>();
        profile.collection().copies().forEach((card, copies) ->
                collection.add(JsonObject.builder().put("card", card).put("copies", copies).build()));
        var root = JsonObject.builder().put("schema", SCHEMA);
        profile.starter().ifPresent(starter -> root.put("starter", word(starter)));
        root.put("collection", new JsonArray(collection))
                .put("decks", decks(profile.decks()))
                .put("freePlay", decks(profile.freePlay()))
                .put("record", RecordCodec.write(profile.record()));
        profile.save().ifPresent(save -> root.put("save", SaveCodec.write(save)));
        return root.build();
    }

    /// The profile in `json`.
    ///
    /// @throws JsonException when it is not a profile of a schema up to [#SCHEMA]
    public static Profile read(JsonValue json) {
        var root = json.asObject();
        int schema = root.integer("schema");
        if (schema < 1 || schema > SCHEMA) {
            throw new JsonException("profile schema " + schema + ", this game reads up to " + SCHEMA);
        }
        var copies = new TreeMap<Integer, Integer>();
        for (var entry : root.array("collection").values()) {
            var object = entry.asObject();
            if (copies.put(object.integer("card"), object.integer("copies")) != null) {
                throw new JsonException("card " + object.integer("card") + " listed twice in the collection");
            }
        }
        try {
            var starter = root.has("starter") ? Optional.of(faction(root.string("starter"))) : Optional.<Faction>empty();
            var record = schema >= 2 ? RecordCodec.read(root.object("record")) : Record.EMPTY;
            var save = root.has("save") ? Optional.of(SaveCodec.read(root.object("save"))) : Optional.<SavedGame>empty();
            return new Profile(starter, CardCollection.of(copies), decks(root.object("decks")),
                    decks(root.object("freePlay")), record, save);
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            throw new JsonException("not a profile: " + e.getMessage(), e);
        }
    }

    private static JsonObject decks(SavedDecks decks) {
        var list = new ArrayList<JsonValue>();
        for (var deck : decks.decks()) {
            var cards = deck.list();
            list.add(JsonObject.builder()
                    .put("name", deck.name())
                    .put("leader", cards.leaderId())
                    .put("stratagem", cards.stratagemId())
                    .put("cards", JsonArray.ofLongs(cards.cardIds()))
                    .build());
        }
        return JsonObject.builder().put("selected", decks.selected()).put("list", new JsonArray(list)).build();
    }

    private static SavedDecks decks(JsonObject json) {
        var decks = json.array("list").map(value -> {
            var deck = value.asObject();
            return new SavedDeck(deck.string("name"), new DeckList(deck.integer("leader"), deck.integer("stratagem"),
                    deck.array("cards").map(JsonValue::asInt)));
        });
        return new SavedDecks(decks, json.integer("selected"));
    }

    /// `NORTHERN_REALMS` → `northern-realms`.
    static String word(Faction faction) {
        return faction.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    static Faction faction(String word) {
        for (var faction : Faction.values()) {
            if (word(faction).equals(word)) {
                return faction;
            }
        }
        throw new JsonException("unknown faction '" + word + "'");
    }
}
