package io.github.digitalsmile.tavern.cards.pool;

import io.github.digitalsmile.tavern.cards.dump.Dump;
import io.github.digitalsmile.tavern.cards.dump.DumpCard;
import io.github.digitalsmile.tavern.cards.dump.DumpMapping;
import io.github.digitalsmile.tavern.cards.dump.ExclusionRules;
import io.github.digitalsmile.tavern.cards.dump.LocalizedText;
import io.github.digitalsmile.tavern.cards.script.AbilityScripts;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;

import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Stream;

/// All cards known to the game (the card pool), built from the card database dump (`data.json`) at
/// runtime (ADR 0017). Implements the rules' [CardCatalog] so replays and saved decks resolve
/// against real card data.
///
/// The `implemented` flag is decided here: a card is implemented when its ability is scripted, or
/// when it is a unit without any ability text (a plain body).
public final class CardPool implements CardCatalog {

    private static final LocalizedText NO_TEXT = new LocalizedText("", "", "", "", "", "");

    private final String dumpVersion;
    private final SequencedMap<Integer, PoolEntry> entries;
    private final SortedMap<Integer, String> excluded;
    private final List<CardDef> creatable;

    private CardPool(String dumpVersion, SequencedMap<Integer, PoolEntry> entries, SortedMap<Integer, String> excluded) {
        this.dumpVersion = dumpVersion;
        this.entries = Collections.unmodifiableSequencedMap(entries);
        this.excluded = Collections.unmodifiableSortedMap(excluded);
        this.creatable = entries.values().stream().filter(PoolEntry::collectible).map(PoolEntry::def)
                .filter(CardCatalog::canBeCreated).toList();
    }

    /// The pool of a dump without premium flags.
    public static CardPool from(Dump dump, AbilityScripts scripts) {
        return from(dump, scripts, Set.of());
    }

    /// Keeps the five factions and Neutral ([ExclusionRules]), maps the dump's attributes onto the
    /// rules vocabulary and orders the cards by id.
    ///
    /// @param premium ids of the cards with a premium video (the dump has no premium information)
    public static CardPool from(Dump dump, AbilityScripts scripts, Set<Integer> premium) {
        var kept = new TreeMap<Integer, PoolEntry>();
        var excluded = new TreeMap<Integer, String>();
        for (var card : dump.cards()) {
            var reason = ExclusionRules.reason(card);
            if (reason.isPresent()) {
                excluded.put(card.cardId(), reason.get());
            } else if (kept.putIfAbsent(card.cardId(), entry(card, scripts, premium.contains(card.cardId()))) != null) {
                throw new IllegalArgumentException("duplicate card id " + card.cardId());
            }
        }
        return new CardPool(dump.gameVersion(), new LinkedHashMap<>(kept), excluded);
    }

    /// Builds a catalog from definitions directly, e.g. synthetic cards in tests.
    public static CardPool of(Collection<PoolEntry> entries) {
        var map = new LinkedHashMap<Integer, PoolEntry>();
        entries.stream().sorted(Comparator.comparingInt(e -> e.def().id())).forEach(e -> map.put(e.def().id(), e));
        return new CardPool("", map, new TreeMap<>());
    }

    private static PoolEntry entry(DumpCard card, AbilityScripts scripts, boolean premium) {
        var a = card.attributes();
        var english = card.text("en").orElse(NO_TEXT);
        var type = DumpMapping.type(a.type());
        var hasAbility = !english.ability().isBlank();
        var def = new CardDef(
                card.cardId(),
                DumpMapping.faction(a.faction()).orElseThrow(),
                type,
                DumpMapping.color(a.color()),
                DumpMapping.rarity(a.rarity()),
                a.power(),
                a.armor(),
                a.provision(),
                DumpMapping.categories(english.category()),
                DumpMapping.keywords(english.abilityHtml()),
                card.artId(),
                premium,
                scripts.covers(card.cardId()) || (type == CardType.UNIT && !hasAbility));
        return new PoolEntry(def, a.set(), a.set().equals(DumpMapping.TOKEN_SET), hasAbility, card.audioId(),
                a.related());
    }

    /// Game version of the dump, e.g. `14.4.0`; empty for synthetic pools.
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

    /// Every card, ordered by id.
    public Stream<PoolEntry> entries() {
        return entries.values().stream();
    }

    /// Dump cards left out of the pool, by id, with the reason (`faction Syndicate`, …).
    public Map<Integer, String> excluded() {
        return excluded;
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
