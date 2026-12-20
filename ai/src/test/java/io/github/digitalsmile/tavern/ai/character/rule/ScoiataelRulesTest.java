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
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// The Scoia'tael Characters' rules (ADR 0116) on hand-made positions. Player 0 is to act; the class
/// rules' hand is a removal 3 (id 0), an engine 2 (id 1), a mover 4 (id 2), a plain special (id 3) and a
/// plain 8 (id 4).
class ScoiataelRulesTest {

    private static final CardDef REMOVAL = card(801, CardType.UNIT, 3, List.of());
    private static final CardDef ENGINE = card(802, CardType.UNIT, 2, List.of());
    private static final CardDef MOVER = card(803, CardType.UNIT, 4, List.of());
    private static final CardDef SPECIAL = card(804, CardType.SPECIAL, 0, List.of());
    private static final CardDef PLAIN = card(805, CardType.UNIT, 8, List.of());
    private static final CardDef ELF = card(810, CardType.UNIT, 4, List.of("Elf", "Soldier"));
    private static final CardDef DWARF = card(811, CardType.UNIT, 4, List.of("Dwarf"));
    private static final CardDef TRAP = card(812, CardType.ARTIFACT, 0, List.of("Trap"));
    private static final CardClasses CLASSES = CardClasses.of(Map.of(801, Set.of(CardClass.REMOVAL),
            802, Set.of(CardClass.ENGINE), 803, Set.of(CardClass.MOVE), TestScripts.THUNDER.id(),
            Set.of(CardClass.REMOVAL), TestScripts.SCOUT.id(), Set.of(CardClass.MOVE)));

    private static final Action PLAY_REMOVAL = new PlayCard(0, Row.MELEE, 0);
    private static final Action PLAY_ENGINE = new PlayCard(1, Row.MELEE, 0);
    private static final Action PLAY_MOVER = new PlayCard(2, Row.MELEE, 0);
    private static final Action PLAY_SPECIAL = new PlaySpecial(3);
    private static final Action PLAY_PLAIN = new PlayCard(4, Row.MELEE, 0);
    private static final Action LEADER = new UseLeader();
    private static final Action PASS = new Pass();
    private static final List<Action> LEGAL = List.of(PLAY_REMOVAL, PLAY_ENGINE, PLAY_MOVER, PLAY_SPECIAL, PLAY_PLAIN,
            LEADER, PASS);

    private final Engine engine = TestScripts.engine();

    private static CardDef card(int id, CardType type, int power, List<String> categories) {
        return new CardDef(id, Faction.SCOIATAEL, type, CardColor.BRONZE, Rarity.COMMON, power, 0, 5, categories,
                Set.of(), id, false, true);
    }

    /// The hand above; `own` on player 0's melee row (ids from 5), `enemy` on player 1's melee row and
    /// `enemyRanged` on its ranged row.
    private static GameState position(List<CardDef> own, List<CardDef> enemy, List<CardDef> enemyRanged) {
        return Given.state().hand(0, REMOVAL, ENGINE, MOVER, SPECIAL, PLAIN).melee(0, own.toArray(CardDef[]::new))
                .melee(1, enemy.toArray(CardDef[]::new)).ranged(1, enemyRanged.toArray(CardDef[]::new))
                .hand(1, unit(30, 1)).build();
    }

    private static List<Action> without(Action... left) {
        return LEGAL.stream().filter(action -> !List.of(left).contains(action)).toList();
    }

    @Test
    void elihalPlaysToTheEmptierRow() {
        var rule = new BalanceRows();
        var state = Given.state().hand(0, PLAIN, SPECIAL).melee(0, unit(9, 1), unit(10, 1)).ranged(0, unit(11, 1))
                .hand(1, unit(30, 1)).build();
        var toMelee = new PlayCard(0, Row.MELEE, 0);
        var toRanged = new PlayCard(0, Row.RANGED, 1);
        var legal = List.of(toMelee, toRanged, new PlaySpecial(1), LEADER, PASS);
        assertEquals(List.of(toRanged, new PlaySpecial(1), LEADER, PASS), rule.allow(state, 0, legal));
        assertEquals(List.of(toMelee, new PlaySpecial(1), PASS), rule.allow(state, 0,
                List.of(toMelee, new PlaySpecial(1), PASS)), "the card cannot go to the emptier row");
        var even = Given.state().hand(0, PLAIN).melee(0, unit(9, 1)).ranged(0, unit(11, 1)).hand(1, unit(30, 1))
                .build();
        assertEquals(legal, rule.allow(even, 0, legal), "balanced already");
    }

    @Test
    void elihalPlacesAUnitFromTheDeckOnTheEmptierRow() {
        var state = Given.state().deck(0, PLAIN).melee(0, unit(9, 1)).hand(1, unit(30, 1)).build();
        state.setPendingChoice(new PendingChoice(0, List.of(Row.MELEE.ordinal(), Row.RANGED.ordinal()), 0,
                PendingChoice.PLACE_ROW, Zone.DECK, 0, 1, List.of(), ChoiceKind.ROW));
        var melee = new Choose(List.of(Row.MELEE.ordinal()));
        var ranged = new Choose(List.of(Row.RANGED.ordinal()));
        assertEquals(List.of(ranged), new BalanceRows().allow(state, 0, List.of(melee, ranged)));
    }

    @Test
    void willisOpensWithAnEngine() {
        var rule = new OpenWithEngine(CLASSES);
        var state = position(List.of(), List.of(), List.of());
        assertEquals(List.of(PLAY_ENGINE, LEADER), rule.allow(state, 0, LEGAL));
        assertEquals(LEGAL, new OpenWithEngine(CardClasses.NONE).allow(state, 0, LEGAL), "without classes, nothing");
        assertEquals(without(PLAY_ENGINE), rule.allow(state, 0, without(PLAY_ENGINE)), "no engine to play");
        state.recordPlay(0, PLAIN.id());
        assertEquals(LEGAL, rule.allow(state, 0, LEGAL), "the round is open");
    }

    @Test
    void fergusNeverBleedsRoundTwo() {
        var rule = new NoBleed();
        var up = Given.state().hand(0, PLAIN).hand(1, unit(30, 1)).round(2, 0).roundWins(1, 0).build();
        assertEquals(List.of(PASS), rule.allow(up, 0, LEGAL));
        var passed = Given.state().hand(0, PLAIN).hand(1, unit(30, 1)).round(2, 0).roundWins(1, 0).passed(1).build();
        assertEquals(LEGAL, rule.allow(passed, 0, LEGAL), "their pass: the round takes the match");
        var down = Given.state().hand(0, PLAIN).hand(1, unit(30, 1)).round(2, 0).roundWins(0, 1).build();
        assertEquals(LEGAL, rule.allow(down, 0, LEGAL));
        var drawn = Given.state().hand(0, PLAIN).hand(1, unit(30, 1)).round(2, 0).roundWins(1, 1).build();
        assertEquals(LEGAL, rule.allow(drawn, 0, LEGAL), "a drawn round 1");
        assertEquals(LEGAL, rule.allow(position(List.of(), List.of(), List.of()), 0, LEGAL), "round 1");
    }

    @Test
    void finneasAnswersDamageWithDamage() {
        var rule = new AnswerDamage(CLASSES);
        var hurt = position(List.of(unit(9, 5)), List.of(unit(10, 5)), List.of());
        hurt.setPower(5, 2);
        assertEquals(List.of(PLAY_REMOVAL, LEADER), rule.allow(hurt, 0, LEGAL));
        assertEquals(without(PLAY_REMOVAL), rule.allow(hurt, 0, without(PLAY_REMOVAL)), "no removal to play");
        assertEquals(LEGAL, new AnswerDamage(CardClasses.NONE).allow(hurt, 0, LEGAL));
        hurt.setPower(6, 4);
        assertEquals(LEGAL, rule.allow(hurt, 0, LEGAL), "as hurt as the opponent");
        assertEquals(LEGAL, rule.allow(position(List.of(unit(9, 5)), List.of(), List.of()), 0, LEGAL), "nobody hurt");
    }

    @Test
    void finneasRemovalHitsTheWeakestEnemy() {
        // given: Thunder (removal, id 0) played; an own 1 (id 1), an enemy 5 (id 2), an enemy 2 (id 3)
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(9, 1)).melee(1, unit(10, 5), unit(11, 2))
                .hand(1, unit(30, 1)).build();
        engine.apply(state, new PlaySpecial(0));
        var legal = engine.legalActions(state);
        // then
        assertEquals(List.of(new Choose(List.of(3))), new RemoveLowest(CLASSES).allow(state, 0, legal));
        assertEquals(legal, new RemoveLowest(CardClasses.NONE).allow(state, 0, legal));
        assertEquals(LEGAL, new RemoveLowest(CLASSES).allow(position(List.of(), List.of(), List.of()), 0, LEGAL),
                "no question");
    }

    @Test
    void ottoKeepsRemovalUntilThePlayerLeads() {
        var rule = new ReactiveRemoval(CLASSES);
        assertEquals(without(PLAY_REMOVAL), rule.allow(position(List.of(), List.of(), List.of()), 0, LEGAL), "even");
        assertEquals(without(PLAY_REMOVAL), rule.allow(position(List.of(unit(9, 5)), List.of(unit(10, 3)), List.of()),
                0, LEGAL), "he leads");
        assertEquals(LEGAL, rule.allow(position(List.of(unit(9, 3)), List.of(unit(10, 5)), List.of()), 0, LEGAL));
        assertEquals(LEGAL, new ReactiveRemoval(CardClasses.NONE).allow(position(List.of(), List.of(), List.of()), 0,
                LEGAL));
    }

    @Test
    void patrickMovesFromTheFullestRow() {
        var rule = new MoveFromFullestRow(CLASSES);
        var full = position(List.of(), List.of(unit(10, 2), unit(11, 2)), List.of(unit(12, 2)));
        assertEquals(List.of(PLAY_MOVER, LEADER), rule.allow(full, 0, LEGAL));
        assertEquals(without(PLAY_MOVER), rule.allow(full, 0, without(PLAY_MOVER)), "nothing moves");
        assertEquals(LEGAL, new MoveFromFullestRow(CardClasses.NONE).allow(full, 0, LEGAL));
        var even = position(List.of(), List.of(unit(10, 2)), List.of(unit(12, 2)));
        assertEquals(LEGAL, rule.allow(even, 0, LEGAL), "no row stands out");
    }

    @Test
    void patricksMoverPicksFromTheFullestRow() {
        // given: Scout (moves an enemy, id 0) played; enemy 2s on melee (ids 1, 2), an enemy 5 on ranged (id 3)
        var state = Given.state().hand(0, TestScripts.SCOUT).melee(1, unit(10, 2), unit(11, 2)).ranged(1, unit(12, 5))
                .hand(1, unit(30, 1)).build();
        engine.apply(state, new PlayCard(0, Row.MELEE, 0));
        var legal = engine.legalActions(state);
        // then
        assertEquals(List.of(new Choose(List.of(1)), new Choose(List.of(2))),
                new MoveFromFullestRow(CLASSES).allow(state, 0, legal));
        assertEquals(legal, new MoveFromFullestRow(CardClasses.NONE).allow(state, 0, legal));
    }

    @Test
    void patricksRowMoverTakesTheFullestRow() {
        var state = position(List.of(), List.of(unit(10, 2), unit(11, 2)), List.of(unit(12, 2)));
        var melee = new Choose(List.of(new RowRef(1, Row.MELEE).code()));
        var ranged = new Choose(List.of(new RowRef(1, Row.RANGED).code()));
        state.setPendingChoice(new PendingChoice(0, List.of(melee.selection().getFirst(), ranged.selection().getFirst()),
                2, 0, Zone.HAND, 0, 1, List.of(), ChoiceKind.ROW));
        assertEquals(List.of(melee), new MoveFromFullestRow(CLASSES).allow(state, 0, List.of(melee, ranged)));
        state.setPendingChoice(new PendingChoice(0, List.of(melee.selection().getFirst(), ranged.selection().getFirst()),
                4, 0, Zone.HAND, 0, 1, List.of(), ChoiceKind.ROW));
        assertEquals(List.of(melee, ranged), new MoveFromFullestRow(CLASSES).allow(state, 0, List.of(melee, ranged)),
                "a card that moves nothing");
    }

    @Test
    void vimmeNeverGoesDownACard() {
        var rule = new NoCardDown();
        var passed = Given.state().hand(0, PLAIN).hand(1, unit(30, 1)).passed(1).build();
        assertEquals(List.of(PASS), rule.allow(passed, 0, LEGAL));
        var playing = Given.state().hand(0, PLAIN).hand(1, unit(30, 1)).build();
        assertEquals(LEGAL, rule.allow(playing, 0, LEGAL), "they still play");
        var last = Given.state().hand(0, PLAIN).hand(1, unit(30, 1)).passed(1).round(3, 0).roundWins(1, 1).build();
        assertEquals(LEGAL, rule.allow(last, 0, LEGAL), "the round decides the match");
        var atStake = Given.state().hand(0, PLAIN).hand(1, unit(30, 1)).passed(1).round(2, 0).roundWins(0, 1).build();
        assertEquals(LEGAL, rule.allow(atStake, 0, LEGAL), "one round from losing");
    }

    @Test
    void cedricNeverPassesHoldingATrap() {
        var rule = new NoPassHolding("Trap");
        var state = Given.state().hand(0, TRAP, PLAIN).hand(1, unit(30, 1)).build();
        var setTrap = new PlayCard(0, Row.MELEE, 0);
        var plain = new PlayCard(1, Row.MELEE, 0);
        assertEquals(List.of(setTrap, plain), rule.allow(state, 0, List.of(setTrap, plain, PASS)));
        assertEquals(List.of(plain, PASS), rule.allow(state, 0, List.of(plain, PASS)), "the trap cannot be played");
        assertThrows(IllegalArgumentException.class, () -> new NoPassHolding(" "));
    }

    @Test
    void chireadanBringsANewCategory() {
        var rule = new NewCategoryFirst();
        var state = Given.state().hand(0, ELF, DWARF, SPECIAL).melee(0, ELF).hand(1, unit(30, 1)).build();
        var elf = new PlayCard(0, Row.MELEE, 0);
        var dwarf = new PlayCard(1, Row.MELEE, 0);
        var special = new PlaySpecial(2);
        var legal = List.of(elf, dwarf, special, LEADER, PASS);
        assertEquals(List.of(dwarf, LEADER), rule.allow(state, 0, legal));
        state.addCategory(3, "Dwarf");
        assertEquals(legal, rule.allow(state, 0, legal), "an infused Dwarf stands already");
        var bare = Given.state().hand(0, ELF, DWARF, SPECIAL).hand(1, unit(30, 1)).build();
        assertEquals(List.of(elf, dwarf, LEADER), rule.allow(bare, 0, legal), "an empty board: any category is new");
    }

    @Test
    void cecilBleedsToThePassPoint() {
        var rule = new BleedToPassPoint(6);
        var many = Given.state().hand(0, PLAIN).round(2, 0).roundWins(1, 0);
        var few = Given.state().hand(0, PLAIN).round(2, 0).roundWins(1, 0);
        for (int i = 0; i < 7; i++) {
            many.hand(1, unit(30 + i, 1));
            few.hand(1, unit(30 + i, 1));
        }
        assertEquals(without(PASS), rule.allow(many.build(), 0, LEGAL), "seven cards: he bleeds on");
        assertEquals(List.of(PASS), new BleedToPassPoint(7).allow(few.build(), 0, LEGAL), "down to the point");
        var passed = Given.state().hand(0, PLAIN).hand(1, unit(30, 1)).round(2, 0).roundWins(1, 0).passed(1).build();
        assertEquals(LEGAL, rule.allow(passed, 0, LEGAL), "they passed");
        assertEquals(LEGAL, rule.allow(position(List.of(), List.of(), List.of()), 0, LEGAL), "round 1");
        assertThrows(IllegalArgumentException.class, () -> new BleedToPassPoint(-1));
    }

    @Test
    void cecilBuildsTheArmoredUnit() {
        // given: Thunder, here a boost, played; own 3 with 2 armor (id 1), own 5 with 2 armor (id 2), own 9
        // (id 3), an enemy 4 (id 4)
        var boosts = CardClasses.of(Map.of(TestScripts.THUNDER.id(), Set.of(CardClass.BOOST)));
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(9, 3), unit(10, 5), unit(11, 9))
                .melee(1, unit(12, 4)).hand(1, unit(30, 1)).build();
        state.setArmor(1, 2);
        state.setArmor(2, 2);
        engine.apply(state, new PlaySpecial(0));
        var legal = engine.legalActions(state);
        // then
        assertEquals(List.of(new Choose(List.of(2)), new Choose(List.of(4))), new BuildOne(boosts).allow(state, 0, legal));
        assertEquals(legal, new BuildOne(CardClasses.NONE).allow(state, 0, legal), "Thunder gives no armor");
        assertEquals(legal, new BuildOne(CLASSES).allow(state, 0, legal), "here a removal");
    }

    @Test
    void rulesLearnTheClasses() {
        assertEquals(new OpenWithEngine(CLASSES), new OpenWithEngine(CardClasses.NONE).knowing(CLASSES));
        assertEquals(new AnswerDamage(CLASSES), new AnswerDamage(CardClasses.NONE).knowing(CLASSES));
        assertEquals(new MoveFromFullestRow(CLASSES), new MoveFromFullestRow(CardClasses.NONE).knowing(CLASSES));
        assertEquals(new RemoveLowest(CLASSES), new RemoveLowest(CardClasses.NONE).knowing(CLASSES));
        assertEquals(new ReactiveRemoval(CLASSES), new ReactiveRemoval(CardClasses.NONE).knowing(CLASSES));
        assertEquals(new BuildOne(CLASSES), new BuildOne(CardClasses.NONE).knowing(CLASSES));
        var balance = new BalanceRows();
        assertSame(balance, balance.knowing(CLASSES));
        var bleed = new BleedToPassPoint(6);
        assertSame(bleed, bleed.knowing(CLASSES));
    }
}
