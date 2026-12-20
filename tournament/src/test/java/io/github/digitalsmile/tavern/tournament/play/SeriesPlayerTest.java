package io.github.digitalsmile.tavern.tournament.play;

import io.github.digitalsmile.tavern.ai.agent.Agent;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.replay.ReplayRunner;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterChoices;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.tavern.tournament.lineup.DeckStrengths;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.Side;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Two Characters play a Series headless (game-flow 7.3, ADR 0166).
@Tag("data")
class SeriesPlayerTest {

    private static final CardData DATA = CardData.standard();
    private static final Engine ENGINE = new Engine(ScriptRegistry.standard(), DATA.pool());
    /// The Series' rules are checked, not the Characters' strength: a fiftieth of their Budgets.
    private static final SeriesPlayer PLAYER = new SeriesPlayer(ENGINE, CharacterLineups.standard(),
            new CharacterChoices(DeckStrengths.standard()), 0.02, null);

    @Test
    void aBestOfFivePlaysItsBansAndMatchesToAWinnerAndEachMatchReplays() {
        // given: Velerad (T4) against Zyvik (T2)
        var velerad = Roster.standard().find("velerad").orElseThrow();
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        // when
        var played = PLAYER.play(velerad, zyvik, SeriesFormat.BO5, 7);
        // then: one Ban each, a winner with three wins, a replay per Match that reaches its end again
        var series = played.series();
        assertEquals(1, series.banned(Side.A).size());
        assertEquals(1, series.banned(Side.B).size());
        assertTrue(series.over());
        assertEquals(3, series.wins(series.winner().orElseThrow()));
        var runner = new ReplayRunner(ENGINE, DATA.pool());
        for (var replay : played.replays()) {
            assertTrue(runner.run(replay).finalState().isOver(), "a replay plays its Match to the end");
        }
        // and a deck that won played no more
        var retired = new HashSet<String>();
        for (var match : series.matches()) {
            for (var side : Side.values()) {
                assertTrue(!retired.contains(match.deck(side)), match.deck(side) + " won before");
            }
            match.winner().ifPresent(side -> retired.add(match.deck(side)));
        }
    }

    @Test
    void theSameSeedPlaysTheSameSeries() {
        var a = Roster.standard().find("aldert-geert").orElseThrow();
        var b = Roster.standard().find("dodger").orElseThrow();
        var once = PLAYER.play(a, b, SeriesFormat.BO1, 3);
        var again = PLAYER.play(a, b, SeriesFormat.BO1, 3);
        assertEquals(once.series(), again.series());
        assertEquals(once.replays(), again.replays());
    }

    @Test
    void neighbouringMatchesAndSeriesHaveUnrelatedSeeds() {
        var seeds = new HashSet<Long>();
        IntStream.range(0, 10).forEach(index -> {
            seeds.add(MatchSeeds.of(1, index));
            seeds.add(MatchSeeds.of(2, index));
        });
        assertEquals(20, seeds.size());
        assertNotEquals(MatchSeeds.of(1, 0), MatchSeeds.of(1, 1));
        assertEquals(MatchSeeds.of(5, 2), MatchSeeds.of(5, 2));
    }

    @Test
    void anAgentsSeedComesFromItsMatchsAndItsSeat() {
        assertEquals(311, MatchSeeds.agent(10, Seat.FIRST));
        assertEquals(312, MatchSeeds.agent(10, Seat.SECOND));
        assertEquals(-30, MatchSeeds.agent(-1, Seat.FIRST));
    }

    @Test
    void theSeatsArePlayedByTheAgentsItIsGiven() {
        // given: Velerad (T4) passes every Round, Zyvik (T2) plays a unit whenever he can
        var velerad = Roster.standard().find("velerad").orElseThrow();
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var asked = new ArrayList<String>();
        Agent passes = (state, legal) -> legal.stream().filter(action -> action instanceof Action.EndMulligan
                || action instanceof Action.Pass).findFirst().orElse(legal.getFirst());
        Agent plays = (state, legal) -> {
            for (var kind : List.<Class<? extends Action>>of(Action.EndMulligan.class, Action.Choose.class,
                    Action.PlayCard.class, Action.EndTurn.class, Action.Pass.class)) {
                for (var action : legal) {
                    if (kind.isInstance(action)) {
                        return action;
                    }
                }
            }
            return legal.getFirst();
        };
        var player = new SeriesPlayer(ENGINE, CharacterLineups.standard(), new CharacterChoices(DeckStrengths.standard()),
                (character, seed, seat) -> {
                    asked.add(character.id() + " " + seed + " " + seat);
                    return character.id().equals("velerad") ? passes : plays;
                });
        // when
        var played = player.play(velerad, zyvik, SeriesFormat.BO3, 4);
        // then: Zyvik takes both Matches, each agent asked for on its Seat with its seed, the Seats changing
        assertEquals(Optional.of(Side.B), played.series().winner());
        assertEquals(2, played.series().wins(Side.B));
        long first = MatchSeeds.of(4, 0);
        long second = MatchSeeds.of(4, 1);
        assertEquals(List.of("velerad " + MatchSeeds.agent(first, Seat.FIRST) + " FIRST",
                "zyvik " + MatchSeeds.agent(first, Seat.SECOND) + " SECOND",
                "zyvik " + MatchSeeds.agent(second, Seat.FIRST) + " FIRST",
                "velerad " + MatchSeeds.agent(second, Seat.SECOND) + " SECOND"), asked);
    }
}
