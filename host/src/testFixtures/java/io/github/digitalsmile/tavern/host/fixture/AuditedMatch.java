package io.github.digitalsmile.tavern.host.fixture;

import io.github.digitalsmile.tavern.ai.agent.Agent;
import io.github.digitalsmile.tavern.host.match.MatchHost;
import io.github.digitalsmile.tavern.host.seat.CharacterOccupant;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.invariant.InvariantChecker;
import io.github.digitalsmile.tavern.rules.replay.ReplayFormat;
import io.github.digitalsmile.tavern.rules.replay.ReplayRunner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A match played on a Match Host with every state checked, whose replay must reach the same hash
/// (ADR 0210): the loop the roster's play-through tests share.
public final class AuditedMatch {

    /// The most actions a match may take.
    public static final int MAX_ACTIONS = 5_000;

    private AuditedMatch() {
    }

    /// Plays `setup` with `first` in the first Seat and `second` in the second to its end, every state checked
    /// by the [InvariantChecker], then replays it, written and read back as text, through `runner` and checks
    /// that the replay ends on the match's hash.
    ///
    /// @param label names the match in a failure
    public static void play(Engine engine, ReplayRunner runner, MatchSetup setup, Agent first, Agent second,
                            String label) {
        var host = MatchHost.builder(engine, setup)
                .seat(Seat.FIRST, new CharacterOccupant(first))
                .seat(Seat.SECOND, new CharacterOccupant(second))
                .audit(InvariantChecker::requireValid).start();
        host.run(MAX_ACTIONS);
        assertTrue(host.over(), label);
        var replay = ReplayFormat.parse(ReplayFormat.write(host.replay()));
        assertEquals(host.hash(), runner.run(replay).hash(), label);
    }
}
