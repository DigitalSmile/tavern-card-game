package io.github.digitalsmile.gwent.roster.deck;

import io.github.digitalsmile.gwent.ai.agent.RandomAgent;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.host.match.MatchHost;
import io.github.digitalsmile.gwent.host.seat.CharacterOccupant;
import io.github.digitalsmile.gwent.host.seat.Seat;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.replay.ReplayFormat;
import io.github.digitalsmile.gwent.rules.replay.ReplayRunner;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Every deck of the pool plays whole matches on a Match Host against each deck of the other faction:
/// the invariants hold after every step and every replay reaches the live hash (ADR 0098).
class DecksPlayTest {

    @Test
    void everyDeckPlaysEveryDeckOfTheOtherFaction() {
        var data = CardData.standard();
        var engine = new Engine(ScriptRegistry.standard(), data.pool());
        var pool = DeckPool.standard();
        var runner = new ReplayRunner(engine, data.pool());
        var failures = new ArrayList<String>();
        long seed = 1;
        for (var mine : pool.of(pool.factions().getFirst())) {
            for (var theirs : pool.of(pool.factions().getLast())) {
                for (var swap : List.of(false, true)) {
                    seed++;
                    var first = swap ? theirs : mine;
                    var second = swap ? mine : theirs;
                    try {
                        var host = MatchHost.builder(engine, new MatchSetup(RuleSet.STANDARD, seed,
                                        first.deck(data.pool()), second.deck(data.pool())))
                                .seat(Seat.FIRST, new CharacterOccupant(new RandomAgent(seed)))
                                .seat(Seat.SECOND, new CharacterOccupant(new RandomAgent(~seed)))
                                .audit(InvariantChecker::requireValid).start();
                        host.run(5_000);
                        assertTrue(host.over(), first.id() + " vs " + second.id());
                        var replay = ReplayFormat.parse(ReplayFormat.write(host.replay()));
                        assertEquals(host.hash(), runner.run(replay).hash(), first.id() + " vs " + second.id());
                    } catch (RuntimeException | AssertionError e) {
                        failures.add(first.id() + " vs " + second.id() + " (seed " + seed + "): " + e);
                    }
                }
            }
        }
        assertEquals(List.of(), failures);
    }
}
