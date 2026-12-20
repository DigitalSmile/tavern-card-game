package io.github.digitalsmile.tavern.roster.calibration;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.store.RosterFiles;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;

/// What the calibration measured (game-flow 2.5, ADR 0107): each Character's Elo on game-flow's scale,
/// each Predefined deck's strength under a neutral Profile, and each card's rating within its deck. The
/// game reads it from `calibration.json` (in the resources or the directory of [RosterFiles]), written by
/// `:sim:calibrate all`.
///
/// @param elo         each Character's Elo, by id
/// @param decks       each deck's strength rating (1500 the average deck), by id
/// @param cards       each deck's cards' ratings, by deck id and card id
/// @param matches     the games each pair of Characters played
/// @param deckMatches the games each pair of decks played
public record Calibration(Map<String, Integer> elo, Map<String, Integer> decks, Map<String, Map<Integer, Double>> cards,
                          int matches, int deckMatches) {

    private static final String FILE = "calibration.json";

    public Calibration {
        elo = Map.copyOf(elo);
        decks = Map.copyOf(decks);
        var copy = new HashMap<String, Map<Integer, Double>>();
        cards.forEach((deck, ratings) -> copy.put(deck, Map.copyOf(ratings)));
        cards = Map.copyOf(copy);
    }

    /// The game's calibration, read once.
    ///
    /// @throws JsonException when the file is missing or broken
    public static Calibration standard() {
        return Standard.CALIBRATION;
    }

    private static final class Standard {
        static final Calibration CALIBRATION = read(resource());
    }

    /// The calibration in `json`.
    ///
    /// @throws JsonException when it is not one
    public static Calibration read(JsonValue json) {
        var root = json.asObject();
        try {
            var elo = new HashMap<String, Integer>();
            root.object("characters").members().forEach((id, entry) -> elo.put(id, entry.asObject().integer("elo")));
            var decks = new HashMap<String, Integer>();
            root.object("decks").members().forEach((id, rating) -> decks.put(id, Integer.parseInt(rating.asText())));
            var cards = new HashMap<String, Map<Integer, Double>>();
            root.object("cards").members().forEach((deck, ratings) -> cards.put(deck, ratings(ratings.asObject())));
            return new Calibration(elo, decks, cards, root.integer("matches"), root.integer("deck-matches"));
        } catch (IllegalArgumentException e) {
            throw new JsonException("not a calibration: " + e.getMessage(), e);
        }
    }

    /// The calibrated Elo of the Character `id`, if it was measured.
    public OptionalInt elo(String id) {
        var value = elo.get(id);
        return value == null ? OptionalInt.empty() : OptionalInt.of(value);
    }

    /// The Elo a Match against `character` counts against (game-flow 4.1, ADR 0165): its calibrated Elo,
    /// or its Tier's band middle when the calibration has not measured it.
    public int eloOf(CharacterProfile character) {
        return elo(character.id()).orElse(character.tier().placeholderElo());
    }

    /// The strength of the deck `id`, if it was measured.
    public OptionalInt deck(String id) {
        var value = decks.get(id);
        return value == null ? OptionalInt.empty() : OptionalInt.of(value);
    }

    /// The ratings of the deck `id`'s cards; none when it was not measured.
    public Map<Integer, Double> cards(String id) {
        return cards.getOrDefault(id, Map.of());
    }

    private static Map<Integer, Double> ratings(JsonObject ratings) {
        var byCard = new HashMap<Integer, Double>();
        ratings.members().forEach((card, rating) -> byCard.put(Integer.parseInt(card), Double.parseDouble(rating.asText())));
        return byCard;
    }

    private static JsonValue resource() {
        return RosterFiles.read(FILE);
    }
}
