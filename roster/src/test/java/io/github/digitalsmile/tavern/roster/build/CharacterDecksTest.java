package io.github.digitalsmile.tavern.roster.build;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.DeckValidator;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Characters' pools and built decks on the game's cards and calibration (game-flow 2.3, 3.3, 4.4; ADR
/// 0181).
@Tag("data")
class CharacterDecksTest {

    private static final CardData DATA = CardData.standard();
    private static final List<CardDef> COLLECTIBLE = DATA.pool().collectible().map(PoolEntry::def).toList();
    private static final CharacterDecks DECKS = new CharacterDecks(DATA.pool(), RuleSet.STANDARD, CardRatings.standard());
    private static final DeckValidator VALIDATOR = new DeckValidator(RuleSet.STANDARD);
    /// Game-flow 4.4's starting allowances by Tier, from `S` = 150.
    private static final Map<StrengthTier, Integer> ALLOWANCE = Map.of(StrengthTier.T1, 130, StrengthTier.T2, 138,
            StrengthTier.T3, 145, StrengthTier.T4, 150);

    @Test
    void everyCharacterHasItsTiersPoolWithItsSignatureGoldFirst() {
        for (var character : Roster.standard().all()) {
            var pool = DECKS.pool(character, COLLECTIBLE);
            assertEquals(DeckBuilding.of(character.tier()).pool(), pool.size(), character.id());
            var signature = pool.getFirst();
            assertEquals(DECKS.signature(character, COLLECTIBLE).orElseThrow(), signature, character.id());
            assertEquals(CardColor.GOLD, signature.color(), character.id());
            assertEquals(character.deck().faction(), signature.faction(), character.id());
            var home = character.deck().faction();
            for (var card : pool) {
                assertFalse(character.deck().list().cardIds().contains(card.id()), character.id() + " " + card.id());
                assertTrue(card.faction() == home || card.faction() == Faction.NEUTRAL, character.id() + " " + card.id());
            }
            assertEquals(pool.size(), pool.stream().distinct().count(), "one copy each");
            assertEquals(pool, DECKS.pool(character, COLLECTIBLE), "the same every time");
        }
    }

    @Test
    void everyCharacterBuildsALegalDeckFromItsCollectionAtItsTiersAllowance() {
        for (var character : Roster.standard().all()) {
            var rules = new DeckRules(OffFaction.FREE, ALLOWANCE.get(character.tier()));
            var deck = DECKS.deck(character, DECKS.collection(character, COLLECTIBLE), rules).orElseThrow(
                    () -> new AssertionError(character.id() + " builds no deck"));
            if (character.tier() == StrengthTier.T1) {
                assertEquals(character.deck().deck(DATA.pool()), deck, "a T1 plays its Predefined deck");
                continue;
            }
            assertEquals(List.of(), VALIDATOR.validate(deck, rules), character.id());
            assertEquals(character.deck().deck(DATA.pool()).leader(), deck.leader(), "the leader stays");
        }
    }

    @Test
    void aCharacterRebuildsAnotherArchetypeAroundItsLeaderAbilityWithItsUnboundCards() {
        int built = 0;
        for (var character : Roster.standard().all()) {
            var archetype = DeckPool.standard().all().stream().filter(deck -> deck.faction() != character.faction())
                    .findFirst().orElseThrow();
            var stock = CardStock.of(archetype.list()).plus(DECKS.pool(character, COLLECTIBLE).stream()
                    .map(CardDef::id).toList());
            var rules = new DeckRules(OffFaction.FREE, ALLOWANCE.get(character.tier()));
            var deck = DECKS.deck(character, archetype, stock, rules);
            var own = archetype.deck(DATA.pool());
            if (character.tier() == StrengthTier.T1) {
                assertEquals(Optional.of(own), deck, "a T1 plays the deck as it is");
                continue;
            }
            if (deck.isEmpty()) {
                continue;
            }
            built++;
            assertEquals(List.of(), VALIDATOR.validate(deck.get(), rules), character.id());
            assertEquals(own.leader(), deck.get().leader(), character.id());
            assertEquals(own.stratagem(), deck.get().stratagem(), character.id());
            var used = CardStock.EMPTY.plus(deck.get().cards().stream().map(CardDef::id).toList());
            used.copies().forEach((card, copies) -> assertTrue(copies <= stock.of(card), character.id() + " " + card));
        }
        assertTrue(built > 0, "the Characters that build rebuild other decks");
    }

    @Test
    void theHigherTheTierTheFurtherItsDeckStraysFromItsArchetype() {
        // game-flow 3.3: "a T2 deck stays close to its archetype and a T4 deck mixes more freely"
        var swaps = new EnumMap<StrengthTier, double[]>(StrengthTier.class);
        for (var character : Roster.standard().all()) {
            var deck = DECKS.deck(character, DECKS.collection(character, COLLECTIBLE),
                    DeckRules.modern(RuleSet.STANDARD)).orElseThrow();
            var own = new ArrayList<>(character.deck().deck(DATA.pool()).cards());
            long kept = deck.cards().stream().filter(own::remove).count();
            var sum = swaps.computeIfAbsent(character.tier(), _ -> new double[2]);
            sum[0] += deck.cards().size() - kept;
            sum[1]++;
        }
        double t2 = swaps.get(StrengthTier.T2)[0] / swaps.get(StrengthTier.T2)[1];
        double t3 = swaps.get(StrengthTier.T3)[0] / swaps.get(StrengthTier.T3)[1];
        double t4 = swaps.get(StrengthTier.T4)[0] / swaps.get(StrengthTier.T4)[1];
        assertEquals(0, swaps.get(StrengthTier.T1)[0], "T1 never rebuilds");
        assertTrue(t2 < t3 && t3 < t4, "swaps by Tier: " + t2 + ", " + t3 + ", " + t4);
    }

    @Test
    void aCharactersTasteFavoursItsDecksTags() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var taste = DECKS.taste(zyvik);
        var deck = zyvik.deck().deck(DATA.pool());
        double inDeck = deck.cards().stream().mapToDouble(taste::of).average().orElseThrow();
        double others = COLLECTIBLE.stream().filter(card -> card.faction() == Faction.SKELLIGE)
                .mapToDouble(taste::of).average().orElseThrow();
        assertTrue(inDeck > others, inDeck + " against " + others);
        assertEquals(0, Taste.NONE.of(deck.cards().getFirst()));
    }

    @Test
    void aCardIsRatedInItsArchetypeElseByItsMeanElseZero() {
        var ratings = CardRatings.standard();
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var archetype = zyvik.deck().id();
        int inDeck = zyvik.deck().list().cardIds().getFirst();
        assertEquals(ratings.calibration().cards(archetype).get(inDeck), ratings.of(archetype, inDeck));
        var unmeasured = COLLECTIBLE.stream().filter(card -> !ratings.measured(card.id())).findFirst().orElseThrow();
        assertEquals(0, ratings.of(archetype, unmeasured.id()));
        assertEquals(DeckBuilding.T2, DeckBuilding.of(StrengthTier.T2));
        assertFalse(DeckBuilding.of(StrengthTier.T1).builds());
    }
}
