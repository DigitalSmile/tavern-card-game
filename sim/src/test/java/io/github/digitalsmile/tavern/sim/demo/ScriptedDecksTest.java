package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.cards.script.neutral.shupe.ShupeCards;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.deck.DeckValidator;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("data")
class ScriptedDecksTest {

    private static final List<Deck> DECKS = List.of(ScriptedDecks.northernRealms(), ScriptedDecks.nilfgaard(),
            KeywordDecks.northernRealms(), KeywordDecks.nilfgaard(), StandardDecks.northernRealms(),
            StandardDecks.nilfgaard(), UtilityDecks.northernRealms(), UtilityDecks.nilfgaard(), DeckSet.STARTER.deck0(),
            DeckSet.STARTER.deck1(), ProgressDecks.northernRealms(), ProgressDecks.nilfgaard(),
            InfusedDecks.northernRealms(), InfusedDecks.nilfgaard(), LeaderDecks.northernRealms(),
            LeaderDecks.nilfgaard(), BaseSetDecks.northernRealms(), BaseSetDecks.nilfgaard(), ShupeDecks.northernRealms(),
            ShupeDecks.nilfgaard(), FactionBaseSetDecks.northernRealms(), FactionBaseSetDecks.nilfgaard(),
            CrimsonCurseDecks.northernRealms(), CrimsonCurseDecks.nilfgaard(), WayOfTheWitcherDecks.northernRealms(),
            WayOfTheWitcherDecks.nilfgaard(), IronJudgmentDecks.northernRealms(), IronJudgmentDecks.nilfgaard(),
            PriceOfPowerDecks.northernRealms(), PriceOfPowerDecks.nilfgaard(), UroborosDecks.northernRealms(),
            UroborosDecks.nilfgaard(), CursedToadDecks.northernRealms(), CursedToadDecks.nilfgaard(),
            ThronebreakerDecks.northernRealms(), ThronebreakerDecks.nilfgaard(), MirrorAndOfirDecks.northernRealms(),
            MirrorAndOfirDecks.nilfgaard(), LastCardsDecks.northernRealms(), LastCardsDecks.nilfgaard());

    @Test
    void bothDecksAreLegalUnderTheStandardRules() {
        var validator = new DeckValidator(RuleSet.STANDARD);
        DECKS.forEach(deck -> assertEquals(List.of(), validator.validate(deck)));
    }

    @Test
    void everyCardIsScriptedAndNamed() {
        for (var deck : DECKS) {
            assertTrue(deck.cards().stream().anyMatch(c -> c.type() == CardType.SPECIAL));
            deck.cards().forEach(card -> {
                assertTrue(ScriptedDecks.registry().covers(card.id()), "" + card.id());
                assertFalse(ScriptedDecks.name(card.id()).startsWith("#"));
            });
            assertFalse(ScriptedDecks.name(deck.leader().id()).startsWith("#"));
        }
    }

    @Test
    void theMirrorAndOfirDecksAreSingletonForRadeyah() {
        for (var deck : List.of(MirrorAndOfirDecks.northernRealms(), MirrorAndOfirDecks.nilfgaard())) {
            var ids = deck.cards().stream().map(CardDef::id).toList();
            assertEquals(ids.size(), Set.copyOf(ids).size());
        }
    }

    @Test
    void theShupeDecksHaveNoDuplicatesAndShupesDayOff() {
        for (var deck : List.of(ShupeDecks.northernRealms(), ShupeDecks.nilfgaard())) {
            var ids = deck.cards().stream().map(CardDef::id).toList();
            assertEquals(ids.size(), Set.copyOf(ids).size());
            assertTrue(ids.contains(ShupeCards.SHUPES_DAY_OFF));
        }
    }

    @Test
    void catalogResolvesTheDeckLists() {
        DECKS.forEach(deck -> assertEquals(deck, DeckList.of(deck).resolve(ScriptedDecks.catalog())));
    }

    @Test
    void deckSets() {
        assertEquals(DeckSet.SCRIPTED, DeckSet.parse(" Scripted "));
        assertEquals(DeckSet.VANILLA, DeckSet.parse("vanilla"));
        assertThrows(IllegalArgumentException.class, () -> DeckSet.parse("mixed"));
        assertEquals(ScriptedDecks.northernRealms(), DeckSet.SCRIPTED.deck0());
        assertEquals(DemoDecks.nilfgaard(), DeckSet.VANILLA.deck1());
        assertEquals("Ballista", DeckSet.SCRIPTED.name(122301));
        assertEquals(DeckSet.KEYWORDS, DeckSet.parse("keywords"));
        assertEquals(DeckSet.BASE_SET, DeckSet.parse("base-set"));
        assertEquals(ShupeDecks.nilfgaard(), DeckSet.parse("shupe").deck1());
        assertEquals(FactionBaseSetDecks.northernRealms(), DeckSet.parse("faction-base").deck0());
        assertEquals(CrimsonCurseDecks.nilfgaard(), DeckSet.parse("crimson-curse").deck1());
        assertEquals(WayOfTheWitcherDecks.northernRealms(), DeckSet.parse("way-of-the-witcher").deck0());
        assertEquals(IronJudgmentDecks.nilfgaard(), DeckSet.parse("iron-judgment").deck1());
        assertEquals(PriceOfPowerDecks.northernRealms(), DeckSet.parse("price-of-power").deck0());
        assertEquals(UroborosDecks.nilfgaard(), DeckSet.parse("uroboros").deck1());
        assertEquals(CursedToadDecks.northernRealms(), DeckSet.parse("cursed-toad").deck0());
        assertEquals(ThronebreakerDecks.nilfgaard(), DeckSet.parse("thronebreaker").deck1());
        assertEquals(MirrorAndOfirDecks.northernRealms(), DeckSet.parse("mirror-and-ofir").deck0());
        assertEquals(LastCardsDecks.nilfgaard(), DeckSet.parse("last-cards").deck1());
        assertEquals(KeywordDecks.nilfgaard(), DeckSet.KEYWORDS.deck1());
        assertEquals("Odrin", DeckSet.KEYWORDS.name(122213));
        assertEquals(StandardDecks.northernRealms(), DeckSet.parse("standard").deck0());
        assertEquals(UtilityDecks.nilfgaard(), DeckSet.parse("utility").deck1());
        assertEquals(StarterDecks.NILFGAARD.list(), DeckList.of(DeckSet.parse("starter").deck1()));
        assertEquals("Stockpile", DeckSet.STARTER.name(DeckSet.STARTER.deck0().leader().id()));
        assertEquals(ProgressDecks.nilfgaard(), DeckSet.parse("progress").deck1());
    }
}
