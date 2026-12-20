package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;

/// Northern Realms cards of the Master Mirror set (ADR 0033): the Volunteer that Kerack Frigate spawns and
/// the evolving Viraxas (ADR 0018).
public final class NorthernRealmsMasterMirrorCards {

    public static final int AMPHIBIOUS_ASSAULT = 202646;
    public static final int KING_BELOHUN = 202647;
    public static final int KERACK_CUTTHROAT = 202653;
    public static final int ILDIKO = 202645;
    public static final int KERACK_MARINE = 202652;
    public static final int KERACK_CITY_GUARD = 202651;
    public static final int EGMUND = 202648;
    public static final int KERACK_FRIGATE = 202650;
    public static final int VOLUNTEER = 202654;
    public static final int VIRAXAS_PRINCE = 202642;
    public static final int VIRAXAS_OUTCAST = 202643;
    public static final int VIRAXAS_KING = 202644;

    private static final int ASSAULT_LIMIT = 9;
    private static final int BELOHUN_POWER = 5;
    private static final int BELOHUN_DEVOTION_POWER = 6;

    private NorthernRealmsMasterMirrorCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Echo. Play a non-Neutral unit from your deck with a provision cost of 9 or less. Boost it by 1 for
                // each provision below the limit.
                card(AMPHIBIOUS_ASSAULT, Abilities.echo(CardScript.builder())
                        .deployTarget(ctx -> Targets.deck(ctx,
                                        (s, id) -> Targets.unit(s, id) && s.def(id).faction() != Faction.NEUTRAL
                                                && s.def(id).provision() <= ASSAULT_LIMIT),
                                (ctx, unit) -> {
                                    ctx.boost(unit, ASSAULT_LIMIT - ctx.state().def(unit).provision());
                                    ctx.playFromDeck(unit);
                                })),
                // Whenever you play a unit with power less than 5, set its power to 5. Devotion: Increase the power
                // limit to 6.
                card(KING_BELOHUN, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            int limit = Conditions.devotion(ctx) ? BELOHUN_DEVOTION_POWER : BELOHUN_POWER;
                            if (player == ctx.side() && ctx.state().power(unit) < limit) {
                                ctx.setPower(unit, limit);
                            }
                        })),
                // Formation. Order: Give an enemy unit Bleeding (3).
                card(KERACK_CUTTHROAT, CardScript.builder()
                        .deploy(Abilities.formation())
                        .orderTarget(OrderSpec.once(), Targets::enemyUnit,
                                (ctx, target) -> ctx.giveBleeding(target, 3))),
                // Order: Boost an allied unit by 4. Whenever you play a non-Neutral unit, give it Zeal.
                card(ILDIKO, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 4))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, subject, _) -> {
                            if (player == ctx.side() && ctx.state().def(subject).faction() != Faction.NEUTRAL) {
                                ctx.give(subject, Status.ZEAL);
                            }
                        })),
                // Zeal. Order: Boost an allied unit by 2. Devotion: Boost by 4 instead.
                card(KERACK_MARINE, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit,
                                (ctx, target) -> ctx.boost(target, Conditions.devotion(ctx) ? 4 : 2))),
                // Veil. Order: Move an enemy unit to the other row. At the end of your turn, if the Order is
                // not used, boost self by 1.
                card(KERACK_CITY_GUARD, CardScript.builder()
                        .statuses(Status.VEIL)
                        .orderTarget(OrderSpec.once(), Targets::enemyUnit,
                                (ctx, target) -> ctx.move(target, Board.rowOf(ctx.state(), target).orElseThrow().other()))
                        .turnEnd(ctx -> {
                            if (ctx.state().charges(ctx.self()) > 0) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Veil. Zeal. Order (Melee): Damage an enemy unit by 3. At the end of your turn, if the Order
                // is not used, boost the unit to the right by 1.
                card(EGMUND, CardScript.builder()
                        .statuses(Status.VEIL, Status.ZEAL)
                        .orderTarget(OrderSpec.once(), Abilities.ON_MELEE, Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, 3))
                        .turnEnd(ctx -> {
                            if (ctx.state().charges(ctx.self()) > 0) {
                                Board.rightOf(ctx.state(), ctx.self()).ifPresent(id -> ctx.boost(id, 1));
                            }
                        })),
                // Resupply. Order: Spawn a Volunteer on this row. Cooldown: 2. Crew: Set the Cooldown to 1.
                card(KERACK_FRIGATE, Abilities.resupply(CardScript.builder()
                        .order(OrderSpec.cooldown(2), ctx -> {
                            ctx.row().ifPresent(row -> ctx.spawn(VOLUNTEER, ctx.state().sideOf(ctx.self()), row));
                            if (Conditions.crew(ctx)) {
                                ctx.reduceCooldown(ctx.self(), 1);
                            }
                        }))),
                // Doomed.
                card(VOLUNTEER, CardScript.builder().statuses(Status.DOOMED)),
                // Order: Reset an allied non-Neutral unit's Order ability. At the start of the round, while
                // in hand or deck, evolve.
                card(VIRAXAS_PRINCE, Abilities.evolve(VIRAXAS_OUTCAST, CardScript.builder()
                        .orderTarget(OrderSpec.once(), NorthernRealmsMasterMirrorCards::otherAlliedOrders,
                                (ctx, target) -> ctx.resetOrder(target)))),
                // Formation. Order: Reset an allied non-Neutral unit's Order ability and give it Zeal. Devotion:
                // At the start of the round, while in hand or deck, evolve.
                card(VIRAXAS_OUTCAST, Abilities.evolveWithDevotion(VIRAXAS_KING, CardScript.builder()
                        .deploy(Abilities.formation())
                        .orderTarget(OrderSpec.once(), NorthernRealmsMasterMirrorCards::otherAlliedOrders,
                                NorthernRealmsMasterMirrorCards::resetWithZeal))),
                // Veil. Formation. Order: Reset an allied non-Neutral unit's Order ability and give it Zeal.
                // Whenever you play a Soldier, boost it by 1.
                card(VIRAXAS_KING, CardScript.builder()
                        .statuses(Status.VEIL)
                        .deploy(Abilities.formation())
                        .orderTarget(OrderSpec.once(), NorthernRealmsMasterMirrorCards::otherAlliedOrders,
                                NorthernRealmsMasterMirrorCards::resetWithZeal)
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, "Soldier")) {
                                ctx.boost(unit, 1);
                            }
                        })));
    }

    /// Allied non-Neutral units with an Order, other than the card itself.
    private static List<Integer> otherAlliedOrders(EffectContext ctx) {
        return ctx.otherAllyUnits().stream()
                .filter(id -> ctx.state().def(id).faction() != Faction.NEUTRAL
                        && ctx.script(id).flatMap(CardScript::order).isPresent())
                .toList();
    }

    private static void resetWithZeal(EffectContext ctx, int target) {
        ctx.resetOrder(target);
        ctx.give(target, Status.ZEAL);
    }
}
