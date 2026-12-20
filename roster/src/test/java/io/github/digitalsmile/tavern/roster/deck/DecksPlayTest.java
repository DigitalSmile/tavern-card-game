package io.github.digitalsmile.tavern.roster.deck;

import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.host.fixture.AuditedMatch;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.replay.ReplayRunner;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// Every deck of the pool plays whole matches on a Match Host against each deck of every other
/// faction: the invariants hold after every step and every replay reaches the live hash (ADR 0098,
/// ADR 0109).
@Tag("data")
class DecksPlayTest {

    @Test
    void everyDeckPlaysEveryDeckOfTheOtherFactions() {
        var data = CardData.standard();
        var engine = new Engine(ScriptRegistry.standard(), data.pool());
        var pool = DeckPool.standard();
        var runner = new ReplayRunner(engine, data.pool());
        var failures = new ArrayList<String>();
        long seed = 1;
        var factions = pool.factions();
        for (int a = 0; a < factions.size(); a++) {
            for (int b = a + 1; b < factions.size(); b++) {
                for (var pair : pairs(pool.of(factions.get(a)), pool.of(factions.get(b)))) {
                    var mine = pair.getFirst();
                    var theirs = pair.getLast();
                    for (var swap : List.of(false, true)) {
                        seed++;
                        var first = swap ? theirs : mine;
                        var second = swap ? mine : theirs;
                        try {
                            AuditedMatch.play(engine, runner, new MatchSetup(RuleSet.STANDARD, seed,
                                            first.deck(data.pool()), second.deck(data.pool())), new RandomAgent(seed),
                                    new RandomAgent(~seed), first.id() + " vs " + second.id());
                        } catch (RuntimeException | AssertionError e) {
                            failures.add(first.id() + " vs " + second.id() + " (seed " + seed + "): " + e);
                        }
                    }
                }
            }
        }
        assertEquals(List.of(), failures);
    }

    /// Every deck of `mine` with every deck of `theirs`.
    private static List<List<PredefinedDeck>> pairs(List<PredefinedDeck> mine, List<PredefinedDeck> theirs) {
        var pairs = new ArrayList<List<PredefinedDeck>>();
        for (var a : mine) {
            for (var b : theirs) {
                pairs.add(List.of(a, b));
            }
        }
        return pairs;
    }
}
