package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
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
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.special;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters Characters' rules and Flaw rules (ADR 0116), on hand-made positions. Player 0 is to act.
class MonstersRulesTest {

    private static final CardDef TRIGGER = card(801, CardType.UNIT, 4, 5, Set.of());
    private static final CardDef REMOVAL = card(802, CardType.UNIT, 3, 5, Set.of());
    private static final CardDef PLAIN = card(803, CardType.UNIT, 8, 5, Set.of());
    private static final CardDef ENGINE_UNIT = card(804, CardType.UNIT, 4, 6, Set.of("order"));
    private static final CardDef CHEAP_ENGINE = card(805, CardType.UNIT, 3, 4, Set.of());
    private static final CardDef CHEAPEST_ENGINE = card(806, CardType.UNIT, 2, 4, Set.of());
    /// Thunder's script (damage a unit by 5) on a card with the keyword `consume`.
    private static final CardDef DEVOURER = card(TestScripts.THUNDER.id(), CardType.SPECIAL, 0, 5, Set.of("consume"));
    private static final CardClasses CLASSES = CardClasses.of(Map.of(801, Set.of(CardClass.TRIGGER),
            802, Set.of(CardClass.REMOVAL), 804, Set.of(CardClass.ENGINE), 805, Set.of(CardClass.ENGINE),
            806, Set.of(CardClass.ENGINE)));

    private static final Action FIRST_MELEE = new PlayCard(0, Row.MELEE, 0);
    private static final Action SECOND_MELEE = new PlayCard(1, Row.MELEE, 0);
    private static final Action THIRD_MELEE = new PlayCard(2, Row.MELEE, 0);
    private static final Action LEADER = new UseLeader();
    private static final Action PASS = new Pass();

    private final Engine engine = TestScripts.engine();

    private static CardDef card(int id, CardType type, int power, int provision, Set<String> keywords) {
        return new CardDef(id, Faction.MONSTERS, type, CardColor.BRONZE, Rarity.COMMON, power, 0, provision, List.of(),
                keywords, id, false, true);
    }

    /// `hand` in player 0's hand (ids from 0), `own` on its melee row and `enemy` on player 1's, who holds a
    /// card.
    private static Given position(List<CardDef> hand, List<CardDef> own, List<CardDef> enemy) {
        return Given.state().hand(0, hand.toArray(CardDef[]::new)).melee(0, own.toArray(CardDef[]::new))
                .melee(1, enemy.toArray(CardDef[]::new)).hand(1, unit(30, 1));
    }

    @Test
    void hisUnitsStackOnTheFullerRow() {
        // given: two hand units (ids 0, 1), two of his units on melee (2, 3), one on ranged (4)
        var state = Given.state().hand(0, unit(1, 3), unit(2, 4)).melee(0, unit(3, 2), unit(4, 2))
                .ranged(0, unit(5, 2)).hand(1, unit(30, 1)).build();
        var rangedOnly = new PlayCard(1, Row.RANGED, 0);
        var legal = List.<Action>of(FIRST_MELEE, new PlayCard(0, Row.RANGED, 1), rangedOnly, LEADER, PASS);
        // then: the first unit goes to melee; the second can only go to ranged, and still may
        assertEquals(List.of(FIRST_MELEE, rangedOnly, LEADER, PASS), new StackOneRow().allow(state, 0, legal));
        var even = Given.state().hand(0, unit(1, 3), unit(2, 4)).melee(0, unit(3, 2)).ranged(0, unit(5, 2))
                .hand(1, unit(30, 1)).build();
        assertEquals(legal, new StackOneRow().allow(even, 0, legal), "as many on both rows: both stay open");
    }

    @Test
    void heAlwaysPlaysHisStrongestCard() {
        var state = position(List.of(unit(1, 3), unit(2, 9), special(3)), List.of(), List.of()).build();
        var legal = List.<Action>of(FIRST_MELEE, SECOND_MELEE, new PlaySpecial(2), LEADER, PASS);
        assertEquals(List.of(SECOND_MELEE, LEADER, PASS), new PlayStrongest().allow(state, 0, legal));
        state.recordPlay(0, 2);
        assertEquals(List.of(SECOND_MELEE, LEADER, PASS), new PlayStrongest().allow(state, 0, legal),
                "every card, not only the first of a round");
        assertEquals(List.of(LEADER, PASS), new PlayStrongest().allow(state, 0, List.of(LEADER, PASS)));
    }

    @Test
    void hisTargetIsOneFixedPickOfTheLegalOnes() {
        // given: Thunder played; four units stand across both sides
        var given = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(9, 5), unit(10, 2))
                .melee(1, unit(11, 1), unit(12, 4)).hand(1, unit(30, 1));
        var state = given.build();
        engine.apply(state, new PlaySpecial(0));
        var legal = engine.legalActions(state);
        assertEquals(4, legal.size());
        // when
        var kept = new RandomTargets().allow(state, 0, legal);
        // then: one pick, the same on a copy and whatever the opponent's hand holds
        assertEquals(1, kept.size());
        assertTrue(legal.containsAll(kept));
        assertEquals(kept, new RandomTargets().allow(state.copy(), 0, legal));
        var otherHand = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(9, 5), unit(10, 2))
                .melee(1, unit(11, 1), unit(12, 4)).hand(1, unit(31, 7)).build();
        engine.apply(otherHand, new PlaySpecial(0));
        assertEquals(kept, new RandomTargets().allow(otherHand, 0, engine.legalActions(otherHand)), "no peeking");
        assertEquals(legal, new RandomTargets().allow(state, 1, legal), "not his question");
        // and: across turns the pick moves
        var picks = new HashSet<Action>();
        for (int turn = 1; turn <= 12; turn++) {
            var later = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(9, 5), unit(10, 2))
                    .melee(1, unit(11, 1), unit(12, 4)).hand(1, unit(30, 1)).turn(turn).build();
            engine.apply(later, new PlaySpecial(0));
            picks.addAll(new RandomTargets().allow(later, 0, engine.legalActions(later)));
        }
        assertTrue(picks.size() > 1, "a pick that never moves is not random: " + picks);
    }

    @Test
    void hisRowIsOneFixedPickToo() {
        var state = Given.state().hand(0, TestScripts.FROSTER).melee(1, unit(10, 2)).ranged(1, unit(12, 2))
                .hand(1, unit(13, 1)).build();
        var legal = engine.legalActions(state);
        assertEquals(legal, new RandomTargets().allow(state, 0, legal), "no question: nothing changes");
        engine.apply(state, new PlaySpecial(0));
        legal = engine.legalActions(state);
        assertEquals(2, legal.size());
        var kept = new RandomTargets().allow(state, 0, legal);
        assertEquals(1, kept.size());
        assertTrue(legal.containsAll(kept));
    }

    @Test
    void heNeverPassesBeforeThreeCards() {
        var rule = new NoPassBeforePlays(3);
        var state = position(List.of(unit(1, 3)), List.of(), List.of()).build();
        var legal = List.<Action>of(FIRST_MELEE, LEADER, PASS);
        assertEquals(List.of(FIRST_MELEE, LEADER), rule.allow(state, 0, legal));
        state.recordPlay(0, 1);
        state.recordPlay(0, 1);
        assertEquals(List.of(FIRST_MELEE, LEADER), rule.allow(state, 0, legal), "two are not three");
        state.recordPlay(0, 1);
        assertEquals(legal, rule.allow(state, 0, legal));
        assertThrows(IllegalArgumentException.class, () -> new NoPassBeforePlays(0));
    }

    @Test
    void hisLastTriggerWaitsForTheLastSay() {
        var rule = new KeepForLastSay(CLASSES);
        var legal = List.<Action>of(FIRST_MELEE, SECOND_MELEE, LEADER, PASS);
        var state = position(List.of(TRIGGER, PLAIN), List.of(), List.of()).build();
        assertEquals(List.of(SECOND_MELEE, LEADER, PASS), rule.allow(state, 0, legal));
        assertEquals(legal, rule.allow(position(List.of(TRIGGER, PLAIN), List.of(), List.of()).passed(1).build(), 0,
                legal), "the opponent passed: the last say is now");
        assertEquals(legal, rule.allow(position(List.of(TRIGGER, TRIGGER), List.of(), List.of()).build(), 0, legal),
                "one more to keep");
        var alone = List.<Action>of(FIRST_MELEE, LEADER, PASS);
        assertEquals(alone, rule.allow(position(List.of(TRIGGER), List.of(), List.of()).build(), 0, alone),
                "his last card");
        assertEquals(legal, new KeepForLastSay(CardClasses.NONE).allow(state, 0, legal), "without classes, nothing");
    }

    @Test
    void heConsumesTheLargest() {
        // given: a consuming card played; his 5 (id 1) and 8 (id 2), the enemy's 2 (id 3)
        var state = Given.state().hand(0, DEVOURER).melee(0, unit(9, 5), unit(10, 8)).melee(1, unit(11, 2))
                .hand(1, unit(30, 1)).build();
        engine.apply(state, new PlaySpecial(0));
        var legal = engine.legalActions(state);
        // then
        assertEquals(List.of(new Choose(List.of(2))), new ConsumeLargest().allow(state, 0, legal));
        var thunder = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(9, 5), unit(10, 8))
                .melee(1, unit(11, 2)).hand(1, unit(30, 1)).build();
        engine.apply(thunder, new PlaySpecial(0));
        assertEquals(legal, new ConsumeLargest().allow(thunder, 0, engine.legalActions(thunder)),
                "a card that does not consume");
        var even = Given.state().hand(0, DEVOURER).melee(0, unit(9, 5), unit(10, 5)).hand(1, unit(30, 1)).build();
        engine.apply(even, new PlaySpecial(0));
        var evenLegal = engine.legalActions(even);
        assertEquals(evenLegal, new ConsumeLargest().allow(even, 0, evenLegal), "all alike");
    }

    @Test
    void sheBanksHerSafetyMargin() {
        var rule = new PassAtMargin(8);
        var legal = List.<Action>of(FIRST_MELEE, LEADER, PASS);
        assertEquals(List.of(PASS), rule.allow(position(List.of(unit(1, 3)), List.of(unit(2, 13)),
                List.of(unit(3, 5))).build(), 0, legal));
        assertEquals(legal, rule.allow(position(List.of(unit(1, 3)), List.of(unit(2, 12)), List.of(unit(3, 5)))
                .build(), 0, legal), "seven ahead");
        assertEquals(legal, rule.allow(position(List.of(unit(1, 3)), List.of(unit(2, 13)), List.of(unit(3, 5)))
                .passed(1).build(), 0, legal), "the opponent passed");
        assertEquals(List.of(PASS), rule.allow(position(List.of(unit(1, 3)), List.of(unit(2, 13)),
                List.of(unit(3, 5))).round(3, 0).roundWins(1, 1).build(), 0, legal), "in any round");
        assertThrows(IllegalArgumentException.class, () -> new PassAtMargin(0));
    }

    @Test
    void sheNeverPassesFirstWhileHerEnginesTick() {
        var rule = new NoPassWhileEngines(CLASSES);
        var legal = List.<Action>of(FIRST_MELEE, LEADER, PASS);
        var ticking = position(List.of(PLAIN), List.of(ENGINE_UNIT), List.of()).build();
        assertEquals(List.of(FIRST_MELEE, LEADER), rule.allow(ticking, 0, legal));
        ticking.addStatus(1, Status.LOCK);
        assertEquals(legal, rule.allow(ticking, 0, legal), "a Locked engine does not tick");
        assertEquals(legal, rule.allow(position(List.of(PLAIN), List.of(ENGINE_UNIT), List.of()).passed(1).build(),
                0, legal), "the opponent passed first");
        assertEquals(legal, rule.allow(position(List.of(PLAIN), List.of(PLAIN), List.of(ENGINE_UNIT)).build(), 0,
                legal), "the enemy's engine is not hers");
        assertEquals(legal, new NoPassWhileEngines(CardClasses.NONE).allow(position(List.of(PLAIN),
                List.of(ENGINE_UNIT), List.of()).build(), 0, legal), "without classes, nothing");
    }

    @Test
    void sheHoldsAnAnswerToTheirLastCard() {
        var rule = new HoldAnswerToTheirLast(CLASSES);
        var legal = List.<Action>of(FIRST_MELEE, SECOND_MELEE, LEADER, PASS);
        assertEquals(List.of(SECOND_MELEE, LEADER, PASS),
                rule.allow(position(List.of(REMOVAL, PLAIN), List.of(), List.of()).build(), 0, legal));
        var spent = Given.state().hand(0, REMOVAL, PLAIN).build();
        assertEquals(legal, rule.allow(spent, 0, legal), "their last card is played");
        assertEquals(legal, rule.allow(position(List.of(REMOVAL, PLAIN), List.of(), List.of()).passed(1).build(), 0,
                legal), "they passed");
        assertEquals(legal, rule.allow(position(List.of(REMOVAL, REMOVAL), List.of(), List.of()).build(), 0, legal),
                "one more to hold");
    }

    @Test
    void herEnginesComeDownInOrder() {
        var rule = new EngineOrder(CLASSES);
        // given: engines of 6 (id 0), 4 (id 1, card 806) and 4 (id 2, card 805) provisions, and a plain card (id 3)
        var state = position(List.of(ENGINE_UNIT, CHEAPEST_ENGINE, CHEAP_ENGINE, PLAIN), List.of(), List.of()).build();
        var plain = new PlayCard(3, Row.MELEE, 0);
        var legal = List.<Action>of(FIRST_MELEE, SECOND_MELEE, THIRD_MELEE, plain, PASS);
        assertEquals(List.of(THIRD_MELEE, plain, PASS), rule.allow(state, 0, legal), "the fewest provisions, then the lowest id");
        state.moveCard(2, 0, Zone.GRAVEYARD);
        assertEquals(List.of(SECOND_MELEE, plain, PASS), rule.allow(state, 0, legal), "then the next");
        assertEquals(legal, new EngineOrder(CardClasses.NONE).allow(state, 0, legal), "without classes, nothing");
    }

    @Test
    void afterWinningRoundOneHeBleedsRoundTwo() {
        var rule = new BleedAfterWinning();
        var legal = List.<Action>of(FIRST_MELEE, LEADER, PASS);
        assertEquals(List.of(FIRST_MELEE, LEADER),
                rule.allow(position(List.of(PLAIN), List.of(), List.of()).round(2, 0).roundWins(1, 0).build(), 0, legal));
        assertEquals(legal, rule.allow(position(List.of(PLAIN), List.of(), List.of()).round(2, 0).roundWins(0, 1)
                .build(), 0, legal), "he lost round 1");
        assertEquals(legal, rule.allow(position(List.of(PLAIN), List.of(), List.of()).round(2, 0).roundWins(1, 1)
                .build(), 0, legal), "a drawn round 1");
        assertEquals(legal, rule.allow(position(List.of(PLAIN), List.of(), List.of()).build(), 0, legal), "round 1");
        assertEquals(legal, rule.allow(position(List.of(PLAIN), List.of(), List.of()).round(2, 0).roundWins(1, 0)
                .passed(1).build(), 0, legal), "the opponent passed");
    }

    @Test
    void rulesLearnTheClasses() {
        assertEquals(new KeepForLastSay(CLASSES), new KeepForLastSay(CardClasses.NONE).knowing(CLASSES));
        assertEquals(new NoPassWhileEngines(CLASSES), new NoPassWhileEngines(CardClasses.NONE).knowing(CLASSES));
        assertEquals(new HoldAnswerToTheirLast(CLASSES), new HoldAnswerToTheirLast(CardClasses.NONE).knowing(CLASSES));
        assertEquals(new EngineOrder(CLASSES), new EngineOrder(CardClasses.NONE).knowing(CLASSES));
        var strongest = new PlayStrongest();
        assertSame(strongest, strongest.knowing(CLASSES));
        var random = new RandomTargets();
        assertSame(random, random.knowing(CLASSES));
    }
}
