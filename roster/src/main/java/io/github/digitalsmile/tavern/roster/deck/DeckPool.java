package io.github.digitalsmile.tavern.roster.deck;

import io.github.digitalsmile.tavern.ai.belief.Archetype;
import io.github.digitalsmile.tavern.ai.belief.Knowledge;
import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.json.JsonValue;
import io.github.digitalsmile.tavern.roster.store.RosterFiles;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.replay.DeckList;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/// Game-flow's deck pool (section 5, ADR 0098): the Predefined decks of the released factions, in the
/// order a picker shows them, each faction's starter first. Read from this module's resources (or the
/// directory of [RosterFiles]): the
/// index `deck/pool.json` and one file per deck ([DeckFile]).
public final class DeckPool {

    private static final String INDEX = "deck/pool.json";

    private final Map<String, PredefinedDeck> decks;

    private DeckPool(List<PredefinedDeck> decks) {
        var byId = new LinkedHashMap<String, PredefinedDeck>();
        for (var deck : decks) {
            if (byId.put(deck.id(), deck) != null) {
                throw new IllegalArgumentException("two decks " + deck.id());
            }
        }
        this.decks = byId;
    }

    /// The pool of the game's resources, read once.
    ///
    /// @throws JsonException when a file is missing or not a deck
    public static DeckPool standard() {
        return Standard.POOL;
    }

    /// Reads the game's resources: the index and every deck file.
    static DeckPool read() {
        var index = resource(INDEX).asObject().array("decks").map(JsonValue::asText);
        var decks = new ArrayList<PredefinedDeck>();
        for (var id : index) {
            var deck = DeckFile.read(resource("deck/" + id + ".json"));
            if (!deck.id().equals(id)) {
                throw new JsonException("deck/" + id + ".json holds " + deck.id());
            }
            decks.add(deck);
        }
        return new DeckPool(decks);
    }

    /// The pool read on first use.
    private static final class Standard {
        static final DeckPool POOL = read();
    }

    /// A pool of `decks`, in their order.
    public static DeckPool of(List<PredefinedDeck> decks) {
        return new DeckPool(decks);
    }

    /// Every deck, in the picker's order.
    public List<PredefinedDeck> all() {
        return List.copyOf(decks.values());
    }

    public Optional<PredefinedDeck> find(String id) {
        return Optional.ofNullable(decks.get(id));
    }

    /// The decks of `faction`, its starter first.
    public List<PredefinedDeck> of(Faction faction) {
        return decks.values().stream().filter(deck -> deck.faction() == faction).toList();
    }

    /// The deck built around the leader ability `leaderId` (ADR 0183): its archetype deck, the starter only when
    /// no archetype deck has that leader. Game-flow 5 gives every leader ability one archetype deck.
    public Optional<PredefinedDeck> archetype(int leaderId) {
        var around = decks.values().stream().filter(deck -> deck.list().leaderId() == leaderId).toList();
        return around.stream().filter(deck -> !deck.starter()).findFirst().or(() -> around.stream().findFirst());
    }

    /// The leader abilities of the pool's decks, in the picker's order.
    public List<Integer> leaders() {
        return decks.values().stream().map(deck -> deck.list().leaderId()).distinct().toList();
    }

    /// The factions with decks, in the picker's order.
    public List<Faction> factions() {
        return decks.values().stream().map(PredefinedDeck::faction).distinct().toList();
    }

    /// The decks a Character knows of (ADR 0104): every deck of the pool with `catalog`'s cards, by faction.
    public Knowledge knowledge(CardCatalog catalog) {
        var byFaction = new EnumMap<Faction, List<Archetype>>(Faction.class);
        for (var deck : decks.values()) {
            archetype(deck.list(), catalog).ifPresent(archetype ->
                    byFaction.computeIfAbsent(deck.faction(), _ -> new ArrayList<>()).add(archetype));
        }
        return Knowledge.of(byFaction);
    }

    /// `list` as a deck a Character knows of; empty when `catalog` lacks one of its cards.
    public static Optional<Archetype> archetype(DeckList list, CardCatalog catalog) {
        try {
            var deck = list.resolve(catalog);
            return Optional.of(new Archetype(deck.leader().faction(), deck.leader().id(), deck.cards()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static JsonValue resource(String name) {
        return RosterFiles.read(name);
    }
}
