package io.github.digitalsmile.gwent.roster.character;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.ai.agent.RandomAgent;
import io.github.digitalsmile.gwent.ai.policy.ActionFilter;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.host.match.MatchHost;
import io.github.digitalsmile.gwent.host.seat.CharacterOccupant;
import io.github.digitalsmile.gwent.host.seat.Seat;
import io.github.digitalsmile.gwent.roster.card.CardClassifier;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.replay.ReplayFormat;
import io.github.digitalsmile.gwent.rules.replay.ReplayRunner;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Every Character plays whole matches in a Character Seat on a Match Host (ADR 0099), with the search
/// (ADR 0103), from either Seat, against a random player on the other faction's starter: the match
/// ends, its replay reaches the live hash, and every action the Character took is one its Signature
/// rules allow.
@Tag("slow")
class CharactersPlayTest {

    /// The rules and the replays are checked, not the strength: a twentieth of each Budget.
    private static final double EFFORT = 0.05;

    @Test
    void everyCharacterPlaysWithinItsRulesFromEitherSeat() {
        var data = CardData.standard();
        var engine = new Engine(ScriptRegistry.standard(), data.pool());
        var decks = DeckPool.standard();
        var runner = new ReplayRunner(engine, data.pool());
        var failures = new ArrayList<String>();
        long seed = 100;
        for (var character : Roster.standard().all()) {
            var other = decks.factions().stream().filter(faction -> faction != character.faction()).findFirst()
                    .map(faction -> decks.of(faction).getFirst()).orElseThrow();
            for (var seat : Seat.values()) {
                seed++;
                var label = character.id() + " in the " + seat + " Seat (seed " + seed + ")";
                try {
                    var agent = character.agent(engine, seed, Dossier.EMPTY, EFFORT, null);
                    var audited = audited(character, agent, failures, label);
                    var mine = character.deck().deck(data.pool());
                    var theirs = other.deck(data.pool());
                    var setup = seat == Seat.FIRST ? new MatchSetup(RuleSet.STANDARD, seed, mine, theirs)
                            : new MatchSetup(RuleSet.STANDARD, seed, theirs, mine);
                    var host = MatchHost.builder(engine, setup)
                            .seat(seat, new CharacterOccupant(audited))
                            .seat(seat.other(), new CharacterOccupant(new RandomAgent(~seed)))
                            .audit(InvariantChecker::requireValid).start();
                    host.run(5_000);
                    assertTrue(host.over(), label);
                    var replay = ReplayFormat.parse(ReplayFormat.write(host.replay()));
                    assertEquals(host.hash(), runner.run(replay).hash(), label);
                } catch (RuntimeException | AssertionError e) {
                    failures.add(label + ": " + e);
                }
            }
        }
        assertEquals(List.of(), failures);
    }

    /// `agent`, with every action it takes checked against `character`'s Signature rules.
    private static Agent audited(CharacterProfile character, Agent agent, List<String> failures, String label) {
        var rules = ActionFilter.all(character.persona(Dossier.EMPTY, CardClassifier.standard()).filters());
        return (state, legal) -> {
            var action = agent.choose(state, legal);
            if (!rules.apply(state, state.activePlayer(), legal).contains(action)) {
                failures.add(label + ": " + action + " breaks a rule in round " + state.round());
            }
            return action;
        };
    }
}
