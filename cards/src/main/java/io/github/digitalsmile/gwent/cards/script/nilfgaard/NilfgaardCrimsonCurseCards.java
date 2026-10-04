package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Nilfgaard cards of M2 slice 14 (ADR 0024): the Crimson Curse set's unscripted Nilfgaard cards.
public final class NilfgaardCrimsonCurseCards {

    public static final int DUCHESS_INFORMANT = 202248;
    public static final int MILTON_DE_PEYRAC_PEYRAN = 202238;
    public static final int PALMERIN_DE_LAUNFAL = 202237;
    public static final int RODERICK_OF_DUN_TYNNE = 202240;
    public static final int TOURNEY_SHAELMAAR = 202241;

    private static final int MILTON_BOOST = 3;
    /// Milton's counter: the round above the last boost he saw given to an enemy unit.
    private static final int ROUND_FACTOR = 1000;
    private static final int PALMERIN_LOOK = 3;
    private static final int RODERICK_LOOK = 2;
    /// Roderick's memo: two instance ids + 1, [#ID_BITS] bits each.
    private static final int ID_BITS = 15;
    private static final int ID_MASK = (1 << ID_BITS) - 1;
    private static final int SHAELMAAR_DAMAGE = 7;
    private static final int SHAELMAAR_BOOST = 2;

    private NilfgaardCrimsonCurseCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Disloyal. Deploy: Spawn and play a base copy of a non-Disloyal bronze enemy unit.
                card(DUCHESS_INFORMANT, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> Targets.bronze(s, id)
                                        && !Targets.keyword("disloyal").test(s, id)),
                                (ctx, unit) -> ctx.createAndPlay(ctx.state().def(unit).id()))),
                // Deploy: Boost an enemy unit by 3, then boost self by 3. Order: Boost self by the last boost you
                // gave to an enemy unit this round. (A boost of an enemy unit during your turn counts as yours.)
                card(MILTON_DE_PEYRAC_PEYRAN, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.boost(target, MILTON_BOOST);
                            ctx.boost(ctx.self(), MILTON_BOOST);
                        })
                        .whenever(Reaction.BOOSTED, (ctx, player, _, amount) -> {
                            if (player == ctx.enemy() && ctx.state().activePlayer() == ctx.side() && amount > 0) {
                                int value = ctx.state().round() * ROUND_FACTOR + Math.min(amount, ROUND_FACTOR - 1);
                                ctx.addCounter(ctx.self(), value - ctx.counter());
                            }
                        })
                        .order(OrderSpec.once(), ctx -> {
                            if (ctx.counter() / ROUND_FACTOR == ctx.state().round()) {
                                ctx.boost(ctx.self(), ctx.counter() % ROUND_FACTOR);
                            }
                        })),
                // Deploy: Choose an unboosted enemy unit, then play the top card from your deck and boost that unit
                // by that card's provision cost. If you control Milton de Peyrac-Peyran, you may choose from the top
                // 3 cards of your deck instead. (The top card is among the three, so the choice covers "may".)
                card(PALMERIN_DE_LAUNFAL, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> !Board.isBoosted(s, id)), (ctx, target) -> {
                            if (Conditions.controls(ctx, MILTON_DE_PEYRAC_PEYRAN)) {
                                ctx.choose(2, target);
                            } else {
                                Targets.topOfDeck(ctx, ctx.side(), 1).forEach(card -> playAndBoost(ctx, card, target));
                            }
                        })
                        .choice(2, ctx -> Targets.topOfDeck(ctx, ctx.side(), PALMERIN_LOOK),
                                (ctx, card) -> playAndBoost(ctx, card, ctx.memo()))),
                // Disloyal. Deploy: Look at 2 random gold cards from your deck, then play 1 of them.
                card(RODERICK_OF_DUN_TYNNE, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> {
                            var picks = ctx.random(Targets.deck(ctx, (s, id) -> s.def(id).color() == CardColor.GOLD),
                                    RODERICK_LOOK);
                            if (!picks.isEmpty()) {
                                ctx.choose(1, pack(picks));
                            }
                        })
                        .choice(1, ctx -> unpack(ctx.memo()), (ctx, card) -> ctx.playFromDeck(card))),
                // Deploy (Melee): Damage an enemy Nilfgaard unit by 7. Deploy (Ranged): Boost self by 2 for each
                // non-Neutral allied unit from a different faction than your starting one.
                card(TOURNEY_SHAELMAAR, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.row().orElseThrow() == Row.MELEE) {
                                ctx.choose(1);
                            } else {
                                var starting = ctx.state().def(ctx.leader()).faction();
                                long others = ctx.otherAllyUnits().stream().map(id -> ctx.state().def(id).faction())
                                        .filter(f -> f != Faction.NEUTRAL && f != starting).count();
                                ctx.boost(ctx.self(), SHAELMAAR_BOOST * (int) others);
                            }
                        })
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.def(id).faction() == Faction.NILFGAARD),
                                (ctx, target) -> ctx.damage(target, SHAELMAAR_DAMAGE))));
    }

    private static void playAndBoost(EffectContext ctx, int card, int target) {
        ctx.boost(target, ctx.state().def(card).provision());
        ctx.playFromDeck(card);
    }

    private static int pack(List<Integer> ids) {
        int memo = 0;
        for (int i = 0; i < ids.size(); i++) {
            memo |= (ids.get(i) + 1) << (i * ID_BITS);
        }
        return memo;
    }

    private static List<Integer> unpack(int memo) {
        var ids = new ArrayList<Integer>();
        for (int value = memo; (value & ID_MASK) != 0; value >>>= ID_BITS) {
            ids.add((value & ID_MASK) - 1);
        }
        return ids;
    }
}
