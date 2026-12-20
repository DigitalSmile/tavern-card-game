package io.github.digitalsmile.tavern.app.match;

import io.github.digitalsmile.tavern.ai.agent.RandomAgent;
import io.github.digitalsmile.tavern.ai.agent.Tier;
import io.github.digitalsmile.tavern.app.card.CardLooks;
import io.github.digitalsmile.tavern.app.i18n.CardNames;
import io.github.digitalsmile.tavern.app.i18n.Lexicon;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.GameState;

import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/// Matches for the match screen's tests: vanilla decks of synthetic cards (no dump needed) against a
/// random opponent, or the starter decks with their scripts.
public final class MatchFixture {

    private MatchFixture() {
    }

    /// A vanilla match, `TestCards`' standard decks, against a random agent.
    public static MatchSession vanilla(long seed) {
        var engine = new Engine();
        var setup = new MatchSetup(RuleSet.STANDARD, seed, TestCards.standardDeck0(), TestCards.standardDeck1());
        return new MatchSession(engine, setup, new RandomAgent(seed));
    }

    /// The starter decks with every script, against a random agent: orders, specials and choices.
    public static MatchSession starter(long seed) {
        return MatchSession.starter(CardData.standard(), new MatchConfig(seed, seed, Opponent.of(Tier.RANDOM), false));
    }

    /// The state of a new vanilla match as [#vanilla(long)] starts it, to set up by hand; the screen's
    /// functions read it through `Snapshot.of`.
    public static GameState vanillaState(long seed) {
        var setup = new MatchSetup(RuleSet.STANDARD, seed, TestCards.standardDeck0(), TestCards.standardDeck1());
        return new Engine().newMatch(setup).state();
    }

    /// The real state of a vanilla match played at random, as [#advance] plays it, until the first
    /// player is to act and `until` holds for the state and their legal actions.
    public static GameState playedState(long seed, BiPredicate<GameState, List<Action>> until) {
        var engine = new Engine();
        var state = vanillaState(seed);
        var human = new RandomAgent(seed ^ 0x5DEECE66DL);
        var ai = new RandomAgent(seed);
        for (int step = 0; step < 2000 && !state.isOver(); step++) {
            var legal = engine.legalActions(state);
            if (state.activePlayer() == 0 && until.test(state, legal)) {
                return state;
            }
            engine.apply(state, (state.activePlayer() == 0 ? human : ai).choose(state, legal));
        }
        throw new IllegalStateException("the match of seed " + seed + " never got there");
    }

    /// The first Seat's snapshot of `state`, its instance ids as aliases.
    public static Snapshot seen(GameState state) {
        return Snapshot.of(state, Viewer.FIRST);
    }

    /// `Card <id>` and no ability, for synthetic cards.
    public static CardNames names() {
        return new CardNames(id -> "Card " + id, _ -> "");
    }

    /// English texts and [#names()].
    public static Lexicon lexicon() {
        return new Lexicon(Texts.english(), names());
    }

    public static MatchController controller(MatchSession session) {
        return new MatchController(session, CardLooks.standard(), lexicon());
    }

    /// Plays `controller`'s match to its end, as [#finish(MatchController, int)] does.
    public static void finish(MatchController controller) {
        finish(controller, 2_000);
    }

    /// Plays at most `limit` of `controller`'s turns, fewer when the match ends first: each the AI's to
    /// work out and answer, as when a stand-in plays the player's Seat or a Characters' match is watched.
    public static void finish(MatchController controller, int limit) {
        for (int i = 0; i < limit && !controller.session().isOver(); i++) {
            var turn = controller.aiTurnIfDue().orElseThrow();
            controller.aiAnswered(turn.revision(), turn.search().get());
        }
    }

    /// Plays both seats at random until the human is to act and `until` holds for the legal actions;
    /// false when the match ends first.
    public static boolean advance(MatchSession session, Predicate<List<Action>> until, long seed) {
        var human = new RandomAgent(seed ^ 0x5DEECE66DL);
        for (int step = 0; step < 2000 && !session.isOver(); step++) {
            if (session.humanToAct()) {
                var legal = session.legalActions();
                if (until.test(legal)) {
                    return true;
                }
                session.play(human.pick(legal));
            } else {
                var turn = session.aiTurn();
                session.answer(turn.revision(), turn.search().get());
            }
        }
        return false;
    }
}
