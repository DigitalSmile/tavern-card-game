package io.github.digitalsmile.gwent.roster.character;

import io.github.digitalsmile.gwent.json.JsonException;
import io.github.digitalsmile.gwent.json.JsonValue;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/// Game-flow's roster (section 6, ADR 0099): the Characters of the released factions, in the order
/// the game shows them, each faction's from the lowest Tier up. Read from this module's resources:
/// the index `character/roster.json` and one file per Character ([CharacterFile]), whose decks come
/// from the [DeckPool].
public final class Roster {

    private static final String INDEX = "character/roster.json";

    private final Map<String, CharacterProfile> characters;

    private Roster(List<CharacterProfile> characters) {
        var byId = new LinkedHashMap<String, CharacterProfile>();
        for (var character : characters) {
            if (byId.put(character.id(), character) != null) {
                throw new IllegalArgumentException("two Characters " + character.id());
            }
        }
        this.characters = byId;
    }

    /// The roster of the game's resources, read once.
    ///
    /// @throws JsonException when a file is missing or not a Character
    public static Roster standard() {
        return Standard.ROSTER;
    }

    /// Reads the game's resources: the index and every Character file, against `decks`.
    static Roster read(DeckPool decks) {
        var index = resource(INDEX).asObject().array("characters").map(JsonValue::asText);
        var characters = new ArrayList<CharacterProfile>();
        for (var id : index) {
            var character = CharacterFile.read(resource("character/" + id + ".json"), decks);
            if (!character.id().equals(id)) {
                throw new JsonException("character/" + id + ".json holds " + character.id());
            }
            characters.add(character);
        }
        return new Roster(characters);
    }

    /// The roster read on first use.
    private static final class Standard {
        static final Roster ROSTER = read(DeckPool.standard());
    }

    /// A roster of `characters`, in their order.
    public static Roster of(List<CharacterProfile> characters) {
        return new Roster(characters);
    }

    /// Every Character, in the game's order.
    public List<CharacterProfile> all() {
        return List.copyOf(characters.values());
    }

    public Optional<CharacterProfile> find(String id) {
        return Optional.ofNullable(characters.get(id));
    }

    /// The Characters who play `faction`.
    public List<CharacterProfile> of(Faction faction) {
        return characters.values().stream().filter(character -> character.faction() == faction).toList();
    }

    /// The factions Characters play, in the game's order.
    public List<Faction> factions() {
        return characters.values().stream().map(CharacterProfile::faction).distinct().toList();
    }

    private static JsonValue resource(String name) {
        try (var in = Roster.class.getResourceAsStream("/io/github/digitalsmile/gwent/roster/" + name)) {
            if (in == null) {
                throw new JsonException("no resource " + name);
            }
            return JsonReader.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
