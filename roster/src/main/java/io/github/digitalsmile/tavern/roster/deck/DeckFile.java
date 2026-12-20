package io.github.digitalsmile.tavern.roster.deck;

import io.github.digitalsmile.tavern.ai.habit.Habit;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonObject;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.json.Words;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

/// A deck file of the pool (ADR 0098):
///
/// ```json
/// {
///   "id": "nr-siege", "faction": "northern-realms",
///   "name": {"en": "Kaedweni Siege", "ru": "Каэдвенская осада"},
///   "plan": "r1-all-in",
///   "habits": [{"text": "Cooldown engines on one row", "leans": [{"move": "play", "keyword": ["cooldown"], "weight": 0.3}]}],
///   "leader": {"card": 202148, "name": "Stockpile"},
///   "stratagem": {"card": 202140, "name": "Tactical Advantage"},
///   "cards": [{"card": 122301, "copies": 2, "name": "Ballista"}]
/// }
/// ```
///
/// A starter deck names its faction's frozen list instead (`"starter": "northern-realms"`) and has no
/// Plan. The cards' English names are there for the reader; a test checks them against the dump. The
/// Habits are read by [HabitFile].
public final class DeckFile {

    private DeckFile() {
    }

    /// The deck in `json`.
    ///
    /// @throws JsonException when it is not a deck file
    public static PredefinedDeck read(JsonValue json) {
        var root = json.asObject();
        try {
            var id = root.string("id");
            var faction = faction(root.string("faction"));
            var names = new LinkedHashMap<String, String>();
            root.object("name").members().forEach((code, name) -> names.put(code, name.asText()));
            var habits = root.has("habits") ? root.array("habits").map(HabitFile::read) : List.<Habit>of();
            if (root.has("starter")) {
                var starter = StarterDecks.all().stream()
                        .filter(deck -> deck.faction() == faction(root.string("starter"))).findFirst()
                        .orElseThrow(() -> new JsonException("no starter deck of " + root.string("starter")));
                return new PredefinedDeck(id, faction, names, Optional.empty(), habits, starter.list());
            }
            var cards = new ArrayList<Integer>();
            for (var entry : root.array("cards").values()) {
                var card = entry.asObject();
                int copies = card.integer("copies");
                if (copies < 1) {
                    throw new JsonException(id + ": " + copies + " copies of " + card.integer("card"));
                }
                for (int i = 0; i < copies; i++) {
                    cards.add(card.integer("card"));
                }
            }
            var list = new DeckList(card(root, "leader"), card(root, "stratagem"), cards);
            return new PredefinedDeck(id, faction, names, Optional.of(Plan.parse(root.string("plan"))), habits, list);
        } catch (IllegalArgumentException e) {
            throw new JsonException("not a deck file: " + e.getMessage(), e);
        }
    }

    /// `northern-realms` → [Faction#NORTHERN_REALMS].
    static Faction faction(String word) {
        return Words.find(Faction.class, word).orElseThrow(() -> new IllegalArgumentException("no faction " + word));
    }

    private static int card(JsonObject root, String slot) {
        return root.object(slot).integer("card");
    }
}
