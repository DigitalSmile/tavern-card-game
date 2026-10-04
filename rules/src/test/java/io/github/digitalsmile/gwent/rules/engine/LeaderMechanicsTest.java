package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.UseLeader;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.ChangeCooldown;
import io.github.digitalsmile.gwent.rules.effect.Effect.DrawCard;
import io.github.digitalsmile.gwent.rules.effect.Effect.GainArmor;
import io.github.digitalsmile.gwent.rules.effect.Effect.GainCharges;
import io.github.digitalsmile.gwent.rules.effect.Effect.Infuse;
import io.github.digitalsmile.gwent.rules.effect.Effect.ResetOrder;
import io.github.digitalsmile.gwent.rules.effect.Effect.Transform;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardDrawn;
import io.github.digitalsmile.gwent.rules.event.Event.CardTransformed;
import io.github.digitalsmile.gwent.rules.event.Event.DrawSkipped;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Leader abilities as full cards (M2 slice 10, ADR 0020): command-zone reactions, replacing a
/// leader ability, charges and cooldowns on it, infused leader abilities, use tracking, and the
/// two small primitives of the slice (drawing a chosen card, armor on a hand card). Ids: player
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

    private final Engine engine = new Engine(SCRIPTS, CATALOG);
    private final EffectResolver resolver = new EffectResolver(SCRIPTS, CATALOG);

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    /// Resolves `effect` and everything it causes, reactions included.
    private List<Event> resolve(GameState state, Effect effect) {
        var events = new ArrayList<Event>();
        var queue = new ArrayList<Effect>(List.of(effect));
        while (!queue.isEmpty()) {
            var produced = new ArrayList<Effect>();
            var happened = new ArrayList<Event>();
            resolver.resolve(state, queue.removeFirst(), 0, produced, happened);
            resolver.reactions(state, happened, produced);
            events.addAll(happened);
            queue.addAll(0, produced);
        }
        return events;
    }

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
        apply(state, new PlayCard(1, Row.RANGED, 0));
        assertEquals(3, state.power(1), "the leader boosted the played unit");
        apply(state, new EndTurn());
        apply(state, new PlayCard(4, Row.RANGED, 0));
        assertEquals(1, state.power(4), "the opponent's play is not the controller's");
    }

    @Test
    void leaderUsesAreCountedPerTurnAndHashed() {
        var state = board();
        long before = state.hash();
        assertFalse(state.leaderUsedThisTurn(0));
        apply(state, new UseLeader());
        assertEquals(1, state.leaderUses(0));
        assertTrue(state.leaderUsedThisTurn(0));
        assertNotEquals(before, state.hash());
        var copy = state.copy();
        assertEquals(state.hash(), copy.hash());
        apply(state, new PlayCard(1, Row.MELEE, 1));
        assertFalse(state.leaderUsedThisTurn(0), "the opponent's turn has started");
        assertEquals(1, state.leaderUses(0));
        assertEquals(0, state.leaderUses(1));
    }

    @Test
    void aReplacedLeaderAbilityComesWithItsOwnCharges() {
        var state = board();
        int leader = state.leaderInstance(0);
        apply(state, new UseLeader());
        assertEquals(0, state.charges(leader));
        var events = resolve(state, new Transform(0, leader, CURSE.id()));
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
        resolve(state, new Transform(0, stratagem, CURSE.id()));
        assertEquals(TestCards.STRATAGEM.id(), state.def(stratagem).id());
    }

    @Test
    void aLeaderAbilityGainsChargesIsResetAndGoesOnCooldown() {
        var state = board();
        int leader = state.leaderInstance(0);
        state.setCharges(leader, 0);
        resolve(state, new GainCharges(0, leader, 1));
        assertEquals(1, state.charges(leader));
        resolve(state, new ChangeCooldown(0, leader, 3));
        assertEquals(3, state.cooldown(leader));
        assertFalse(engine.legalActions(state).contains(new UseLeader()), "on cooldown");
        state.setCharges(leader, 0);
        resolve(state, new ResetOrder(0, leader));
        assertEquals(List.of(1, 0), List.of(state.charges(leader), state.cooldown(leader)));
        assertTrue(engine.legalActions(state).contains(new UseLeader()));
    }

    @Test
    void anInfusedLeaderAbilityActsAfterTheOrderAndAtTheEndOfTheTurn() {
        var state = board();
        int leader = state.leaderInstance(0);
        resolve(state, new Infuse(0, leader, AFTER_USE));
        resolve(state, new Infuse(0, leader, TURN_END));
        assertEquals(0b11, state.infusions(leader));
        apply(state, new UseLeader());
        assertEquals(10, state.power(0), "boosted by 2 first, then set to 10");
        apply(state, new PlayCard(1, Row.MELEE, 1));
        assertEquals(11, state.power(0), "turn end: +1");
        assertEquals(4, state.power(1), "played (2) +1 from the leader's reaction, +1 at turn end");
    }

    @Test
    void aChosenCardIsDrawnUnlessTheHandIsFull() {
        var state = board();
        var events = resolve(state, new DrawCard(0, 2));
        assertEquals(Zone.HAND, state.zoneOf(2));
        assertTrue(events.contains(new CardDrawn(0, 2, 3)));

        var full = Given.state().rules(RuleSet.STANDARD).deck(0, unit(1, 1))
                .hand(0, unit(2, 1), unit(3, 1), unit(4, 1), unit(5, 1), unit(6, 1), unit(7, 1), unit(8, 1), unit(9, 1),
                        unit(10, 1), unit(11, 1))
                .build();
        var skipped = resolve(full, new DrawCard(0, 0));
        assertEquals(Zone.DECK, full.zoneOf(0));
        assertTrue(skipped.contains(new DrawSkipped(0, DrawSkipped.Reason.HAND_FULL)));
    }

    @Test
    void armorGivenInTheHandIsKeptWhenPlayed() {
        var state = board();
        resolve(state, new GainArmor(0, 1, 2));
        assertEquals(2, state.armor(1));
        apply(state, new PlayCard(1, Row.MELEE, 1));
        assertEquals(2, state.armor(1));
    }
}
