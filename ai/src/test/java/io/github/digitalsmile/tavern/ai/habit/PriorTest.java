package io.github.digitalsmile.tavern.ai.habit;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestScripts;
import io.github.digitalsmile.tavern.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PriorTest {

    private static final CardDef ENGINE_UNIT = card(31, CardType.UNIT, CardColor.BRONZE, 3, 5, Set.of("cooldown"));
    private static final CardDef GOLD = card(32, CardType.UNIT, CardColor.GOLD, 9, 10, Set.of());

    private static CardDef card(int id, CardType type, CardColor color, int power, int provision, Set<String> keywords) {
        return new CardDef(id, Faction.NORTHERN_REALMS, type, color, Rarity.COMMON, power, 0, provision, List.of(),
                keywords, id, false, true);
    }

    private static Lean lean(Move move, CardTest card, double weight) {
        return new Lean(move, card, weight);
    }

    private static CardTest keyword(String word) {
        return new CardTest(Set.of(word), Set.of(), Optional.empty(), Optional.empty());
    }

    @Test
    void withoutHabitsEveryActionIsNeutral() {
        var state = Given.state().hand(0, ENGINE_UNIT, GOLD).build();
        var actions = List.<Action>of(new PlayCard(0, Row.MELEE, 0), new PlayCard(1, Row.MELEE, 0), new Pass());
        assertTrue(Prior.NONE.neutral());
        assertArrayEquals(new double[]{0.5, 0.5, 0.5}, Prior.NONE.scores(state, actions));
    }

    @Test
    void aPlayLeanLiftsTheCardsItNames() {
        var state = Given.state().hand(0, ENGINE_UNIT, GOLD).build();
        var prior = Prior.of(List.of(new Habit("Cooldown engines first",
                List.of(lean(Move.PLAY, keyword("cooldown"), 0.4)))));
        var scores = prior.scores(state, List.of(new PlayCard(0, Row.MELEE, 0), new PlayCard(1, Row.MELEE, 0),
                new Pass()));
        assertArrayEquals(new double[]{0.9, 0.5, 0.5}, scores, 1e-9);
    }

    @Test
    void leansAddUpAndTheScoreIsClamped() {
        var state = Given.state().hand(0, ENGINE_UNIT, GOLD).build();
        var gold = new CardTest(Set.of(), Set.of(), Optional.of(CardColor.GOLD), Optional.empty());
        var prior = Prior.of(List.of(
                new Habit("Golds last", List.of(lean(Move.PLAY, gold, -0.4), lean(Move.PLAY, gold, -0.4))),
                new Habit("Engines", List.of(lean(Move.PLAY, keyword("cooldown"), 0.4),
                        lean(Move.PLAY, CardTest.ANY, 0.3)))));
        var scores = prior.scores(state, List.of(new PlayCard(0, Row.MELEE, 0), new PlayCard(1, Row.MELEE, 0)));
        assertArrayEquals(new double[]{1, 0}, scores, 1e-9);
    }

    @Test
    void aLeanHoldsInItsRoundsOnly() {
        var state = Given.state().hand(0, GOLD).round(2, 0).build();
        var gold = new CardTest(Set.of(), Set.of(), Optional.of(CardColor.GOLD), Optional.empty());
        var early = Prior.of(List.of(new Habit("Golds last", List.of(new Lean(Move.PLAY, gold, Set.of(1), -0.4)))));
        var late = Prior.of(List.of(new Habit("Golds in 2", List.of(new Lean(Move.PLAY, gold, Set.of(2), 0.2)))));
        var play = List.<Action>of(new PlayCard(0, Row.MELEE, 0));
        assertArrayEquals(new double[]{0.5}, early.scores(state, play), 1e-9);
        assertArrayEquals(new double[]{0.7}, late.scores(state, play), 1e-9);
    }

    @Test
    void efficiencyRanksTheHandsUnitsByPointsPerProvision() {
        // given: 3 for 5 (0.6), 9 for 10 (0.9), a 2 for 4 (0.5)
        var state = Given.state().hand(0, ENGINE_UNIT, GOLD, unit(33, 2)).build();
        var prior = Prior.of(List.of(new Habit("Highest points per provision first",
                List.of(lean(Move.EFFICIENT, CardTest.ANY, 0.5)))));
        var scores = prior.scores(state, List.of(new PlayCard(0, Row.MELEE, 0), new PlayCard(1, Row.MELEE, 0),
                new PlayCard(2, Row.MELEE, 0), new Pass()));
        assertEquals(0.5 + 0.5 * 0.25, scores[0], 1e-9);
        assertEquals(1.0, scores[1], 1e-9);
        assertEquals(0.5, scores[2], 1e-9);
        assertEquals(0.5, scores[3], 1e-9);
    }

    @Test
    void leaderPassAndTargetLeans() {
        // given: Thunder's target pending between an own 5 (id 1) and an enemy 5 (id 2)
        Engine engine = TestScripts.engine();
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(1, 5)).melee(1, unit(2, 5))
                .hand(1, unit(9, 1)).build();
        engine.apply(state, new PlaySpecial(0));
        var prior = Prior.of(List.of(new Habit("Hit them", List.of(lean(Move.TARGET_ENEMY, CardTest.ANY, 0.3),
                lean(Move.TARGET_ALLY, CardTest.ANY, -0.3), lean(Move.LEADER, CardTest.ANY, 0.1),
                lean(Move.PASS, CardTest.ANY, -0.2)))));
        var scores = prior.scores(state, List.of(new Choose(List.of(1)), new Choose(List.of(2)), new UseLeader(),
                new Pass()));
        assertArrayEquals(new double[]{0.2, 0.8, 0.6, 0.3}, scores, 1e-9);
    }

    @Test
    void aLeanWeighsMinusOneToOne() {
        assertThrows(IllegalArgumentException.class, () -> lean(Move.PLAY, CardTest.ANY, 1.5));
        assertThrows(IllegalArgumentException.class, () -> lean(Move.PLAY, CardTest.ANY, Double.NaN));
    }

    @Test
    void movesHaveTheirWords() {
        for (var move : Move.values()) {
            assertEquals(move, Move.parse(move.word()));
        }
        assertEquals(Move.TARGET_ENEMY, Move.parse("target-enemy"));
        assertThrows(IllegalArgumentException.class, () -> Move.parse("dance"));
    }
}
