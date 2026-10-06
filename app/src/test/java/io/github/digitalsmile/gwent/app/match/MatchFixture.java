package io.github.digitalsmile.gwent.app.match;

import io.github.digitalsmile.gwent.ai.agent.RandomAgent;
import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.app.card.CardLooks;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.i18n.Lexicon;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.engine.MatchSetup;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;

import java.util.List;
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
        return MatchSession.starter(CardData.standard(), new MatchConfig(seed, seed, Tier.RANDOM, false));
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
                session.play(human.choose(session.state().copy(), legal));
            } else {
                session.play(session.aiTurn().search().get());
            }
        }
        return false;
    }
}
