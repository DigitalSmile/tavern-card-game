package io.github.digitalsmile.gwent.tournament.lineup;

import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.roster.build.CardStock;
import io.github.digitalsmile.gwent.roster.build.DeckBuilding;
import io.github.digitalsmile.gwent.roster.build.search.DeckSearch;
import io.github.digitalsmile.gwent.roster.build.search.SearchSettings;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;
import io.github.digitalsmile.gwent.roster.dossier.MemoryKey;
import io.github.digitalsmile.gwent.rules.deck.DeckRules;
import io.github.digitalsmile.gwent.rules.deck.DeckValidator;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.collection.CardCollection;
import io.github.digitalsmile.gwent.tournament.collection.Holding;
import io.github.digitalsmile.gwent.tournament.collection.Holdings;
import io.github.digitalsmile.gwent.tournament.collection.ModernFixtures;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Characters' Lineups in a Modern Run's Cup (game-flow 7.3, ADR 0183), built by the Deck builder in full
/// (ADR 0187).
@Tag("slow")
class ModernLineupsTest {

    private static final DeckValidator VALIDATOR = new DeckValidator(RuleSet.STANDARD);

    private static CardCollection collection(CharacterProfile character) {
        return CardCollection.character(character.deck().list(),
                ModernFixtures.DECKS.pool(character, ModernFixtures.COLLECTIBLE));
    }

    @Test
    void everyCharactersLineupIsItsClassicDecksRebuiltLegallyFromItsCollection() {
        var characters = Roster.standard().all();
        var holdings = ModernFixtures.start(ModernFixtures.starting("nr-siege", OffFaction.FREE))
                .entered(characters, ModernLineupsTest::collection);
        int changed = 0;
        for (var offFaction : List.of(OffFaction.FREE, OffFaction.NONE)) {
            var lineups = new ModernLineups(CharacterLineups.standard(), ModernFixtures.DECKS, holdings, offFaction);
            for (var character : characters) {
                var classic = CharacterLineups.standard().of(character, 2);
                var modern = lineups.of(character, 2);
                assertSame(modern, lineups.of(character, 2), "built once");
                var holding = holdings.of(new Entrant.Seated(character));
                for (int i = 0; i < 2; i++) {
                    var before = classic.decks().get(i);
                    var after = modern.decks().get(i);
                    assertEquals(before.id(), after.id(), character.id());
                    assertEquals(before.list().leaderId(), after.list().leaderId(), character.id());
                    assertEquals(before.list().stratagemId(), after.list().stratagemId(), character.id());
                    if (!DeckBuilding.of(character.tier()).builds()) {
                        assertEquals(before, after, "a " + character.tier() + " plays its decks as they are");
                        continue;
                    }
                    if (after.equals(before)) {
                        continue;
                    }
                    changed++;
                    var rules = new DeckRules(offFaction, holding.allowance());
                    assertEquals(List.of(), VALIDATOR.validate(after.deck(ModernFixtures.DATA.pool()), rules),
                            character.id() + " " + after.id());
                    var stock = CardStock.of(before.list()).plus(holding.collection().unbound());
                    CardStock.of(after.list()).copies().forEach((card, copies) ->
                            assertTrue(copies <= stock.of(card), character.id() + " " + card));
                }
            }
        }
        assertTrue(changed > 0, "the Characters that build rebuild their decks");
    }

    @Test
    void aDeckTheBuilderCannotMakeStaysAsItIs() {
        var builder = Roster.standard().all().stream().filter(found -> DeckBuilding.of(found.tier()).builds())
                .findFirst().orElseThrow();
        var holdings = ModernFixtures.start(ModernFixtures.starting("nr-siege", OffFaction.FREE))
                .entered(List.of(builder), ModernLineupsTest::collection);
        var seated = new Entrant.Seated(builder);
        var poor = new Holdings(holdings.rules(), Map.of(Entrant.PLAYER.id(), holdings.player(), builder.id(),
                new Holding(holdings.of(seated).collection(), 40)));
        var lineup = new ModernLineups(CharacterLineups.standard(), ModernFixtures.DECKS, poor, OffFaction.FREE)
                .of(builder, 1);
        assertEquals(builder.deck(), lineup.decks().getFirst(), "no legal deck at 40: the Predefined deck stays");
        var rich = new ModernLineups(CharacterLineups.standard(), ModernFixtures.DECKS, holdings, OffFaction.FREE)
                .of(builder, 1);
        assertNotEquals(builder.deck().list(), rich.decks().getFirst().list(), "at its allowance it rebuilds");
    }

    @Test
    void withASearchTheDecksAreTheDeckBuildersAndAT4BuildsAgainstThePlayersKnownDeck() {
        // given: a T3, and a T4 that remembers the player's deck, in a Cup whose Characters search
        var t3 = Roster.standard().all().stream().filter(found -> found.tier() == StrengthTier.T3).findFirst()
                .orElseThrow();
        var t4 = Roster.standard().all().stream().filter(found -> found.tier() == StrengthTier.T4
                && found.memory().contains(MemoryKey.DECKLIST)).findFirst().orElseThrow();
        var holdings = ModernFixtures.start(ModernFixtures.starting("nr-siege", OffFaction.FREE))
                .entered(List.of(t3, t4), ModernLineupsTest::collection);
        var known = DeckList.of(ModernFixtures.starting("nr-siege", OffFaction.FREE).deck(ModernFixtures.DATA.pool()));
        var e = Dossier.EMPTY;
        var dossier = new Dossier(1, Optional.of(known), e.passPoint(), e.bleedRate(), e.maxBurst(), e.rowPreference(),
                e.engineList(), e.mulliganPattern(), e.decks());
        var settings = new SearchSettings(2, 0, 20, 2, 3);
        try (var search = new DeckSearch(new Engine(ScriptRegistry.standard(), ModernFixtures.DATA.pool()),
                Roster.standard(), DeckPool.standard(), ModernFixtures.DECKS, settings, 5, DeckSearch.background())) {
            var lineups = new ModernLineups(CharacterLineups.standard(), ModernFixtures.DECKS, holdings, OffFaction.FREE,
                    Optional.of(search));
            // when
            var lineup = lineups.of(t3, 1);
            // then: the T3's deck is what the Deck builder made of its cards, and it builds nothing new for the player
            var deck = CharacterLineups.standard().of(t3, 1).decks().getFirst();
            var holding = holdings.of(new Entrant.Seated(t3));
            var request = new DeckSearch.Request(t3, deck, CardStock.of(deck.list()).plus(holding.collection().unbound()),
                    new DeckRules(OffFaction.FREE, holding.allowance()));
            assertEquals(DeckList.of(search.deck(request).orElseThrow()), lineup.decks().getFirst().list());
            assertTrue(lineups.ready(t3, 1, dossier));
            assertSame(lineup, lineups.against(t3, 1, dossier), "a T3 fits no tech slots");
            // and the T4 builds against the player once its Dossier holds their deck
            var plain = lineups.of(t4, 1);
            assertFalse(lineups.ready(t4, 1, dossier), "the tech slots are another build");
            var teched = lineups.against(t4, 1, dossier);
            assertTrue(lineups.ready(t4, 1, dossier));
            var t4Deck = CharacterLineups.standard().of(t4, 1).decks().getFirst();
            var t4Holding = holdings.of(new Entrant.Seated(t4));
            var against = new DeckSearch.Request(t4, t4Deck, CardStock.of(t4Deck.list())
                    .plus(t4Holding.collection().unbound()), new DeckRules(OffFaction.FREE, t4Holding.allowance()),
                    Optional.of(known));
            assertEquals(DeckList.of(search.deck(against).orElseThrow()), teched.decks().getFirst().list());
            assertSame(plain, lineups.against(t4, 1, Dossier.EMPTY), "no known deck, no tech slots");
        }
    }
}
