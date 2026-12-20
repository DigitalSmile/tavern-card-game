package io.github.digitalsmile.tavern.cards.script;

import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.Set;

/// Every scripted card, by card id (plan section 5: "registered by card id"). The engine reads
/// it as [CardScripts]; the card pool's coverage gate reads it as [AbilityScripts]. Card values
/// are not here: they come from the dump at runtime (ADR 0017).
public final class ScriptRegistry implements CardScripts, AbilityScripts {

    private static final Map<Integer, CardScript> INFUSIONS = Infusions.all();

    private final SequencedMap<Integer, ScriptedCard> cards;
    private final SequencedMap<Integer, CardScript> scripts;
    private final Set<Zone> reactionZones;

    private ScriptRegistry(SequencedMap<Integer, ScriptedCard> cards) {
        this.cards = cards;
        var byId = new LinkedHashMap<Integer, CardScript>();
        cards.forEach((id, card) -> byId.put(id, card.script()));
        this.scripts = Collections.unmodifiableSequencedMap(byId);
        this.reactionZones = CardScripts.reactionZones(scripts.values());
    }

    /// The scripts shipped with the game: those of [ScriptSources#ALL], in its order.
    public static ScriptRegistry standard() {
        return of(ScriptSources.ALL.stream().map(source -> source.all().get()).flatMap(List::stream).toList());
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

    /// The infused abilities cards give each other ([Infusions]).
    @Override
    public Map<Integer, CardScript> infusions() {
        return INFUSIONS;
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
}
