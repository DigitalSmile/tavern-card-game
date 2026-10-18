package io.github.digitalsmile.gwent.tournament.collection;

import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.deck.DeckRules;
import io.github.digitalsmile.gwent.rules.deck.DeckValidator;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The starting allowance checked against the Starter pool (game-flow 10, open point 2: "The starting allowance
/// still has to be checked against it"; M12's exit, ADR 0188). A person starts at `S − 20`: 130, and with the
/// leader ability's bonus a limit of 144–148.
@Tag("data")
class StartingAllowanceTest {

    private static final DeckValidator VALIDATOR = new DeckValidator(RuleSet.STANDARD);
    private static final int START = ModernFixtures.ALLOWANCE.person();
    private static final int CEILING = ModernFixtures.ALLOWANCE.ceiling();

    /// The provisions `deck` spends, its stratagem's included, as the limit counts them.
    private static int spent(Deck deck) {
        return deck.stratagem().provision() + deck.cards().stream().mapToInt(CardDef::provision).sum();
    }

    /// The deck the Deck builder suggests around `archetype` from the Starter pool under `offFaction` at `allowance`.
    private static Deck built(PredefinedDeck archetype, OffFaction offFaction, int allowance) {
        return ModernFixtures.MODERN.player(archetype, ModernFixtures.STARTER.stock(RuleSet.STANDARD),
                new DeckRules(offFaction, allowance)).orElseThrow();
    }

    @Test
    void everyStarterDeckFitsAPersonsStartingAllowance() {
        // the Starter pool's own decks: 128 (Scoia'tael) to 142 (Northern Realms) against limits of 145 and 146
        var starters = DeckPool.standard().all().stream().filter(PredefinedDeck::starter).toList();
        assertEquals(5, starters.size());
        for (var starter : starters) {
            var deck = starter.deck(ModernFixtures.DATA.pool());
            assertEquals(List.of(), VALIDATOR.validate(deck, new DeckRules(OffFaction.NONE, START)), starter.id());
            assertTrue(spent(deck) <= START + deck.leader().provision(), starter.id() + " spends " + spent(deck));
        }
    }

    @Test
    void underFreeTheStartingAllowanceBindsAndItsGrowthBuysCards() {
        // given: every leader ability's starting deck from the Starter pool, at the start and at the ceiling
        var gaining = new ArrayList<String>();
        var decks = DeckPool.standard().all();
        for (var archetype : decks) {
            var start = built(archetype, OffFaction.FREE, START);
            int limit = START + start.leader().provision();
            // then: the start spends nearly all its limit (Monsters' and Scoia'tael's starter leaders fall 16 short on
            // the fourth calibration's card ratings, the others at most 8)
            assertTrue(spent(start) > limit - 6 * 3 && spent(start) <= limit, archetype.id() + " spends " + spent(start)
                    + " of " + limit);
            if (spent(built(archetype, OffFaction.FREE, CEILING)) > spent(start)) {
                gaining.add(archetype.id());
            }
        }
        // and for most leaders the allowance won in a Run buys dearer cards out of the same pool
        assertTrue(gaining.size() * 3 >= decks.size() * 2, gaining.size() + " of " + decks.size() + " gain: " + gaining);
    }

    @Test
    void underNoneTheStarterPoolRunsOutBeforeTheAllowanceDoes() {
        // A faction's own starter cards and the Neutral ones fill 122–141 provisions: the allowance's growth buys
        // nothing until the Run brings other cards.
        for (var archetype : DeckPool.standard().all()) {
            var start = built(archetype, OffFaction.NONE, START);
            assertTrue(spent(start) <= START + start.leader().provision(), archetype.id());
            assertEquals(spent(start), spent(built(archetype, OffFaction.NONE, CEILING)), archetype.id());
        }
    }
}
