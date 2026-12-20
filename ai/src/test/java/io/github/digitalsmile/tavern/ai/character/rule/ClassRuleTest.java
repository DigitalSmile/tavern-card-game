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
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/// The rules that read card classes, and the Flaw rules (ADR 0105), on hand-made positions. Player 0
/// is to act; its hand is a removal 3 (id 0), a boost 2 (id 1), a protecting special (id 2), a draw 1
/// (id 3) and a plain 8 (id 4).
class ClassRuleTest {

    private static final CardDef REMOVAL = card(701, CardType.UNIT, 3, Set.of());
    private static final CardDef BOOST = card(702, CardType.UNIT, 2, Set.of());
    private static final CardDef PROTECT = card(703, CardType.SPECIAL, 0, Set.of());
    private static final CardDef DRAW = card(704, CardType.UNIT, 1, Set.of());
    private static final CardDef PLAIN = card(705, CardType.UNIT, 8, Set.of());
    private static final CardDef ENGINE_UNIT = card(710, CardType.UNIT, 4, Set.of("order"));
    private static final CardDef GRACE_UNIT = card(711, CardType.UNIT, 4, Set.of("grace"));
    private static final CardDef LOCKER = card(712, CardType.UNIT, 2, Set.of("lock"));
    private static final CardDef SEIZER = card(713, CardType.UNIT, 2, Set.of("seize"));
    private static final CardClasses CLASSES = CardClasses.of(Map.of(701, Set.of(CardClass.REMOVAL),
            702, Set.of(CardClass.BOOST), 703, Set.of(CardClass.PROTECT), 704, Set.of(CardClass.DRAW),
            710, Set.of(CardClass.ENGINE), TestScripts.THUNDER.id(), Set.of(CardClass.REMOVAL, CardClass.PROTECT)));

    private static final Action PLAY_REMOVAL = new PlayCard(0, Row.MELEE, 0);
    private static final Action PLAY_BOOST = new PlayCard(1, Row.MELEE, 0);
    private static final Action PLAY_PROTECT = new PlaySpecial(2);
    private static final Action PLAY_DRAW = new PlayCard(3, Row.MELEE, 0);
    private static final Action PLAY_PLAIN = new PlayCard(4, Row.MELEE, 0);
    private static final Action LEADER = new UseLeader();
    private static final Action PASS = new Pass();
    private static final List<Action> LEGAL = List.of(PLAY_REMOVAL, PLAY_BOOST, PLAY_PROTECT, PLAY_DRAW, PLAY_PLAIN,
            LEADER, PASS);

    private static CardDef card(int id, CardType type, int power, Set<String> keywords) {
        return new CardDef(id, Faction.NORTHERN_REALMS, type, CardColor.BRONZE, Rarity.COMMON, power, 0, 5, List.of(),
                keywords, id, false, true);
    }

    /// The hand above, `own` on player 0's melee row (ids from 5) and `enemy` on player 1's.
    private static GameState position(List<CardDef> own, List<CardDef> enemy) {
        return Given.state().hand(0, REMOVAL, BOOST, PROTECT, DRAW, PLAIN).melee(0, own.toArray(CardDef[]::new))
                .melee(1, enemy.toArray(CardDef[]::new)).hand(1, unit(30, 1)).build();
    }

    @Test
    void anEngineIsAnsweredWithRemoval() {
        var rule = new AnswerEngines(CLASSES);
        assertEquals(List.of(PLAY_REMOVAL, LEADER), rule.allow(position(List.of(), List.of(ENGINE_UNIT)), 0, LEGAL));
        assertEquals(LEGAL, rule.allow(position(List.of(), List.of(PLAIN)), 0, LEGAL), "no engine, no answer");
        var locked = position(List.of(), List.of(ENGINE_UNIT));
        locked.addStatus(5, Status.LOCK);
        assertEquals(LEGAL, rule.allow(locked, 0, LEGAL), "a Locked engine is answered already");
        assertEquals(LEGAL, new AnswerEngines(CardClasses.NONE).allow(position(List.of(), List.of(ENGINE_UNIT)), 0,
                LEGAL), "without classes, nothing");
    }

    @Test
    void theRemovalPicksTheEngine() {
        // given: Thunder (removal, id 0) played; a plain 5 (id 1) and an engine (id 2) stand across
        Engine engine = TestScripts.engine();
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(1, unit(9, 5), ENGINE_UNIT).hand(1, unit(30, 1))
                .build();
        engine.apply(state, new PlaySpecial(0));
        var legal = engine.legalActions(state);
        // then
        assertEquals(List.of(new Choose(List.of(2))), new AnswerEngines(CLASSES).allow(state, 0, legal));
        assertEquals(List.of(new Choose(List.of(1))), new Grudge(Set.of(9)).allow(state, 0, legal), "the grudge");
        assertEquals(legal, new Grudge(Set.of()).allow(state, 0, legal));
    }

    @Test
    void theFirstEngineIsLocked() {
        var rule = new LockFirstEngine(CLASSES);
        var state = Given.state().hand(0, LOCKER, PLAIN).melee(1, ENGINE_UNIT).hand(1, unit(30, 1)).build();
        var legal = List.<Action>of(new PlayCard(0, Row.MELEE, 0), new PlayCard(1, Row.MELEE, 0), PASS);
        assertEquals(List.of(new PlayCard(0, Row.MELEE, 0)), rule.allow(state, 0, legal));
        state.addStatus(2, Status.LOCK);
        assertEquals(legal, rule.allow(state, 0, legal), "the engine is Locked: nothing left to lock first");
    }

    @Test
    void aGraceUnitIsBoostedFirst() {
        var rule = new BoostGraceFirst(CLASSES);
        assertEquals(List.of(PLAY_BOOST, LEADER), rule.allow(position(List.of(GRACE_UNIT), List.of()), 0, LEGAL));
        var reached = position(List.of(GRACE_UNIT), List.of());
        reached.setMarks(5, 1);
        assertEquals(LEGAL, rule.allow(reached, 0, LEGAL), "its Grace reached");
    }

    @Test
    void aDamagedAllyIsProtectedFirst() {
        var state = position(List.of(PLAIN), List.of());
        assertEquals(LEGAL, new ProtectFirst(CLASSES).allow(state, 0, LEGAL), "nobody hurt");
        state.setPower(5, 3);
        assertEquals(List.of(PLAY_PROTECT, LEADER), new ProtectFirst(CLASSES).allow(state, 0, LEGAL));
    }

    @Test
    void theWeakestAllyIsProtected() {
        // given: Thunder, here a protecting card, played; an own 5 (id 1), an own 2 (id 2), an enemy 1 (id 3)
        Engine engine = TestScripts.engine();
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(9, 5), unit(10, 2)).melee(1, unit(11, 1))
                .hand(1, unit(30, 1)).build();
        engine.apply(state, new PlaySpecial(0));
        // then
        assertEquals(List.of(new Choose(List.of(2))),
                new ProtectLowest(CLASSES).allow(state, 0, engine.legalActions(state)));
    }

    @Test
    void drawingComesFirst() {
        assertEquals(List.of(PLAY_DRAW, LEADER), new DrawFirst(CLASSES).allow(position(List.of(), List.of()), 0, LEGAL));
    }

    @Test
    void theLastAnswerWaitsForTheFinalRound() {
        var rule = new KeepAnswer(CLASSES);
        assertEquals(List.of(PLAY_BOOST, PLAY_PROTECT, PLAY_DRAW, PLAY_PLAIN, LEADER, PASS),
                rule.allow(position(List.of(), List.of()), 0, LEGAL));
        var last = Given.state().hand(0, REMOVAL).round(3, 0).build();
        assertEquals(LEGAL, rule.allow(last, 0, LEGAL));
        var two = Given.state().hand(0, REMOVAL, REMOVAL).build();
        assertEquals(LEGAL, rule.allow(two, 0, LEGAL), "one more to keep");
    }

    @Test
    void aRiposteRetakesTheTallest() {
        var rule = new Riposte();
        assertEquals(List.of(PLAY_PLAIN, LEADER), rule.allow(position(List.of(unit(9, 5)), List.of(unit(9, 7))), 0, LEGAL));
        assertEquals(LEGAL, rule.allow(position(List.of(unit(9, 5)), List.of(unit(9, 9))), 0, LEGAL), "none can");
        assertEquals(LEGAL, rule.allow(position(List.of(unit(9, 7)), List.of(unit(9, 5))), 0, LEGAL), "she leads");
    }

    @Test
    void greedWaitsForATarget() {
        var rule = new WaitForTarget("seize", 7);
        var state = Given.state().hand(0, SEIZER, PLAIN).melee(1, unit(9, 5)).build();
        var legal = List.<Action>of(new PlayCard(0, Row.MELEE, 0), new PlayCard(1, Row.MELEE, 0), PASS);
        assertEquals(List.of(new PlayCard(1, Row.MELEE, 0), PASS), rule.allow(state, 0, legal));
        state.setPower(2, 7);
        assertEquals(legal, rule.allow(state, 0, legal));
    }

    @Test
    void rulesLearnTheClasses() {
        assertEquals(new AnswerEngines(CLASSES), new AnswerEngines(CardClasses.NONE).knowing(CLASSES));
        assertEquals(new KeepAnswer(CLASSES), new KeepAnswer(CardClasses.NONE).knowing(CLASSES));
        assertEquals(new ProtectLowest(CLASSES), new ProtectLowest(CardClasses.NONE).knowing(CLASSES));
        var riposte = new Riposte();
        assertSame(riposte, riposte.knowing(CLASSES));
        var greed = new WaitForTarget("seize", 7);
        assertSame(greed, greed.knowing(CLASSES));
    }
}
