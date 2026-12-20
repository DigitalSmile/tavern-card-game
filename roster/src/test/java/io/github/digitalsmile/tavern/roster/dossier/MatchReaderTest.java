package io.github.digitalsmile.tavern.roster.dossier;

import io.github.digitalsmile.tavern.ai.agent.Agent;
import io.github.digitalsmile.tavern.ai.agent.LookaheadAgent;
import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.ai.match.HeadlessMatch;
import io.github.digitalsmile.tavern.ai.match.HeadlessMatch.Options;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.event.Event.RoundEnded;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// [MatchReader] against the replays of whole matches, every reading checked by walking the replay
/// again here.
@Tag("data")
class MatchReaderTest {

    /// A whole match of `deck0` against `deck1`, recorded.
    private static Replay play(Engine engine, long seed, Deck deck0, Deck deck1, Agent agent0, Agent agent1) {
        var setup = new MatchSetup(RuleSet.STANDARD, seed, deck0, deck1);
        return HeadlessMatch.play(engine, setup, agent0, agent1, Options.onCopies(Integer.MAX_VALUE)).replay();
    }

    /// What the reader must have seen of `player`, counted plainly.
    private record Expected(int margin, int mulligans, Map<Integer, Integer> passHands, int strongestUnit) {
    }

    private static Expected expected(Engine engine, CardCatalog catalog, Replay replay, int player) {
        var state = engine.newMatch(replay.setup(catalog)).state();
        int margin = 0;
        int mulligans = 0;
        int strongest = 0;
        var passes = new HashMap<Integer, Integer>();
        for (var action : replay.actions()) {
            boolean mine = state.activePlayer() == player;
            if (mine && state.phase() == Phase.MULLIGAN && action instanceof Mulligan) {
                mulligans++;
            }
            if (mine && state.phase() == Phase.PLAYING) {
                switch (action) {
                    case PlayCard(int id, var _, int _) -> strongest = Math.max(strongest, state.power(id));
                    case Pass _ -> passes.putIfAbsent(state.round(), state.zoneSize(player, Zone.HAND));
                    default -> {
                    }
                }
            }
            for (var event : engine.apply(state, action)) {
                if (event instanceof RoundEnded ended && ended.outcome().winner() == player) {
                    margin += player == 0 ? ended.score0() - ended.score1() : ended.score1() - ended.score0();
                }
            }
        }
        return new Expected(margin, mulligans, passes, strongest);
    }

    @Test
    void aVanillaMatchReadsAsItWasPlayed() {
        var engine = new Engine();
        var catalog = TestCards.standardCatalog();
        var reader = new MatchReader(engine, catalog);
        for (long seed = 1; seed <= 6; seed++) {
            var replay = play(engine, seed, TestCards.standardDeck0(), TestCards.standardDeck1(),
                    new LookaheadAgent(engine, seed), new RandomAgent(~seed));
            var end = engine.newMatch(replay.setup(catalog)).state();
            replay.actions().forEach(action -> engine.apply(end, action));
            for (int player = 0; player < 2; player++) {
                var read = reader.read(replay, player);
                var want = expected(engine, catalog, replay, player);
                var label = "seed " + seed + ", player " + player;
                assertEquals(end.result().orElseThrow(), read.result(), label);
                assertEquals(end.roundWins(player), read.roundWins(), label);
                assertEquals(end.roundWins(1 - player), read.opponentRoundWins(), label);
                assertEquals(player == 0 ? replay.deck0() : replay.deck1(), read.observation().decklist(), label);
                assertEquals(want.margin(), read.margin(), label);
                assertEquals(want.mulligans(), read.observation().mulligans().size(), label);
                assertEquals(want.passHands(), read.observation().passHands(), label);
                // vanilla units do nothing but stand: a turn gains exactly the power of the unit played
                assertEquals(want.strongestUnit(), read.observation().maxBurst(), label);
                assertTrue(read.observation().engines().size() <= 3 * end.round(), label);
            }
        }
    }

    @Test
    void theRosterDecksReadWithTheirScripts() {
        var data = CardData.standard();
        var engine = new Engine(ScriptRegistry.standard(), data.pool());
        var reader = new MatchReader(engine, data.pool());
        var pool = DeckPool.standard();
        for (int i = 0; i < 4; i++) {
            var mine = pool.of(Faction.NORTHERN_REALMS).get(i * 2);
            var theirs = pool.of(Faction.NILFGAARD).get(i * 2 + 1);
            var replay = play(engine, 40 + i, mine.deck(data.pool()), theirs.deck(data.pool()),
                    new RandomAgent(i), new RandomAgent(~i));
            var read = reader.read(replay, 0);
            var want = expected(engine, data.pool(), replay, 0);
            assertEquals(want.margin(), read.margin(), mine.id());
            assertEquals(want.passHands(), read.observation().passHands(), mine.id());
            assertEquals(DeckList.of(mine.deck(data.pool())), read.observation().decklist());
            assertTrue(read.observation().maxBurst() >= 0);
        }
    }
}
