package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.cards.script.common.Statuses;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;


/// Nilfgaard cards. Each entry quotes the card text it implements.
public final class NilfgaardCards {

    public static final int PETER_SAAR_GWYNLEVE = 162204;
    public static final int VANHEMAR = 162207;
    public static final int NILFGAARDIAN_KNIGHT = 162318;
    public static final int STANDARD_BEARER = 200294;
    public static final int ALBA_ARMORED_CAVALRY = 200296;
    public static final int VINCENT_VAN_MOORLEHEM = 202543;
    public static final int IMPERA_BRIGADE = 162307;
    public static final int EMISSARY = 162314;
    public static final int MASTER_OF_DISGUISE = 201616;
    public static final int VAN_MOORLEHEM_HUNTER = 202547;
    public static final int THIRSTY_DAME = 202551;
    public static final int SEDITIOUS_ARISTOCRATS = 202665;
    public static final int CAHIR_DYFFRYN = 162104;
    public static final int RECRUIT = 201617;
    public static final int IMPRISONMENT = 200162;
    public static final int COLLAR = 202542;

    private NilfgaardCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Deploy: Reset the power of a unit.
                card(PETER_SAAR_GWYNLEVE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.reset(target))),
                // Deploy (Ranged): Destroy a Locked enemy unit.
                card(VANHEMAR, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.hasStatus(id, Status.LOCK)),
                                (ctx, target) -> ctx.destroy(target))),
                // Deploy: Boost an enemy unit by 2.
                card(NILFGAARDIAN_KNIGHT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.boost(target, 2))),
                // Deploy: Boost self by 1 for each boosted enemy unit.
                card(STANDARD_BEARER, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(),
                                (int) ctx.enemyUnits().stream().filter(id -> Board.isBoosted(ctx.state(), id)).count()))),
                // Deploy (Melee): Lock an enemy unit.
                card(ALBA_ARMORED_CAVALRY, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.LOCK))),
                // Deploy: Destroy an enemy unit with a status.
                card(VINCENT_VAN_MOORLEHEM, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::enemyUnit, Statuses::any),
                                (ctx, target) -> ctx.destroy(target))),
                // Deploy: Damage all Spying units on the opposite row by 1.
                card(IMPERA_BRIGADE, CardScript.builder()
                        .deploy(ctx -> ctx.oppositeRow().stream()
                                .filter(id -> ctx.state().hasStatus(id, Status.SPYING))
                                .forEach(id -> ctx.damage(id, 1)))),
                // Disloyal. Deploy: Boost an allied unit by 7.
                card(EMISSARY, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 7))),
                // At the end of your turn, if there is a Locked enemy unit, boost self by 1.
                card(MASTER_OF_DISGUISE, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (ctx.enemyUnits().stream().anyMatch(id -> ctx.state().hasStatus(id, Status.LOCK))) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy (Melee): Give an enemy unit Bleeding (2). Deploy (Ranged): Lock a unit.
                card(VAN_MOORLEHEM_HUNTER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElse(Row.MELEE) == Row.MELEE ? 1 : 2))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, 2))
                        .choice(2, Targets::anyUnit, (ctx, target) -> ctx.give(target, Status.LOCK))),
                // Whenever an enemy unit receives a status, boost self by 1.
                card(THIRSTY_DAME, CardScript.builder()
                        .whenever(Reaction.STATUS_GAINED, (ctx, player, _, _) -> {
                            if (player == ctx.enemy()) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy: Boost self by 1 for each Spying enemy unit. Whenever an enemy unit gains Spying, boost self by 1.
                card(SEDITIOUS_ARISTOCRATS, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(),
                                (int) ctx.enemyUnits().stream().filter(id -> ctx.state().hasStatus(id, Status.SPYING)).count()))
                        .whenever(Reaction.STATUS_GAINED, (ctx, player, _, status) -> {
                            if (player == ctx.enemy() && status == Status.SPYING.ordinal()) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Melee: Whenever an enemy unit receives a boost during your turn, boost self by the same amount.
                card(CAHIR_DYFFRYN, CardScript.builder()
                        .whenever(Reaction.BOOSTED, (ctx, player, _, amount) -> {
                            if (player == ctx.enemy() && ctx.state().activePlayer() == ctx.side()
                                    && ctx.state().zoneOf(ctx.self()) == Row.MELEE.zone()) {
                                ctx.boost(ctx.self(), amount);
                            }
                        })),
                // Order: Play a bronze Soldier from your deck, then shuffle self into your deck.
                card(RECRUIT, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::deckUnits, (s, id) -> s.def(id).color() == CardColor.BRONZE
                                        && s.hasCategory(id, "Soldier")),
                                (ctx, target) -> {
                                    ctx.playFromDeck(target);
                                    ctx.shuffleIntoDeck(ctx.self());
                                })),
                // Order: Lock an enemy unit and damage it by 3. Charges: 2
                card(IMPRISONMENT, CardScript.builder()
                        .order(OrderSpec.charges(2), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.give(target, Status.LOCK);
                            ctx.damage(target, 3);
                        })),
                // Order: Lock an enemy unit and damage it by 3.
                card(COLLAR, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.give(target, Status.LOCK);
                            ctx.damage(target, 3);
                        })));
    }
}
