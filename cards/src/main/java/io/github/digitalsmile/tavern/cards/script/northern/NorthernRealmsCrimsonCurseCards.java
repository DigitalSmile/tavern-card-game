package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;

/// Northern Realms cards of the Crimson Curse set (ADR 0024); Cintrian Envoy's choice is optional
/// (ADR 0034).
public final class NorthernRealmsCrimsonCurseCards {

    public static final int QUEEN_ADALIA = 202250;
    public static final int WINDHALM_OF_ATTRE = 202254;
    public static final int CINTRIAN_ENVOY = 202261;
    public static final int CINTRIAN_ARTIFICER = 202258;
    public static final int KNIGHTHOOD = 202262;
    public static final int CINTRIAN_KNIGHT = 202259;
    public static final int CINTRIAN_ENCHANTRESS = 202257;
    public static final int CINTRIAN_ROYAL_GUARD = 202260;
    public static final int KING_ROEGNER = 202249;
    public static final int PRINCE_ANSEIS = 202251;
    public static final int VISSEGERD = 202252;
    public static final int COODCOODAK = 202253;
    public static final int CINTRIAN_SPELLWEAVER = 202256;

    private static final int ENVOY_COOLDOWN = 2;
    private static final int ENVOY_LOOK = 3;
    private static final int ENVOY_CHOICE = 80;
    private static final int ENVOY_FORGET = 81;

    private static final int WINDHALM_BOOST = 2;
    private static final int WINDHALM_GRACE = 10;

    private NorthernRealmsCrimsonCurseCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        return List.of(
                // Deploy: Spawn and play a base copy of a bronze non-Neutral unit from your hand, then give it a
                // Shield.
                card(QUEEN_ADALIA, CardScript.builder()
                        .deployTarget(ctx -> Targets.hand(ctx, (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)
                                        && s.def(id).faction() != Faction.NEUTRAL),
                                (ctx, unit) -> ctx.createAndPlay(ctx.state().def(unit).id(), -1, Status.SHIELD))),
                // Shield. At the end of your turn, if this unit has Shield, boost it by 2. Order (Grace 10): Gain a
                // Shield.
                card(WINDHALM_OF_ATTRE, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .turnEnd(ctx -> {
                            if (ctx.state().hasStatus(ctx.self(), Status.SHIELD)) {
                                ctx.boost(ctx.self(), WINDHALM_BOOST);
                            }
                        })
                        .graceOrder(WINDHALM_GRACE, OrderSpec.once(),
                                ctx -> ctx.give(ctx.self(), Status.SHIELD))),
                // Formation. Order: Give an allied unit a Shield.
                card(CINTRIAN_ARTIFICER, CardScript.builder()
                        .deploy(Abilities.formation())
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit,
                                (ctx, target) -> ctx.give(target, Status.SHIELD))),
                // Play a Knight from your deck and boost it by 1 for each Knight you control.
                card(KNIGHTHOOD, CardScript.builder()
                        .deployTarget(Targets.where(Targets::deckUnits,
                                        (s, id) -> s.hasCategory(id, "Knight")),
                                (ctx, target) -> {
                                    ctx.playFromDeck(target);
                                    ctx.boost(target, Targets.alliedWithCategory(ctx, "Knight").size() + 1);
                                })),
                // Deploy: Damage an enemy by 2. Deathblow: Gain Vitality (2). Grace 6: Boost self by 2.
                card(CINTRIAN_KNIGHT, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .deathblow((ctx, _) -> ctx.giveVitality(ctx.self(), 2))
                        .grace(6, ctx -> ctx.boost(ctx.self(), 2))),
                // Deploy (Ranged): Give an allied unit Vitality (2). Bonded: Give it Vitality (4) instead.
                card(CINTRIAN_ENCHANTRESS, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, Targets::alliedUnit,
                                (ctx, target) -> ctx.giveVitality(target, Conditions.bonded(ctx) ? 4 : 2))),
                // Deploy: Boost self by 3 for each allied Cintrian Royal Guard.
                card(CINTRIAN_ROYAL_GUARD, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), 3 * (int) ctx.otherAllyUnits().stream()
                                .filter(id -> ctx.state().def(id).id() == CINTRIAN_ROYAL_GUARD).count()))),
                // Deploy (Melee): Remove Shield from all units, then boost self by 3 for each Shield removed.
                card(KING_ROEGNER, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> {
                            var shielded = ctx.otherUnits().stream()
                                    .filter(id -> ctx.state().hasStatus(id, Status.SHIELD)).toList();
                            shielded.forEach(id -> ctx.remove(id, Status.SHIELD));
                            ctx.boost(ctx.self(), 3 * shielded.size());
                        }))),
                // Formation. Order: Damage an enemy unit by 4. Inspired: Duel an enemy unit instead.
                card(PRINCE_ANSEIS, CardScript.builder()
                        .deploy(Abilities.formation())
                        .orderTarget(OrderSpec.once(), Targets::enemyUnit, (ctx, target) -> {
                            if (Abilities.inspired(ctx)) {
                                ctx.duel(target);
                            } else {
                                ctx.damage(target, 4);
                            }
                        })),
                // Deploy: Gain Charges equal to the number of boosted allied units. Order: Damage an enemy
                // unit by 1. Charge: 1.
                card(VISSEGERD, CardScript.builder()
                        .deploy(ctx -> ctx.gainCharges(ctx.self(), (int) ctx.otherAllyUnits().stream()
                                .filter(id -> Board.isBoosted(ctx.state(), id)).count()))
                        .orderTarget(OrderSpec.charges(1), Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))),
                // Zeal. Order: Purify adjacent units.
                card(COODCOODAK, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.adjacent().forEach(ctx::purify))),
                // Order: Damage a unit by 1. Charge: 1. Whenever you play a Mage or a Spell, gain 1 Charge.
                card(CINTRIAN_SPELLWEAVER, CardScript.builder()
                        .orderTarget(OrderSpec.charges(1), Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .whenever(Reaction.UNIT_PLAYED, NorthernRealmsBaseSetCards.chargeWhen((ctx, card) -> ctx.state().hasCategory(card, "Mage")))
                        .whenever(Reaction.SPECIAL_PLAYED,
                                NorthernRealmsBaseSetCards.chargeWhen((ctx, card) -> ctx.state().hasCategory(card, "Spell")))));
    }

    /// The last in-scope cards (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Formation. Order: Look at 3 random cards from your deck. You may move 1 to the top of it.
                // Cooldown: 2 (The Envoy remembers the 3 cards while you decide.)
                card(CINTRIAN_ENVOY, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.cooldown(ENVOY_COOLDOWN), ctx -> {
                            ctx.random(ctx.deck(), ENVOY_LOOK).forEach(ctx::remember);
                            ctx.chooseOptional(ENVOY_CHOICE, PendingChoice.NO_MEMO);
                            ctx.then(ENVOY_FORGET);
                        })
                        .choice(ENVOY_CHOICE, ctx -> ctx.state().remembered(ctx.self()).stream()
                                        .filter(id -> ctx.state().zoneOf(id) == Zone.DECK).toList(),
                                (ctx, card) -> ctx.putOnTop(card))
                        .step(ENVOY_FORGET, ctx -> ctx.state().remembered(ctx.self()).forEach(ctx::forget))));
    }
}
