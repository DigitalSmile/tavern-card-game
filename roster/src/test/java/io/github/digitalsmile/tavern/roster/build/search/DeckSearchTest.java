package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.roster.build.CardRatings;
import io.github.digitalsmile.tavern.roster.build.CharacterDecks;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.DeckValidator;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Deck builder in full: greedy, search and tech slots, seeded and cached (game-flow 3.3, ADR 0187).
@Tag("slow")
class DeckSearchTest {

    private static final CardData DATA = CardData.standard();
    private static final Engine ENGINE = new Engine(ScriptRegistry.standard(), DATA.pool());
    private static final List<CardDef> COLLECTIBLE = DATA.pool().collectible().map(PoolEntry::def).toList();
    private static final CharacterDecks DECKS = new CharacterDecks(DATA.pool(), RuleSet.STANDARD, CardRatings.standard());
    private static final DeckValidator VALIDATOR = new DeckValidator(RuleSet.STANDARD);
    /// A quick search: four Matches a deck against two Characters, any gain kept.
    private static final SearchSettings QUICK = new SearchSettings(4, 0, 20, 2, 4);
    private static final Map<StrengthTier, Integer> ALLOWANCE = Map.of(StrengthTier.T1, 130, StrengthTier.T2, 138,
            StrengthTier.T3, 145, StrengthTier.T4, 150);

    private static DeckSearch search(SearchSettings settings, long seed) {
        return new DeckSearch(ENGINE, Roster.standard(), DeckPool.standard(), DECKS, settings, seed,
                DeckSearch.background());
    }

    private static CharacterProfile first(StrengthTier tier) {
        return Roster.standard().all().stream().filter(found -> found.tier() == tier).findFirst().orElseThrow();
    }

    private static DeckSearch.Request request(CharacterProfile character, Optional<DeckList> against) {
        return new DeckSearch.Request(character, character.deck(), DECKS.collection(character, COLLECTIBLE),
                new DeckRules(OffFaction.FREE, ALLOWANCE.get(character.tier())), against);
    }

    private static Deck greedy(CharacterProfile character) {
        var request = request(character, Optional.empty());
        return DECKS.deck(character, request.stock(), request.rules()).orElseThrow();
    }

    /// The cards `a` holds that `b` does not, copies counted.
    private static int changed(Deck a, Deck b) {
        var counts = new HashMap<Integer, Integer>();
        a.cards().forEach(card -> counts.merge(card.id(), 1, Integer::sum));
        b.cards().forEach(card -> counts.merge(card.id(), -1, Integer::sum));
        return counts.values().stream().mapToInt(count -> Math.max(0, count)).sum();
    }

    private static void assertWithin(DeckSearch.Request request, Deck deck) {
        assertEquals(List.of(), VALIDATOR.validate(deck, request.rules()), request.character().id());
        var counts = new HashMap<Integer, Integer>();
        deck.cards().forEach(card -> counts.merge(card.id(), 1, Integer::sum));
        counts.forEach((card, count) -> assertTrue(count <= request.stock().of(card), "within the stock: " + card));
    }

    @Test
    void tiersWithoutASearchKeepTheirPredefinedOrGreedyDecks() {
        try (var search = search(QUICK, 1)) {
            var t1 = first(StrengthTier.T1);
            assertEquals(Optional.of(t1.deck().deck(DATA.pool())), search.deck(request(t1, Optional.empty())));
            var t2 = first(StrengthTier.T2);
            var request = request(t2, Optional.empty());
            assertTrue(search.start(request).isDone(), "built at once: no Matches to play");
            assertTrue(search.ready(request));
            assertEquals(Optional.of(greedy(t2)), search.deck(request));
        }
        try (var off = search(SearchSettings.OFF, 1)) {
            var t3 = first(StrengthTier.T3);
            assertEquals(Optional.of(greedy(t3)), off.deck(request(t3, Optional.empty())));
        }
    }

    @Test
    void aT3SearchMakesAtMostOneSwapReproduciblyAndOnce() {
        var t3 = first(StrengthTier.T3);
        var request = request(t3, Optional.empty());
        try (var search = search(QUICK, 9); var again = search(QUICK, 9)) {
            // when
            var built = search.start(request);
            var deck = search.deck(request).orElseThrow();
            // then: a legal deck of its cards, one swap from the greedy one at most
            assertWithin(request, deck);
            assertTrue(changed(deck, greedy(t3)) <= 2, "one swap of two cards at most: " + changed(deck, greedy(t3)));
            // built once, and the same from the same seed in another search
            assertTrue(search.ready(request));
            assertSame(built, search.start(request));
            assertEquals(deck, again.deck(request).orElseThrow());
        }
    }

    @Test
    void aT4FitsUpToThreeTechSlotsAgainstThePlayersKnownDeck() {
        var t4 = first(StrengthTier.T4);
        var known = DeckList.of(DeckPool.standard().all().stream().filter(deck -> deck.faction() != t4.faction())
                .findFirst().orElseThrow().deck(DATA.pool()));
        try (var search = search(QUICK, 4)) {
            var plain = search.deck(request(t4, Optional.empty())).orElseThrow();
            var request = request(t4, Optional.of(known));
            assertTrue(!search.ready(request), "another request");
            var teched = search.deck(request).orElseThrow();
            assertWithin(request, teched);
            assertTrue(changed(teched, plain) <= 3, "three one-card swaps at most: " + changed(teched, plain));
        }
    }
}
