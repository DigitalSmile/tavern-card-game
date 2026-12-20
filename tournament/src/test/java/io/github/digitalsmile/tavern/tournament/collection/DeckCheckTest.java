package io.github.digitalsmile.tavern.tournament.collection;

import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The player's deck checked against the Cup's rules and their Collection (game-flow 7.3, ADR 0183).
@Tag("data")
class DeckCheckTest {

    private static final DeckCheck CHECK = new DeckCheck(RuleSet.STANDARD);

    @Test
    void aStartingDeckPassesUnderItsRulesAtTheStartingAllowance() {
        var deck = ModernFixtures.starting("nr-siege", OffFaction.FREE);
        var holding = ModernFixtures.start(deck).player();
        assertEquals(List.of(), CHECK.problems(deck.deck(ModernFixtures.DATA.pool()), holding, OffFaction.FREE));
    }

    @Test
    void aDeckOverTheAllowanceOrAcrossFactionsUnderNoneIsIllegal() {
        var deck = ModernFixtures.starting("nr-siege", OffFaction.FREE);
        var start = ModernFixtures.start(deck).player();
        var low = new Holding(start.collection(), 100);
        var problems = CHECK.problems(deck.deck(ModernFixtures.DATA.pool()), low, OffFaction.FREE);
        assertTrue(problems.stream().anyMatch(problem -> problem instanceof DeckProblem.Illegal(
                DeckViolation.ProvisionsExceeded _)), problems.toString());
        boolean mixed = deck.deck(ModernFixtures.DATA.pool()).cards().stream()
                .anyMatch(card -> card.faction() != Faction.NORTHERN_REALMS && card.faction() != Faction.NEUTRAL);
        if (mixed) {
            var none = CHECK.problems(deck.deck(ModernFixtures.DATA.pool()), start, OffFaction.NONE);
            assertTrue(none.stream().anyMatch(problem -> problem instanceof DeckProblem.Illegal(
                    DeckViolation.ForeignFaction _)), none.toString());
        }
    }

    @Test
    void aCardOutsideTheCollectionIsNotOwned() {
        var deck = ModernFixtures.starting("nr-siege", OffFaction.FREE);
        var holding = ModernFixtures.start(deck).player();
        var cheap = ModernFixtures.COLLECTIBLE.stream().filter(card -> card.color() == CardColor.BRONZE
                        && card.faction() == Faction.NEUTRAL && card.provision() <= 4
                        && holding.collection().all().of(card.id()) == 0)
                .findFirst().orElseThrow();
        var cards = new ArrayList<>(deck.list().cardIds());
        var dropped = cards.stream().filter(card -> ModernFixtures.DATA.pool().require(card).provision()
                >= cheap.provision() && ModernFixtures.DATA.pool().require(card).type() == cheap.type()).findFirst()
                .orElseThrow();
        cards.set(cards.indexOf(dropped), cheap.id());
        var list = new DeckList(deck.list().leaderId(), deck.list().stratagemId(), cards);
        var problems = CHECK.problems(list.resolve(ModernFixtures.DATA.pool()), holding, OffFaction.FREE);
        assertEquals(List.of(new DeckProblem.NotOwned(cheap.id(), CardStock.of(list).of(cheap.id()), 0)), problems);
    }
}
