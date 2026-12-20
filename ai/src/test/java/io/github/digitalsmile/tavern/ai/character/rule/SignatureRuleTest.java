package io.github.digitalsmile.tavern.ai.character.rule;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.special;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// Every Signature rule tier 1 keeps (ADR 0099), on hand-made positions. Player 0 is to act; its hand
/// is a 3 (id 0, 4 provisions), a gold 9 (id 1, 10 provisions), a gold 5 (id 2, 8 provisions) and a
/// special card (id 3, 5 provisions).
class SignatureRuleTest {

    private static final Action WEAK = new PlayCard(0, Row.MELEE, 0);
    private static final Action BIG_GOLD = new PlayCard(1, Row.MELEE, 0);
    private static final Action SMALL_GOLD = new PlayCard(2, Row.RANGED, 0);
    private static final Action SPECIAL = new PlaySpecial(3);
    private static final Action LEADER = new UseLeader();
    private static final Action PASS = new Pass();
    private static final List<Action> LEGAL = List.of(WEAK, BIG_GOLD, SMALL_GOLD, SPECIAL, LEADER, PASS);

    private static CardDef gold(int id, int power, int provision) {
        return unit(id, power, Faction.NORTHERN_REALMS, CardColor.GOLD, provision);
    }

    /// The hand above, `own` and `enemy` on the melee rows, and `enemyCards` cards in the enemy's hand.
    private static Given position(int own, int enemy, int enemyCards) {
        var given = Given.state().hand(0, unit(1, 3), gold(2, 9, 10), gold(3, 5, 8), special(4))
                .melee(0, unit(5, own)).melee(1, unit(6, enemy));
        for (int i = 0; i < enemyCards; i++) {
            given.hand(1, unit(20 + i, 2));
        }
        return given;
    }

    private static GameState even() {
        return position(5, 5, 4).build();
    }

    private static List<Action> without(Action... left) {
        return LEGAL.stream().filter(action -> !List.of(left).contains(action)).toList();
    }

    @Test
    void passWhenAheadAfterTheirPass() {
        var rule = new PassWhenAheadAfterTheirPass();
        assertEquals(List.of(PASS), rule.allow(position(8, 5, 4).passed(1).build(), 0, LEGAL));
        assertEquals(LEGAL, rule.allow(position(5, 8, 4).passed(1).build(), 0, LEGAL), "behind: plays on");
        assertEquals(LEGAL, rule.allow(position(8, 5, 4).build(), 0, LEGAL), "they still play");
    }

    @Test
    void noLeaderBeforeARound() {
        var rule = new NoLeaderBefore(3, false);
        assertEquals(without(LEADER), rule.allow(even(), 0, LEGAL));
        assertEquals(without(LEADER), rule.allow(position(5, 5, 4).round(2, 0).roundWins(0, 1).build(), 0, LEGAL));
        assertEquals(LEGAL, rule.allow(position(5, 5, 4).round(3, 0).roundWins(1, 1).build(), 0, LEGAL));
        assertThrows(IllegalArgumentException.class, () -> new NoLeaderBefore(1, false));
    }

    @Test
    void noLeaderBeforeARoundGivesWayWhenTheMatchIsAtStake() {
        var rule = new NoLeaderBefore(3, true);
        assertEquals(without(LEADER), rule.allow(position(5, 5, 4).round(2, 0).roundWins(1, 0).build(), 0, LEGAL));
        assertEquals(LEGAL, rule.allow(position(5, 5, 4).round(2, 0).roundWins(0, 1).build(), 0, LEGAL));
    }

    @Test
    void neverPassFirst() {
        var rule = new NeverPassFirst(1);
        assertEquals(without(PASS), rule.allow(even(), 0, LEGAL));
        assertEquals(LEGAL, rule.allow(position(5, 5, 4).passed(1).build(), 0, LEGAL), "they passed first");
        assertEquals(LEGAL, rule.allow(position(5, 5, 4).round(2, 0).roundWins(1, 0).build(), 0, LEGAL));
    }

    @Test
    void openWithStrongest() {
        var rule = new OpenWithStrongest();
        assertEquals(List.of(BIG_GOLD, LEADER, PASS), rule.allow(even(), 0, LEGAL));
        var played = even();
        played.recordPlay(0, 1);
        assertEquals(LEGAL, rule.allow(played, 0, LEGAL), "only the first card of a round");
    }

    @Test
    void neverDryPass() {
        var rule = new NeverDryPass();
        assertEquals(without(PASS), rule.allow(even(), 0, LEGAL));
        var played = even();
        played.recordPlay(0, 1);
        assertEquals(LEGAL, rule.allow(played, 0, LEGAL));
    }

    @Test
    void noConcedeAfterGold() {
        var rule = new NoConcedeAfterGold();
        var withGold = Given.state().hand(0, unit(1, 3)).melee(0, gold(2, 4, 9)).melee(1, unit(3, 12)).build();
        assertEquals(without(PASS), rule.allow(withGold, 0, LEGAL));
        assertEquals(LEGAL, rule.allow(position(5, 12, 4).build(), 0, LEGAL), "no gold in the round");
        var ahead = Given.state().hand(0, unit(1, 3)).melee(0, gold(2, 14, 9)).melee(1, unit(3, 12)).build();
        assertEquals(LEGAL, rule.allow(ahead, 0, LEGAL), "ahead: may pass");
    }

    @Test
    void noLeaderBeforeTheirGold() {
        var rule = new NoLeaderBeforeTheirGold();
        assertEquals(without(LEADER), rule.allow(even(), 0, LEGAL));
        var seen = position(5, 5, 4).graveyard(1, gold(30, 6, 9)).build();
        assertEquals(LEGAL, rule.allow(seen, 0, LEGAL));
        var onBoard = Given.state().hand(0, unit(1, 3)).melee(1, gold(2, 6, 9)).build();
        assertEquals(LEGAL, rule.allow(onBoard, 0, LEGAL));
        var own = Given.state().hand(0, unit(1, 3)).melee(0, gold(2, 6, 9)).build();
        assertEquals(without(LEADER), rule.allow(own, 0, LEGAL), "his own gold is not theirs");
    }

    @Test
    void stopAtCardParity() {
        var rule = new StopAtCardParity();
        var up = position(5, 5, 4).round(2, 1).roundWins(1, 0).build();
        assertEquals(List.of(PASS), rule.allow(up, 0, LEGAL), "4 cards against 4");
        var ahead = position(5, 5, 3).round(2, 1).roundWins(1, 0).build();
        assertEquals(LEGAL, rule.allow(ahead, 0, LEGAL), "a card ahead: bleeds on");
        assertEquals(LEGAL, rule.allow(even(), 0, LEGAL), "not up a round");
    }

    @Test
    void noGoldInARound() {
        var rule = new NoGoldIn(1);
        assertEquals(without(BIG_GOLD, SMALL_GOLD), rule.allow(even(), 0, LEGAL));
        assertEquals(LEGAL, rule.allow(position(5, 5, 4).round(2, 0).build(), 0, LEGAL));
    }

    @Test
    void risingProvision() {
        assertEquals(without(BIG_GOLD, SMALL_GOLD, SPECIAL), new RisingProvision().allow(even(), 0, LEGAL));
        var noWeak = List.of(BIG_GOLD, SMALL_GOLD, SPECIAL, PASS);
        assertEquals(List.of(SPECIAL, PASS), new RisingProvision().allow(even(), 0, noWeak));
    }

    @Test
    void notStrongestFirst() {
        var rule = new NotStrongestFirst();
        assertEquals(without(BIG_GOLD), rule.allow(even(), 0, LEGAL));
        var only = List.of(BIG_GOLD, PASS);
        assertEquals(only, rule.allow(even(), 0, only), "the strongest is all there is");
        var played = even();
        played.recordPlay(0, 1);
        assertEquals(LEGAL, rule.allow(played, 0, LEGAL));
    }

    @Test
    void holdBestGoldUntil() {
        var rule = new HoldBestGoldUntil(3);
        assertEquals(without(BIG_GOLD), rule.allow(even(), 0, LEGAL));
        assertEquals(LEGAL, rule.allow(position(5, 5, 4).round(3, 0).roundWins(1, 1).build(), 0, LEGAL));
    }

    @Test
    void passAtLead() {
        var rule = new PassAtLead(1, 10);
        assertEquals(List.of(PASS), rule.allow(position(16, 5, 4).build(), 0, LEGAL));
        assertEquals(LEGAL, rule.allow(position(15, 5, 4).build(), 0, LEGAL), "10 is not past 10");
        assertEquals(LEGAL, rule.allow(position(16, 5, 4).round(2, 0).build(), 0, LEGAL));
    }

    @Test
    void noLossOnEvenCards() {
        var rule = new NoLossOnEvenCards(1);
        assertEquals(without(PASS), rule.allow(position(5, 8, 4).passed(1).build(), 0, LEGAL));
        assertEquals(LEGAL, rule.allow(position(5, 8, 5).passed(1).build(), 0, LEGAL), "down a card");
        assertEquals(LEGAL, rule.allow(position(9, 8, 4).build(), 0, LEGAL), "ahead");
    }
}
