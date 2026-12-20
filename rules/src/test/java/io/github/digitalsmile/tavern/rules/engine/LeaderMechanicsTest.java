package io.github.digitalsmile.tavern.rules.engine;

import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChangeCooldown;
import io.github.digitalsmile.tavern.rules.effect.Effect.DrawCard;
import io.github.digitalsmile.tavern.rules.effect.Effect.GainArmor;
import io.github.digitalsmile.tavern.rules.effect.Effect.GainCharges;
import io.github.digitalsmile.tavern.rules.effect.Effect.Infuse;
import io.github.digitalsmile.tavern.rules.effect.Effect.ResetOrder;
import io.github.digitalsmile.tavern.rules.effect.Effect.Transform;
import io.github.digitalsmile.tavern.rules.event.Event.CardDrawn;
import io.github.digitalsmile.tavern.rules.event.Event.CardTransformed;
import io.github.digitalsmile.tavern.rules.event.Event.DrawSkipped;
import io.github.digitalsmile.tavern.rules.fixture.EngineHarness;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.invariant.InvariantChecker;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Leader abilities as full cards (ADR 0020): command-zone reactions, replacing a
/// leader ability, charges and cooldowns on it, infused leader abilities, use tracking, and the
/// two small primitives they need (drawing a chosen card, armor on a hand card). Ids: player
/// 0's cards in the order added, then player 1's, then the leader abilities and stratagems.
class LeaderMechanicsTest {

    /// "Order: Boost every allied unit by 2. Whenever you play a unit, boost it by 1." Charge: 1
    private static final CardDef LEADER = TestCards.LEADER;
    /// "Order: Damage every enemy unit by 1." Charges: 2
    private static final CardDef CURSE = TestCards.leader(102, Faction.NEUTRAL, 0);

    /// "After using your leader ability, set the first allied unit to 10."
    private static final int AFTER_USE = 0;
    /// "At the end of your turn, boost every allied unit by 1."
    private static final int TURN_END = 1;

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
                    LEADER.id(), CardScript.builder()
                            .order(OrderSpec.charges(1), ctx -> ctx.allyUnits().forEach(id -> ctx.boost(id, 2)))
                            .wheneverIn(Zone.COMMAND, Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                                if (player == ctx.side()) {
                                    ctx.boost(unit, 1);
                                }
                            })
                            .build(),
                    CURSE.id(), CardScript.builder()
                            .order(OrderSpec.charges(2), ctx -> ctx.enemyUnits().forEach(id -> ctx.damage(id, 1)))
                            .build()),
            Map.of(
                    AFTER_USE, CardScript.builder()
                            .order(OrderSpec.once(), ctx -> ctx.allyUnits().stream().findFirst()
                                    .ifPresent(id -> ctx.setPower(id, 10)))
                            .build(),
                    TURN_END, CardScript.builder()
                            .turnEnd(ctx -> ctx.allyUnits().forEach(id -> ctx.boost(id, 1)))
                            .build()));

    private static final CardCatalog CATALOG = CardCatalog.of(List.of(LEADER, CURSE));

    private final EngineHarness harness = new EngineHarness(SCRIPTS, CATALOG);

    /// p0: 0 (1) melee, 1 (2) hand, 2 (3) deck | p1: 3 (4) melee, 4 (1) hand; leaders 5 and 7.
    private static GameState board() {
        var state = Given.state().melee(0, unit(1, 1)).hand(0, unit(2, 2)).deck(0, unit(3, 3))
                .melee(1, unit(4, 4)).hand(1, unit(5, 1)).build();
        state.setCharges(state.leaderInstance(0), 1);
        return state;
    }

    @Test
    void aLeaderAbilityReactsFromTheCommandZone() {
        var state = board();
        harness.apply(state, new PlayCard(1, Row.RANGED, 0));
        assertEquals(3, state.power(1), "the leader boosted the played unit");
        harness.apply(state, new EndTurn());
        harness.apply(state, new PlayCard(4, Row.RANGED, 0));
        assertEquals(1, state.power(4), "the opponent's play is not the controller's");
    }

    @Test
    void leaderUsesAreCountedPerTurnAndHashed() {
        var state = board();
        long before = state.hash();
        assertFalse(state.leaderUsedThisTurn(0));
        harness.apply(state, new UseLeader());
        assertEquals(1, state.leaderUses(0));
        assertTrue(state.leaderUsedThisTurn(0));
        assertNotEquals(before, state.hash());
        var copy = state.copy();
        assertEquals(state.hash(), copy.hash());
        harness.apply(state, new PlayCard(1, Row.MELEE, 1));
        assertFalse(state.leaderUsedThisTurn(0), "the opponent's turn has started");
        assertEquals(1, state.leaderUses(0));
        assertEquals(0, state.leaderUses(1));
    }

    @Test
    void aReplacedLeaderAbilityComesWithItsOwnCharges() {
        var state = board();
        int leader = state.leaderInstance(0);
        harness.apply(state, new UseLeader());
        assertEquals(0, state.charges(leader));
        var events = harness.resolveUnchecked(state, new Transform(0, leader, CURSE.id()));
        assertTrue(events.contains(new CardTransformed(leader, LEADER.id(), CURSE.id())));
        assertEquals(CURSE.id(), state.def(leader).id());
        assertEquals(Zone.COMMAND, state.zoneOf(leader));
        assertEquals(2, state.charges(leader));
        assertEquals(LEADER, state.leader(0), "the deck's leader (its faction) stays");
        InvariantChecker.requireValid(state);
    }

    @Test
    void anUnusedStratagemInTheCommandZoneIsNotTransformed() {
        var state = board();
        int stratagem = state.stratagemInstance(0);
        harness.resolveUnchecked(state, new Transform(0, stratagem, CURSE.id()));
        assertEquals(TestCards.STRATAGEM.id(), state.def(stratagem).id());
    }

    @Test
    void aLeaderAbilityGainsChargesIsResetAndGoesOnCooldown() {
        var state = board();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 0);
        harness.resolveUnchecked(state, new GainCharges(0, leader, 1));
        assertEquals(1, state.charges(leader));
        harness.resolveUnchecked(state, new ChangeCooldown(0, leader, 3));
        assertEquals(3, state.cooldown(leader));
        assertFalse(harness.engine().legalActions(state).contains(new UseLeader()), "on cooldown");
        state.setCharges(leader, 0);
        harness.resolveUnchecked(state, new ResetOrder(0, leader));
        assertEquals(List.of(1, 0), List.of(state.charges(leader), state.cooldown(leader)));
        assertTrue(harness.engine().legalActions(state).contains(new UseLeader()));
    }

    @Test
    void anInfusedLeaderAbilityActsAfterTheOrderAndAtTheEndOfTheTurn() {
        var state = board();
        int leader = state.leaderInstance(0);
        harness.resolveUnchecked(state, new Infuse(0, leader, AFTER_USE));
        harness.resolveUnchecked(state, new Infuse(0, leader, TURN_END));
        assertEquals(0b11, state.infusions(leader));
        harness.apply(state, new UseLeader());
        assertEquals(10, state.power(0), "boosted by 2 first, then set to 10");
        harness.apply(state, new PlayCard(1, Row.MELEE, 1));
        assertEquals(11, state.power(0), "turn end: +1");
        assertEquals(4, state.power(1), "played (2) +1 from the leader's reaction, +1 at turn end");
    }

    @Test
    void aChosenCardIsDrawnUnlessTheHandIsFull() {
        var state = board();
        var events = harness.resolveUnchecked(state, new DrawCard(0, 2));
        assertEquals(Zone.HAND, state.zoneOf(2));
        assertTrue(events.contains(new CardDrawn(0, 2, 3)));

        var full = Given.state().rules(RuleSet.STANDARD).deck(0, unit(1, 1))
                .hand(0, unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1), unit(6, 1), unit(7, 1), unit(8, 1), unit(9, 1),
                        unit(10, 1), unit(11, 1))
                .build();
        var skipped = harness.resolveUnchecked(full, new DrawCard(0, 0));
        assertEquals(Zone.DECK, full.zoneOf(0));
        assertTrue(skipped.contains(new DrawSkipped(0, DrawSkipped.Reason.HAND_FULL)));
    }

    @Test
    void armorGivenInTheHandIsKeptWhenPlayed() {
        var state = board();
        harness.resolveUnchecked(state, new GainArmor(0, 1, 2));
        assertEquals(2, state.armor(1));
        harness.apply(state, new PlayCard(1, Row.MELEE, 1));
        assertEquals(2, state.armor(1));
    }
}
