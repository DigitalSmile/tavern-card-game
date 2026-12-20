package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Scenarios;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BATTERING_RAM;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.REINFORCED_TREBUCHET;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsStarterCards.BOMBARDMENT;

/// The Northern Realms cards of the Merchants of Ofir set: the Immortals, the siege engines and their Crew,
/// Boiling Oil, the Siege Scenario and Engineering Solution, the Northern Realms stratagem. Each entry quotes
/// the card text it implements.
public final class NorthernRealmsMerchantsOfOfirCards {

    public static final int IMMORTAL_CAVALRY = 202509;
    public static final int IMMORTALS = 202506;
    public static final int ENGINEERING_SOLUTION = 202502;
    public static final int BOILING_OIL = 202511;
    public static final int SIEGE_LADDER = 202507;
    public static final int WAR_ELEPHANT = 202503;
    public static final int CARROBALLISTA = 202510;
    public static final int WAR_CHARIOT = 202505;
    public static final int SIEGE = 202504;

    private NorthernRealmsMerchantsOfOfirCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Shield. Deploy: Spawn a base copy of self on this row.
                card(IMMORTAL_CAVALRY, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .deploy(ctx -> ctx.spawn(ctx.state().def(ctx.self()).id(), ctx.side(),
                                ctx.row().orElse(Row.MELEE)))),
                // Shield. Melee: Whenever this unit loses its Shield, boost it by 2. At the end of your turn, gain Shield.
                card(IMMORTALS, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .whenever(Reaction.SHIELD_LOST, (ctx, _, subject, _) -> {
                            if (subject == ctx.self() && ctx.state().zoneOf(ctx.self()) == Row.MELEE.zone()) {
                                ctx.boost(ctx.self(), 2);
                            }
                        })
                        .turnEnd(ctx -> ctx.give(ctx.self(), Status.SHIELD))),
                // Order: Boost an allied unit by 4 and give it Shield.
                card(ENGINEERING_SOLUTION, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 4);
                            ctx.give(target, Status.SHIELD);
                        })),
                // Damage an enemy unit by 5. Deathblow: Purify adjacent units.
                card(BOILING_OIL, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 5))
                        .deathblow((ctx, kill) -> kill.adjacent().forEach(ctx::purify))),
                // Zeal. Order: Move an allied unit to the other row. Crew: Also boost it by 2.
                card(SIEGE_LADDER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit, (ctx, target) -> {
                            Board.rowOf(ctx.state(), target).ifPresent(row -> ctx.move(target, row.other()));
                            if (Conditions.crew(ctx)) {
                                ctx.boost(target, 2);
                            }
                        })),
                // Order: Damage adjacent units by 4, then boost self by 4 for each unit damaged.
                // Crew: Boost self by 8 instead. Cooldown: 6.
                card(WAR_ELEPHANT, CardScript.builder()
                        .order(OrderSpec.cooldown(6), ctx -> {
                            if (Conditions.crew(ctx)) {
                                ctx.boost(ctx.self(), 8);
                                return;
                            }
                            var adjacent = ctx.adjacent();
                            adjacent.forEach(id -> ctx.damage(id, 4));
                            ctx.boost(ctx.self(), 4 * adjacent.size());
                        })),
                // Resupply. Order (Ranged): Damage an enemy unit by 2. Cooldown: 3. Crew: At the end of your
                // turn, gain 1 Armor.
                card(CARROBALLISTA, Abilities.resupply(CardScript.builder()
                        .orderTarget(OrderSpec.cooldown(3), Abilities.ON_RANGED, Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, 2))
                        .turnEnd(ctx -> {
                            if (Conditions.crew(ctx)) {
                                ctx.gainArmor(ctx.self(), 1);
                            }
                        }))),
                // Resupply. Zeal. Order (Melee): Give an enemy unit Bleeding (4). Order (Ranged): Move an enemy
                // unit to the other row. Crew: Combine both Order abilities instead. Cooldown: 3.
                card(WAR_CHARIOT, Abilities.resupply(CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(3), ctx -> {
                            boolean crew = Conditions.crew(ctx);
                            var row = ctx.row().orElseThrow();
                            if (crew || row == Row.MELEE) {
                                ctx.choose(1);
                            }
                            if (crew || row == Row.RANGED) {
                                ctx.choose(2);
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, 4))
                        .choice(2, Targets::enemyUnit,
                                (ctx, target) -> ctx.move(target, Board.rowOf(ctx.state(), target).orElseThrow().other())))),
                // Doomed. Scenario: Progress whenever you play a Siege Engine. Prologue: Spawn a reinforced
                // Trebuchet on your Ranged row. Chapter 1: Spawn a Battering Ram on your Ranged row. Chapter 2:
                // Spawn and play Bombardment.
                card(SIEGE, Scenarios.scenario(
                                (ctx, unit) -> ctx.state().hasCategory(unit, "Siege Engine"),
                                ctx -> ctx.spawn(REINFORCED_TREBUCHET, ctx.side(), Row.RANGED),
                                ctx -> ctx.spawn(BATTERING_RAM, ctx.side(), Row.RANGED),
                                ctx -> ctx.createAndPlay(BOMBARDMENT))
                        .statuses(Status.DOOMED)));
    }
}
