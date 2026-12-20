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
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.special;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Skellige Characters' rules (ADR 0116) on hand-made positions. Player 0 is to act; unless a test
/// builds its own, its hand is a 3 (id 0, 4 provisions), a gold 9 (id 1, 10 provisions), a gold 5 (id 2,
/// 8 provisions) and a special card (id 3, 5 provisions), with one unit a side on the melee rows.
class SkelligeRulesTest {

    private static final Action WEAK = new PlayCard(0, Row.MELEE, 0);
    private static final Action BIG_GOLD = new PlayCard(1, Row.MELEE, 0);
    private static final Action SMALL_GOLD = new PlayCard(2, Row.RANGED, 0);
    private static final Action SPECIAL = new PlaySpecial(3);
    private static final Action LEADER = new UseLeader();
    private static final Action PASS = new Pass();
    private static final List<Action> LEGAL = List.of(WEAK, BIG_GOLD, SMALL_GOLD, SPECIAL, LEADER, PASS);

    private static final CardDef WOUNDER = unit(801, 9);
    private static final CardDef PLAIN = unit(802, 6);
    private static final CardClasses CLASSES = CardClasses.of(Map.of(801, Set.of(CardClass.WOUND),
            TestScripts.THUNDER.id(), Set.of(CardClass.REMOVAL)));

    private final Engine engine = TestScripts.engine();

    private static CardDef gold(int id, int power, int provision) {
        return unit(id, power, Faction.NORTHERN_REALMS, CardColor.GOLD, provision);
    }

    /// The hand above, `own` and `enemy` on the melee rows (ids 4 and 5), and a card in the enemy's hand.
    private static Given position(int own, int enemy) {
        return Given.state().hand(0, unit(1, 3), gold(2, 9, 10), gold(3, 5, 8), special(4))
                .melee(0, unit(5, own)).melee(1, unit(6, enemy)).hand(1, unit(20, 2));
    }

    private static List<Action> without(Action... left) {
        return LEGAL.stream().filter(action -> !List.of(left).contains(action)).toList();
    }

    @Test
    void behindHeNeverPasses() {
        var rule = new NeverPassBehind(0);
        assertEquals(without(PASS), rule.allow(position(3, 5).build(), 0, LEGAL));
        assertEquals(without(PASS), rule.allow(position(3, 5).round(3, 0).build(), 0, LEGAL), "every round");
        assertEquals(LEGAL, rule.allow(position(5, 5).build(), 0, LEGAL), "level");
        assertEquals(LEGAL, rule.allow(position(7, 5).build(), 0, LEGAL), "ahead");
        var empty = Given.state().melee(0, unit(5, 3)).melee(1, unit(6, 5)).hand(1, unit(20, 2)).build();
        assertEquals(LEGAL, rule.allow(empty, 0, LEGAL), "no card left to hold");
        assertEquals(List.of(PASS), rule.allow(position(3, 5).build(), 0, List.of(PASS)), "nothing else to do");
    }

    @Test
    void roundOneIsNeverConceded() {
        var rule = new NeverPassBehind(1);
        assertEquals(without(PASS), rule.allow(position(3, 5).build(), 0, LEGAL));
        assertEquals(LEGAL, rule.allow(position(3, 5).round(2, 0).build(), 0, LEGAL), "round 2 is his to give");
        assertThrows(IllegalArgumentException.class, () -> new NeverPassBehind(-1));
    }

    @Test
    void theSameFilterIsASignatureRuleAndAFlaw() {
        var rule = new NeverPassBehind(0);
        assertInstanceOf(SignatureRule.class, rule);
        assertInstanceOf(FlawRule.class, rule);
        assertSame(rule, ((SignatureRule) rule).knowing(CLASSES));
        assertSame(rule, ((FlawRule) rule).knowing(CLASSES));
    }

    @Test
    void aheadHePasses() {
        var rule = new PassWhenAhead();
        assertEquals(List.of(PASS), rule.allow(position(6, 5).build(), 0, LEGAL));
        assertEquals(List.of(PASS), rule.allow(position(6, 5).passed(1).build(), 0, LEGAL), "their pass or not");
        assertEquals(LEGAL, rule.allow(position(5, 5).build(), 0, LEGAL), "level");
        assertEquals(LEGAL, rule.allow(position(3, 5).build(), 0, LEGAL), "behind");
        assertEquals(without(PASS), rule.allow(position(6, 5).build(), 0, without(PASS)), "no pass to take");
    }

    @Test
    void heWoundsHisOwnBeforeAPayoff() {
        var rule = new WoundBeforePayoff(CLASSES);
        var state = Given.state().hand(0, WOUNDER, PLAIN).melee(0, unit(9, 5)).hand(1, unit(20, 2)).build();
        var wound = new PlayCard(0, Row.MELEE, 0);
        var plain = new PlayCard(1, Row.MELEE, 0);
        var legal = List.of(wound, plain, LEADER, PASS);
        assertEquals(List.of(wound, LEADER), rule.allow(state, 0, legal));
        assertEquals(legal, new WoundBeforePayoff(CardClasses.NONE).allow(state, 0, legal), "without classes");
        assertEquals(List.of(plain, PASS), rule.allow(state, 0, List.of(plain, PASS)), "no wound to play");
        state.setPower(2, 3);
        assertEquals(legal, rule.allow(state, 0, legal), "a unit of his is wounded already");
        assertEquals(new WoundBeforePayoff(CLASSES), new WoundBeforePayoff(CardClasses.NONE).knowing(CLASSES));
    }

    @Test
    void theShowmanPlaysHisBiggestCard() {
        var rule = new BiggestPlay();
        assertEquals(List.of(BIG_GOLD, LEADER, PASS), rule.allow(position(5, 5).build(), 0, LEGAL));
        assertEquals(List.of(SMALL_GOLD, LEADER), rule.allow(position(5, 5).build(), 0,
                List.of(WEAK, SMALL_GOLD, SPECIAL, LEADER)), "the biggest he can play");
        assertEquals(List.of(LEADER, PASS), rule.allow(position(5, 5).build(), 0, List.of(LEADER, PASS)));
        assertSame(rule, rule.knowing(CLASSES));
    }

    @Test
    void herDamageFinishesTheWeakestWoundedEnemy() {
        // given: Thunder (removal) played; across stand a healthy 5, an 8 wounded to 5 and a 6 wounded to 3;
        // her own 4 is wounded to 1
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(12, 4))
                .melee(1, unit(9, 5), unit(10, 8), unit(11, 6)).hand(1, unit(30, 1)).build();
        int own = state.cards(0, Zone.MELEE)[0];
        var enemy = state.cards(1, Zone.MELEE);
        state.setPower(own, 1);
        state.setPower(enemy[1], 5);
        state.setPower(enemy[2], 3);
        engine.apply(state, new PlaySpecial(0));
        var legal = engine.legalActions(state);
        // then
        assertEquals(List.of(new Choose(List.of(enemy[2]))), new FinishWounded(CLASSES).allow(state, 0, legal));
        assertEquals(legal, new FinishWounded(CardClasses.NONE).allow(state, 0, legal), "without classes");
        assertEquals(legal, new FinishWounded(CardClasses.of(Map.of())).allow(state, 0, legal), "not a removal");
        assertEquals(new FinishWounded(CLASSES), new FinishWounded(CardClasses.NONE).knowing(CLASSES));
    }

    @Test
    void noWoundedEnemyLeavesTheTargetsOpen() {
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(0, unit(12, 4)).melee(1, unit(9, 5), unit(10, 8))
                .hand(1, unit(30, 1)).build();
        state.setPower(state.cards(0, Zone.MELEE)[0], 1);
        var rule = new FinishWounded(CLASSES);
        assertEquals(LEGAL, rule.allow(state, 0, LEGAL), "no question");
        engine.apply(state, new PlaySpecial(0));
        var legal = engine.legalActions(state);
        assertEquals(legal, rule.allow(state, 0, legal), "only her own unit is wounded");
    }

    @Test
    void theFinisherWaitsToBeTheLastCard() {
        var rule = new FinisherLast(false);
        assertEquals(without(BIG_GOLD), rule.allow(position(5, 5).build(), 0, LEGAL));
        assertEquals(without(BIG_GOLD), rule.allow(position(5, 5).passed(1).build(), 0, LEGAL),
                "their pass does not free it");
        var last = Given.state().hand(0, gold(2, 9, 10)).hand(1, unit(20, 2)).build();
        assertEquals(List.of(new PlayCard(0, Row.MELEE, 0), PASS),
                rule.allow(last, 0, List.of(new PlayCard(0, Row.MELEE, 0), PASS)), "his last card");
        var twins = Given.state().hand(0, gold(2, 9, 10), gold(3, 7, 10)).hand(1, unit(20, 2)).build();
        var both = List.<Action>of(new PlayCard(0, Row.MELEE, 0), new PlayCard(1, Row.MELEE, 0), PASS);
        assertEquals(both, rule.allow(twins, 0, both), "two finishers and nothing else");
        var bronze = Given.state().hand(0, unit(1, 3), special(4)).hand(1, unit(20, 2)).build();
        assertEquals(List.of(WEAK, PASS), rule.allow(bronze, 0, List.of(WEAK, PASS)), "no gold, no finisher");
    }

    @Test
    void lastSayFreesTheFinisher() {
        var rule = new FinisherLast(true);
        assertEquals(without(BIG_GOLD), rule.allow(position(5, 5).build(), 0, LEGAL));
        assertEquals(LEGAL, rule.allow(position(5, 5).passed(1).build(), 0, LEGAL));
        assertSame(rule, rule.knowing(CLASSES));
    }

    @Test
    void herRemovalSparesHerGolds() {
        // given: Thunder (removal) played; her gold 7 and bronze 4 stand beside an enemy 5
        var state = Given.state().hand(0, TestScripts.THUNDER).melee(0, gold(12, 7, 9), unit(13, 4))
                .melee(1, unit(9, 5)).hand(1, unit(30, 1)).build();
        int goldId = state.cards(0, Zone.MELEE)[0];
        engine.apply(state, new PlaySpecial(0));
        var legal = engine.legalActions(state);
        // then
        var kept = new SpareGolds(CLASSES).allow(state, 0, legal);
        assertEquals(legal.stream().filter(action -> !action.equals(new Choose(List.of(goldId)))).toList(), kept);
        assertTrue(kept.size() < legal.size());
        assertEquals(legal, new SpareGolds(CardClasses.NONE).allow(state, 0, legal), "Thunder neither discards nor is known");
        assertEquals(new SpareGolds(CLASSES), new SpareGolds(CardClasses.NONE).knowing(CLASSES));
    }

    @Test
    void sheDiscardsABronzeOverAGold() {
        // given: a card that discards (Recaller's script, picking a hand unit) played; she holds a gold and a bronze
        var discarder = new CardDef(TestScripts.RECALLER.id(), Faction.NORTHERN_REALMS, CardType.SPECIAL,
                CardColor.BRONZE, Rarity.COMMON, 0, 0, 5, List.of(), Set.of("discard"), TestScripts.RECALLER.id(), false,
                true);
        var state = Given.state().hand(0, discarder, gold(12, 7, 9), unit(13, 4)).hand(1, unit(30, 1)).build();
        int goldId = state.cards(0, Zone.HAND)[1];
        int bronzeId = state.cards(0, Zone.HAND)[2];
        engine.apply(state, new PlaySpecial(0));
        var legal = engine.legalActions(state);
        assertTrue(legal.contains(new Choose(List.of(goldId))), legal.toString());
        // then: the keyword is enough, without classes
        assertEquals(List.of(new Choose(List.of(bronzeId))), new SpareGolds(CardClasses.NONE).allow(state, 0, legal));
        var onlyGold = List.<Action>of(new Choose(List.of(goldId)));
        assertEquals(onlyGold, new SpareGolds(CardClasses.NONE).allow(state, 0, onlyGold), "nothing else to pick");
    }
}
