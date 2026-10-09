package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Scenarios;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.RAT;

/// The Monsters cards of the Merchants of Ofir set (the expansion's slice 3c): the Specters and their Rats,
/// Haunt and the Monsters stratagem, Urn of Shadows. Each entry quotes the card text it implements.
public final class MonstersMerchantsOfOfirCards {

    public static final int URN_OF_SHADOWS = 202522;
    public static final int PLAGUE_MAIDEN = 202523;
    public static final int PENITENT = 202524;
    public static final int THE_BEAST = 202525;
    public static final int HAUNT = 202526;
    public static final int BARGHEST = 202527;
    public static final int DESERT_BANSHEE = 202529;
    public static final int NOONWRAITH = 202530;
    public static final int NIGHTWRAITH = 202531;

    private static final int MAIDEN_COOLDOWN = 1;
    private static final int MAIDEN_RATS = 7;
    private static final int PENITENT_PROVISION = 7;
    private static final int BEAST_BOOST = 2;
    private static final int WRAITH_RATS = 2;

    private MonstersMerchantsOfOfirCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Order: Trigger an allied unit's Deathwish ability.
                card(URN_OF_SHADOWS, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, ctx -> ctx.allyUnits().stream()
                                        .filter(id -> MonstersKeywords.hasDeathwish(ctx, id)).toList(),
                                (ctx, target) -> ctx.triggerDeathwish(target))),
                // Order: Destroy a Rat, then Poison an enemy unit. Cooldown: 1 Deathwish: Spawn 7 Rats on this row.
                // (A Rat of either side; the Order waits for one.)
                card(PLAGUE_MAIDEN, CardScript.builder()
                        .order(OrderSpec.cooldown(MAIDEN_COOLDOWN), (state, _) -> !rats(state).isEmpty(),
                                ctx -> ctx.choose(1))
                        .choice(1, ctx -> rats(ctx.state()), (ctx, rat) -> {
                            ctx.destroy(rat);
                            ctx.choose(2);
                        })
                        .choice(2, Targets::enemyUnit, (ctx, target) -> ctx.poison(target))
                        .deathwish(ctx -> spawnRats(ctx, ctx.side(), ctx.row().orElseThrow(), MAIDEN_RATS))),
                // Thrive. Deathwish: Summon a random 7-provision cost unit from your deck to this row. (The printed
                // provision cost.)
                card(PENITENT, MonstersKeywords.thrive(CardScript.builder())
                        .deathwish(ctx -> ctx.random(Targets.deckUnits(ctx).stream()
                                        .filter(id -> ctx.state().def(id).provision() == PENITENT_PROVISION).toList())
                                .ifPresent(id -> ctx.summon(id, ctx.row().orElseThrow())))),
                // At the end of your turn, if this is not the highest-power unit on the battlefield, boost it by 2.
                // (Tied for the highest, it is one.)
                card(THE_BEAST, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (!Board.highestPower(ctx.state(), ctx.allUnits()).contains(ctx.self())) {
                                ctx.boost(ctx.self(), BEAST_BOOST);
                            }
                        })),
                // Doomed. Scenario: Progress whenever you play a unit with Deathwish. Prologue: Spawn a Desert
                // Banshee on this row. Chapter 1: Spawn and play a Barghest. Chapter 2: Spawn and play a
                // Nightwraith.
                card(HAUNT, Scenarios.scenario(
                                MonstersKeywords::hasDeathwish,
                                ctx -> ctx.spawn(DESERT_BANSHEE, ctx.side(), ctx.row().orElseThrow()),
                                ctx -> ctx.createAndPlay(BARGHEST),
                                ctx -> ctx.createAndPlay(NIGHTWRAITH))
                        .statuses(Status.DOOMED)),
                // Deploy: Consume an allied unit. Order (Dominance): Consume an allied unit.
                card(BARGHEST, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .order(OrderSpec.once(), MonstersKeywords.DOMINANCE, ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, MonstersKeywords::consume)),
                // Order: Consume an allied unit. Whenever you play a unit with the Deathwish ability, boost self by
                // 1.
                card(DESERT_BANSHEE, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, MonstersKeywords::consume)
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && MonstersKeywords.hasDeathwish(ctx, unit)) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deathwish: Spawn 2 Rats on a random enemy row. (One row for both.)
                card(NOONWRAITH, CardScript.builder()
                        .deathwish(ctx -> spawnRats(ctx, ctx.enemy(), Targets.randomRow(ctx), WRAITH_RATS))),
                // Deploy: Spawn 2 Rats on this row. Deathwish: Spawn 2 Rats on this row.
                card(NIGHTWRAITH, CardScript.builder()
                        .deploy(ctx -> spawnRats(ctx, ctx.side(), ctx.row().orElseThrow(), WRAITH_RATS))
                        .deathwish(ctx -> spawnRats(ctx, ctx.side(), ctx.row().orElseThrow(), WRAITH_RATS))));
    }

    /// The Rats on the battlefield, both sides.
    private static List<Integer> rats(GameState state) {
        return Board.units(state).stream().filter(id -> state.def(id).id() == RAT).toList();
    }

    /// Spawns `count` Rats on `row` of `side`.
    private static void spawnRats(EffectContext ctx, int side, Row row, int count) {
        for (int i = 0; i < count; i++) {
            ctx.spawn(RAT, side, row);
        }
    }
}
