package io.github.digitalsmile.gwent.rules.replay;

import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.IllegalActionException;
import io.github.digitalsmile.gwent.rules.fixture.RandomPlay;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.hash.Fnv1a64;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.state.Outcome;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReplayRunnerTest {

    /// Final state hash of `golden/m1-vanilla.replay`. It changes only if the rules, the PRNG or
    /// the state layout change; update it deliberately and say why in the commit.
    /// 2026-10-03: the hash now covers the turn counter, the card-played flag and per-card board
    /// data (M2 effect engine); the replayed match itself is unchanged.
    /// 2026-10-03: timer, Vitality/Bleeding and the turn-ending flag joined the hash (M2 batch 2).
    /// 2026-10-03: leaders and stratagems became instances, and the coin flip winner's stratagem
    /// now starts on their melee row (a rules change: it takes a row slot) (M2 batch 3).
    /// 2026-10-03: per-card ability marks (Grace) joined the hash (M2 batch 4); the match is unchanged.
    /// 2026-10-03: the order-used flag of the turn (Initiative) joined the hash (M2 batch 6); unchanged match.
    /// 2026-10-03: row effects, off-board Doomed marks and the choice memo joined the hash (M2 batch 7);
    /// the replay still runs action for action, so the match is unchanged.
    /// 2026-10-03: the per-card data is hashed array by array instead of card by card (bulk hashing
    /// for speed, ADR 0014); same data, same match, new value.
    /// 2026-10-04: the per-card counter (Patience, Counter, Scenario chapter) joined the hash (M2
    /// slice 8, ADR 0018); the match is unchanged.
    /// 2026-10-04: infused abilities and added categories joined the hash (M2 slice 9, ADR 0019); the
    /// match is unchanged.
    /// 2026-10-04: the leader ability uses (count and last turn) joined the hash (M2 slice 10,
    /// ADR 0020); the vanilla match never uses a leader ability, so it is unchanged.
    /// 2026-10-05: each player's damage and boost of the turn and their Create offers joined the hash
    /// (M2 slice 19, ADR 0031); the match is unchanged.
    /// 2026-10-05: each player's played card ids and their plays this round joined the hash (M2 slice 20,
    /// ADR 0032); the match is unchanged.
    /// 2026-10-05: each player's last play from the right end of the hand joined the hash (M2 slice 21,
    /// ADR 0033); the match is unchanged.
    /// 2026-10-05: banked charges, pending statuses, remembered cards, Spying and Order histories
    /// joined the hash, and `Choose` hashes whether it is optional (M2 slice 22, ADR 0034); the match is
    /// unchanged.
    /// 2026-10-09: the zone a board unit was played from (hand, deck or graveyard: "if played from
    /// the graveyard", the Skellige starter deck) joined the hash; the match is unchanged.
    /// 2026-10-09: each card's base power ("increase own base power", the Monsters base set) joined the
    /// hash; the match is unchanged.
    /// 2026-10-09: whether a board card lies face down (Ambush, ADR 0111) joined the hash; the match is
    /// unchanged.
    /// 2026-10-18: how many cards the starting decks held joined the hash (ADR 0207); the match is unchanged.
    private static final String GOLDEN_HASH = "f1e460e3a4b99b27";

    private final Engine engine = new Engine();
    private final ReplayRunner runner = new ReplayRunner(engine, TestCards.standardCatalog());

    @Test
    void goldenReplayReachesTheRecordedHash() throws IOException {
        // given
        var replay = ReplayFormat.parse(resource("/golden/m1-vanilla.replay"));
        // when
        var result = runner.run(replay, true);
        // then
        assertTrue(result.finalState().isOver());
        assertEquals(GOLDEN_HASH, Fnv1a64.hex(result.hash()));
    }

    @Test
    void recordedMatchesReplayToTheSameHashThroughText() {
        for (long seed = 0; seed < 25; seed++) {
            // given
            var played = RandomPlay.play(engine, seed, seed + 1000, _ -> {
            });
            // when
            var parsed = ReplayFormat.parse(ReplayFormat.write(played.replay()));
            var result = runner.run(parsed, true);
            // then
            assertEquals(played.replay(), parsed);
            assertEquals(played.state().hash(), result.hash());
            assertEquals(played.state().result(), result.finalState().result());
        }
    }

    @Test
    void replayIsDeterministic() {
        var replay = RandomPlay.play(engine, 5, 6, _ -> {
        }).replay();
        assertEquals(runner.run(replay).hash(), runner.run(replay).hash());
        assertTrue(runner.run(replay).eventCount() > replay.actions().size());
    }

    @Test
    void tamperedReplayFailsLoudly() {
        var replay = RandomPlay.play(engine, 5, 6, _ -> {
        }).replay();
        var actions = new ArrayList<>(replay.actions());
        actions.add(new Pass());
        var tampered = new Replay(replay.seed(), replay.deck0(), replay.deck1(), actions);
        assertThrows(IllegalActionException.class, () -> runner.run(tampered));
    }

    @Test
    void outcomeOfAReplayIsReproduced() {
        var played = RandomPlay.play(engine, 77, 78, _ -> {
        });
        Outcome expected = played.state().result().orElseThrow();
        assertEquals(expected, runner.run(played.replay()).finalState().result().orElseThrow());
    }

    private static String resource(String name) throws IOException {
        try (InputStream in = Objects.requireNonNull(ReplayRunnerTest.class.getResourceAsStream(name), name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
