package io.github.digitalsmile.gwent.cards.script;

import io.github.digitalsmile.gwent.cards.script.neutral.NeutralCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralKeywordCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralStarterCards;
import io.github.digitalsmile.gwent.cards.script.neutral.NeutralUtilityCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStandardCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardStarterCards;
import io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardUtilityCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStandardCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards;
import io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/// Every scripted card, by card id (plan section 5: "registered by card id"). The engine reads
/// it as [CardScripts]; the card pool's coverage gate reads it as [AbilityScripts].
public final class ScriptRegistry implements CardScripts, AbilityScripts {

    private final SequencedMap<Integer, ScriptedCard> cards;
    private final Map<Integer, CardScript> scripts;
    private final Set<Zone> reactionZones;

    private ScriptRegistry(SequencedMap<Integer, ScriptedCard> cards) {
        this.cards = cards;
        var byId = new LinkedHashMap<Integer, CardScript>();
        cards.forEach((id, card) -> byId.put(id, card.script()));
        this.scripts = Collections.unmodifiableMap(byId);
        this.reactionZones = CardScripts.reactionZones(scripts.values());
    }

    /// The scripts shipped with the game: Neutral, Northern Realms and Nilfgaard so far.
    public static ScriptRegistry standard() {
        return of(Stream.of(NeutralCards.all(), NorthernRealmsCards.all(), NilfgaardCards.all(),
                        NeutralKeywordCards.all(), NorthernRealmsKeywordCards.all(), NilfgaardKeywordCards.all(),
                        NeutralStandardCards.all(), NorthernRealmsStandardCards.all(), NilfgaardStandardCards.all(),
                        NeutralUtilityCards.all(), NorthernRealmsUtilityCards.all(), NilfgaardUtilityCards.all(),
                        NeutralStarterCards.all(), NorthernRealmsStarterCards.all(), NilfgaardStarterCards.all())
                .flatMap(List::stream).toList());
    }

    /// @throws IllegalArgumentException if two scripts share a card id
    public static ScriptRegistry of(Collection<ScriptedCard> cards) {
        var byId = new LinkedHashMap<Integer, ScriptedCard>();
        for (var card : cards) {
            if (byId.putIfAbsent(card.id(), card) != null) {
                throw new IllegalArgumentException("two scripts for card " + card.id());
            }
        }
        return new ScriptRegistry(byId);
    }

    @Override
    public Map<Integer, CardScript> byCardId() {
        return scripts;
    }

    @Override
    public Set<Zone> reactionZones() {
        return reactionZones;
    }

    @Override
    public boolean covers(int cardId) {
        return cards.containsKey(cardId);
    }

    /// Scripted cards in registration order.
    public List<ScriptedCard> cards() {
        return List.copyOf(cards.values());
    }

    /// Reference definitions of every scripted card, for demos and tests without the dump. Create
    /// effects may offer the scripted units and specials that are not tokens.
    public CardCatalog referenceCatalog() {
        var defs = cards.values().stream().map(ScriptedCard::reference).toList();
        return CardCatalog.of(defs, defs.stream()
                .filter(def -> CardCatalog.canBeCreated(def) && !ReferenceTags.token(def.id())).toList());
    }

    /// English label of a scripted card, if it has a script.
    public Optional<String> label(int cardId) {
        return Optional.ofNullable(cards.get(cardId)).map(ScriptedCard::label);
    }

    /// Differences between the reference definitions and `pool` (the real `cards.json`): stats,
    /// color, type, faction, categories and keywords, one line per card. Empty when they agree,
    /// which is what the dump-based scripts promise (dump 14.4.0 is the source of truth).
    public List<String> referenceMismatches(CardCatalog pool) {
        var mismatches = new ArrayList<String>();
        for (var card : cards.values()) {
            var ref = card.reference();
            var real = pool.find(ref.id());
            if (real.isEmpty()) {
                mismatches.add(ref.id() + " " + card.label() + ": missing from the pool");
                continue;
            }
            var def = real.get();
            var diffs = new ArrayList<String>();
            compare(diffs, "faction", ref.faction(), def.faction());
            compare(diffs, "type", ref.type(), def.type());
            compare(diffs, "color", ref.color(), def.color());
            compare(diffs, "power", ref.power(), def.power());
            compare(diffs, "armor", ref.armor(), def.armor());
            compare(diffs, "provision", ref.provision(), def.provision());
            compare(diffs, "categories", ref.categories(), def.categories());
            compare(diffs, "keywords", new TreeSet<>(ref.keywords()), new TreeSet<>(def.keywords()));
            if (!diffs.isEmpty()) {
                mismatches.add(ref.id() + " " + card.label() + ": " + String.join(", ", diffs));
            }
        }
        return mismatches;
    }

    private static void compare(List<String> diffs, String name, Object reference, Object pool) {
        if (!reference.equals(pool)) {
            diffs.add(name + " " + reference + " (pool " + pool + ")");
        }
    }

    /// Reference definition of one scripted card.
    public CardDef reference(int cardId) {
        var card = cards.get(cardId);
        if (card == null) {
            throw new IllegalArgumentException("no script for card " + cardId);
        }
        return card.reference();
    }
}
