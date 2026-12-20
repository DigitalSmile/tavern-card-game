package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Leaders;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.LYRIAN_SCYTHEMAN;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMasterMirrorCards.VOLUNTEER;

/// Northern Realms cards around the leader ability (ADR 0020): six leader abilities and the two Radovids,
/// who give the leader ability charges or grow with its uses.
public final class NorthernRealmsLeaderCards {

    public static final int MOBILIZATION = 200170;
    public static final int ROYAL_INSPIRATION = 202116;
    public static final int PINCER_MANEUVER = 202187;
    public static final int UPRISING = 202574;
    public static final int KING_RADOVID_V = 203091;
    public static final int RADOVID_JUDGMENT = 203282;
    public static final int SHIELDWALL = 201595;
    public static final int INSPIRED_ZEAL = 200168;

    private static final String SOLDIER = "Soldier";
    private static final int MOBILIZATION_BOOST = 3;
    private static final int ROYAL_BOOST = 5;
    /// Royal Inspiration's memo: the target id above the Grace marks it had before the boost.
    private static final int MARK_BITS = 8;
    private static final int MARK_MASK = (1 << MARK_BITS) - 1;

    private NorthernRealmsLeaderCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Order: Spawn a base copy of an allied bronze Soldier on its row and boost both units by 3.
                card(MOBILIZATION, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets.where(Targets::alliedUnit,
                                (s, id) -> Targets.bronze(s, id) && s.hasCategory(id, SOLDIER)), (ctx, soldier) -> {
                            int copy = Leaders.nextInstance(ctx);
                            ctx.spawn(ctx.state().def(soldier).id(), ctx.side(),
                                    ctx.state().zoneOf(soldier).row().orElseThrow());
                            ctx.boost(soldier, MOBILIZATION_BOOST);
                            ctx.then(2, copy);
                        })
                        .step(2, ctx -> Leaders.boostSpawned(ctx, ctx.memo(), MOBILIZATION_BOOST))),
                // Order: Boost an allied unit by 5. If it triggered an allied unit's Grace ability, refresh the
                // Order and reduce the boost by 1. (The reduction is kept in the counter.)
                card(ROYAL_INSPIRATION, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, Math.max(0, ROYAL_BOOST - ctx.counter()));
                            ctx.then(2, target << MARK_BITS | ctx.state().marks(target) & MARK_MASK);
                        })
                        .step(2, ctx -> {
                            int target = ctx.memo() >>> MARK_BITS;
                            int before = ctx.memo() & MARK_MASK;
                            if (ctx.state().zoneOf(target).isRow() && (ctx.state().marks(target) & ~before) != 0) {
                                ctx.gainCharges(ctx.self(), 1);
                                ctx.addCounter(ctx.self(), 1);
                            }
                        })),
                // Order: Draw a non-Neutral card of your choice, then shuffle a card from your hand back into the
                // deck and Spawn a Volunteer on your Melee row. Charges: 2
                card(PINCER_MANEUVER, CardScript.builder()
                        .order(OrderSpec.charges(2), ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, ctx -> Targets.deck(ctx, (s, id) -> s.def(id).faction() != Faction.NEUTRAL),
                                (ctx, card) -> ctx.drawCard(card))
                        .step(2, ctx -> {
                            ctx.choose(3);
                            ctx.spawn(VOLUNTEER, ctx.side(), Row.MELEE);
                        })
                        .choice(3, EffectContext::hand, (ctx, card) -> ctx.shuffleIntoDeck(card))),
                // Order: Boost an allied unit by 1. Charges: 3. Once per game, once all Charges are used up, Spawn
                // and play a Lyrian Scytheman. (The counter marks the once.)
                card(UPRISING, CardScript.builder()
                        .order(OrderSpec.charges(3), ctx -> {
                            ctx.choose(1);
                            if (ctx.state().charges(ctx.self()) == 0 && ctx.counter() == 0) {
                                ctx.then(2);
                            }
                        })
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 1))
                        .step(2, ctx -> {
                            ctx.addCounter(ctx.self(), 1);
                            ctx.createAndPlay(LYRIAN_SCYTHEMAN);
                        })),
                // Deploy: If the base version of your leader ability has more than 1 Charge, give it an
                // additional Charge. Order: Repeat the Deploy ability.
                card(KING_RADOVID_V, CardScript.builder()
                        .deploy(NorthernRealmsLeaderCards::extraCharge)
                        .order(OrderSpec.once(), NorthernRealmsLeaderCards::extraCharge)),
                // Devotion: Once all leader Charges are used up, Summon self from your deck to your Melee row.
                // Order: Damage an enemy unit by 0. Increase this value by 1 for each time you used your leader
                // ability this game.
                card(RADOVID_JUDGMENT, CardScript.builder()
                        .wheneverIn(Zone.DECK, Reaction.ORDER_USED, Leaders.onChargesUsedUp(ctx -> {
                            if (Conditions.devotion(ctx)) {
                                ctx.summon(ctx.self(), Row.MELEE);
                            }
                        }))
                        .orderTarget(OrderSpec.once(), Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, ctx.state().leaderUses(ctx.side())))),
                // Order: Boost an allied unit by 2 and give it a Shield. Charges: 3
                card(SHIELDWALL, CardScript.builder()
                        .orderTarget(OrderSpec.charges(3), Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 2);
                            ctx.give(target, Status.SHIELD);
                        })),
                // Order: Boost an allied unit by 2. If it's a non-Neutral unit, also give it Zeal. Charges: 3
                card(INSPIRED_ZEAL, CardScript.builder()
                        .orderTarget(OrderSpec.charges(3), Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 2);
                            if (ctx.state().def(target).faction() != Faction.NEUTRAL) {
                                ctx.give(target, Status.ZEAL);
                            }
                        })));
    }

    private static void extraCharge(EffectContext ctx) {
        if (Leaders.baseCharges(ctx) > 1) {
            ctx.gainCharges(ctx.leader(), 1);
        }
    }
}
