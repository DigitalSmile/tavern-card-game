package io.github.digitalsmile.tavern.rules.deck;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.ForeignFaction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.NeutralLeader;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.NotImplemented;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.ProvisionsExceeded;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.Slot;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooFewCards;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooFewUnits;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooManyCopies;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooManyOffFaction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.WrongCardType;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.card;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.special;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeckValidatorTest {

    private final DeckValidator validator = new DeckValidator(RuleSet.STANDARD);

    private static List<CardDef> standardCards() {
        return new ArrayList<>(TestCards.standardDeck0().cards());
    }

    @Test
    void standardDecksAreLegal() {
        assertEquals(List.of(), validator.validate(TestCards.standardDeck0()));
        assertEquals(List.of(), validator.validate(TestCards.standardDeck1()));
    }

    @Test
    void tooFewCardsAndUnits() {
        var cards = standardCards().subList(0, 12);
        var violations = validator.validate(TestCards.deck(cards));
        assertTrue(violations.contains(new TooFewCards(12, 25)));
        assertTrue(violations.contains(new TooFewUnits(12, 13)));
    }

    @Test
    void specialsCountAsCardsButNotAsUnits() {
        // given: 12 units and 13 specials (distinct ids, 0 provision cost to stay in budget)
        var cards = new ArrayList<CardDef>(standardCards().subList(0, 12));
        for (int i = 0; i < 13; i++) {
            cards.add(card(500 + i, Faction.NEUTRAL, CardType.SPECIAL, CardColor.BRONZE, 0, 0));
        }
        // when
        var violations = validator.validate(TestCards.deck(cards));
        // then
        assertEquals(List.of(new TooFewUnits(12, 13)), violations);
    }

    @Test
    void provisionLimitIncludesLeaderBonusAndStratagem() {
        // the standard deck costs exactly 150 + 15; a 1-provision stratagem tips it over
        var stratagem = card(102, Faction.NEUTRAL, CardType.STRATAGEM, CardColor.GOLD, 0, 1);
        var deck = new Deck(TestCards.LEADER, stratagem, standardCards());
        assertEquals(List.of(new ProvisionsExceeded(166, 165)), validator.validate(deck));
    }

    @Test
    void copyLimitsPerColor() {
        var cards = standardCards();
        var bronze = cards.getFirst();
        var gold = cards.getLast();
        cards.set(2, bronze);
        cards.set(cards.size() - 2, gold);
        var violations = validator.validate(TestCards.deck(cards));
        assertTrue(violations.contains(new TooManyCopies(bronze.id(), CardColor.BRONZE, 3, 2)), violations::toString);
        assertTrue(violations.contains(new TooManyCopies(gold.id(), CardColor.GOLD, 2, 1)), violations::toString);
    }

    @Test
    void oneFactionPlusNeutral() {
        var cards = standardCards();
        cards.set(0, unit(600, 3, Faction.NILFGAARD, CardColor.BRONZE, 4));
        cards.set(1, unit(601, 3, Faction.NEUTRAL, CardColor.BRONZE, 4));
        var violations = validator.validate(TestCards.deck(cards));
        assertEquals(List.of(new ForeignFaction(600, Faction.NILFGAARD, Faction.NORTHERN_REALMS)), violations);
    }

    /// The standard deck with its first `count` cards Nilfgaard: Off-faction under a Northern Realms leader.
    private static Deck withOffFaction(int count) {
        var cards = standardCards();
        for (int i = 0; i < count; i++) {
            var card = cards.get(i);
            cards.set(i, TestCards.inFaction(card, Faction.NILFGAARD));
        }
        return TestCards.deck(cards);
    }

    @Test
    void freeOffFactionTakesAnyMixAtNoCost() {
        var modern = DeckRules.modern(RuleSet.STANDARD);
        assertEquals(new DeckRules(OffFaction.FREE, 150), modern);
        assertEquals(List.of(), validator.validate(withOffFaction(20), modern), "any number, no cost");
        assertEquals(20, validator.validate(withOffFaction(20)).size(), "Classic: each one foreign");
        assertEquals(validator.validate(withOffFaction(1)), validator.validate(withOffFaction(1),
                DeckRules.classic(RuleSet.STANDARD)));
    }

    @Test
    void limitedOffFactionAllowsSixAtAProvisionEach() {
        // given: the standard deck is exactly at its limit (165), so each Off-faction card's +1 shows
        var limited = new DeckRules(OffFaction.LIMITED, 150);
        // then
        assertEquals(List.of(new ProvisionsExceeded(165 + 6, 165)), validator.validate(withOffFaction(6), limited));
        assertEquals(List.of(new TooManyOffFaction(7, 6), new ProvisionsExceeded(165 + 7, 165)),
                validator.validate(withOffFaction(7), limited));
        assertEquals(List.of(), validator.validate(withOffFaction(6), new DeckRules(OffFaction.LIMITED, 156)));
    }

    @Test
    void theProvisionLimitIsTheEntrantsAllowanceAndTheLeaderBonus() {
        // given: the standard deck costs 165, the leader's bonus is 15
        var deck = TestCards.standardDeck0();
        // then: an allowance of S - 20 does not fit it, S + 10 leaves room
        assertEquals(List.of(new ProvisionsExceeded(165, 145)), validator.validate(deck,
                new DeckRules(OffFaction.FREE, 130)));
        assertEquals(List.of(), validator.validate(deck, new DeckRules(OffFaction.FREE, 160)));
        assertThrows(IllegalArgumentException.class, () -> new DeckRules(OffFaction.FREE, 0));
    }

    @Test
    void theOffFactionValuesReadBackFromTheirWords() {
        for (var value : OffFaction.values()) {
            assertEquals(value, OffFaction.parse(value.word()));
        }
        assertEquals("limited", OffFaction.LIMITED.word());
        assertThrows(IllegalArgumentException.class, () -> OffFaction.parse("some"));
    }

    @Test
    void slotsNeedTheRightCardTypes() {
        var cards = standardCards();
        cards.set(0, TestCards.STRATAGEM);
        var deck = new Deck(unit(700, 5), special(701), cards);
        var violations = validator.validate(deck);
        assertTrue(violations.contains(new WrongCardType(Slot.LEADER, 700, CardType.UNIT)));
        assertTrue(violations.contains(new WrongCardType(Slot.STRATAGEM, 701, CardType.SPECIAL)));
        assertTrue(violations.contains(new WrongCardType(Slot.MAIN, TestCards.STRATAGEM.id(), CardType.STRATAGEM)));
    }

    @Test
    void neutralLeaderIsRejected() {
        var deck = new Deck(TestCards.leader(800, Faction.NEUTRAL, 15), TestCards.STRATAGEM, standardCards());
        assertEquals(List.of(new NeutralLeader(800)), validator.validate(deck));
    }

    @Test
    void unimplementedCardsAreRejected() {
        var cards = standardCards();
        var gold = cards.getLast();
        cards.set(cards.size() - 1, TestCards.withImplemented(gold, false));
        assertEquals(List.of(new NotImplemented(gold.id())), validator.validate(TestCards.deck(cards)));
    }

    @Test
    void everyViolationHasAMessage() {
        List<DeckViolation> all = List.of(
                new WrongCardType(Slot.MAIN, 1, CardType.STRATAGEM), new NeutralLeader(2),
                new ForeignFaction(3, Faction.MONSTERS, Faction.SKELLIGE), new TooFewCards(1, 25),
                new TooFewUnits(1, 13), new ProvisionsExceeded(170, 165),
                new TooManyCopies(4, CardColor.GOLD, 2, 1), new NotImplemented(5));
        for (var violation : all) {
            assertFalse(violation.message().isBlank());
        }
    }

    @Test
    void catalogFindsCardsById() {
        var catalog = TestCards.standardCatalog();
        assertEquals(TestCards.LEADER, catalog.require(100));
        assertTrue(catalog.find(4242).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> catalog.require(4242));
        assertThrows(IllegalArgumentException.class,
                () -> CardCatalog.of(List.of(unit(1, 1), unit(1, 2))));
    }
}
