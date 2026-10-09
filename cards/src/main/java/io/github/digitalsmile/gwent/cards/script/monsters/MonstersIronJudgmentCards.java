package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.script.Ability;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.DRONE;

/// The Monsters cards of the Iron Judgment set (the expansion's slice 3c): the Endregas and Kikimores, their
/// Drones and Armor. Each entry quotes the card text it implements.
public final class MonstersIronJudgmentCards {

    public static final int KIKIMORE_QUEEN = 202435;
    public static final int CAVE_TROLL = 202436;
    public static final int YGHERN = 202437;
    public static final int ENDREGA_QUEEN = 202438;
    public static final int ARMORED_ARACHAS = 202439;
    public static final int ENDREGA_LARVA = 202440;
    public static final int ENDREGA_WARRIOR = 202441;
    public static final int NATURAL_SELECTION = 202442;
    public static final int KIKIMORE_WORKER = 202443;
    public static final int ENDREGA_EGGS = 202444;

    private static final String INSECTOID = "Insectoid";
    private static final String ORGANIC = "Organic";

    private static final int ARACHAS_TIMER = 3;
    private static final int ARACHAS_BOOST = 12;
    private static final int NATURAL_SELECTION_DAMAGE = 4;
    private static final int EGGS_DRONES = 3;

    private MonstersIronJudgmentCards() {
    }

    public static List<ScriptedCard> all() {
        // Kikimore Queen: "Whenever this unit's Thrive is triggered, boost all allied Insectoids on this row by
        // 1" (the Queen, an Insectoid on the row, among them).
        Ability queenThrives = ctx -> ctx.thisRow().stream()
                .filter(id -> ctx.state().hasCategory(id, INSECTOID))
                .forEach(id -> ctx.boost(id, 1));
        return List.of(
                // Thrive. Whenever this unit's Thrive is triggered, boost all allied Insectoids on this row by 1.
                // Whenever you play an Organic card, trigger own Thrive. (Organic cards are specials.)
                card(KIKIMORE_QUEEN, MonstersKeywords.thrive(CardScript.builder(), 1, queenThrives)
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, special, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(special, ORGANIC)) {
                                MonstersKeywords.triggerThrive(ctx, 1, queenThrives);
                            }
                        })),
                // Defender.
                card(CAVE_TROLL, CardScript.builder().statuses(Status.DEFENDER)),
                // Deploy: Gain Armor equal to the number of cards in your hand. If this unit has no Armor, destroy
                // self.
                card(YGHERN, CardScript.builder()
                        .deploy(ctx -> {
                            int cards = ctx.hand().size();
                            if (cards > 0) {
                                ctx.gainArmor(ctx.self(), cards);
                            } else if (ctx.state().armor(ctx.self()) == 0) {
                                ctx.destroy(ctx.self());
                            }
                        })),
                // Deploy: Consume an allied unit and gain Armor equal to its provision cost. Barricade: At the end of
                // your turn, damage self by 1, then Spawn a Drone on this row. (The printed provision cost; a
                // token's is 0.)
                card(ENDREGA_QUEEN, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            int provision = ctx.state().def(target).provision();
                            MonstersKeywords.consume(ctx, target);
                            if (provision > 0) {
                                ctx.gainArmor(ctx.self(), provision);
                            }
                        })
                        .turnEnd(ctx -> {
                            if (Conditions.barricade(ctx)) {
                                ctx.damage(ctx.self(), 1);
                                ctx.spawn(DRONE, ctx.side(), ctx.row().orElseThrow());
                            }
                        })),
                // Deploy: If there is another card on this row, Lock self. Timer 3: If this row is full, boost self
                // by 12. (Any card: units and artifacts.)
                card(ARMORED_ARACHAS, CardScript.builder()
                        .deploy(ctx -> {
                            if (cardsOnRow(ctx.state(), ctx.self()) > 1) {
                                ctx.give(ctx.self(), Status.LOCK);
                            }
                        })
                        .timer(ARACHAS_TIMER, ctx -> {
                            var state = ctx.state();
                            if (state.zoneOf(ctx.self()).isRow() && cardsOnRow(state, ctx.self()) >= state.rules().rowLimit()) {
                                ctx.boost(ctx.self(), ARACHAS_BOOST);
                            }
                        })),
                // Thrive. Deploy: Spawn a base copy of self on this row.
                card(ENDREGA_LARVA, MonstersKeywords.thrive(CardScript.builder())
                        .deploy(ctx -> ctx.spawn(ctx.state().def(ctx.self()).id(), ctx.side(), ctx.row().orElseThrow()))),
                // Deploy: Consume your adjacent units. For each Consumed Insectoid, gain 1 Charge. Zeal. Order: Spawn
                // a Drone on this row. Charge: 1
                card(ENDREGA_WARRIOR, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .deploy(ctx -> {
                            int insectoids = 0;
                            for (int neighbour : ctx.adjacent()) {
                                if (ctx.state().hasCategory(neighbour, INSECTOID)) {
                                    insectoids++;
                                }
                                MonstersKeywords.consume(ctx, neighbour);
                            }
                            if (insectoids > 0) {
                                ctx.gainCharges(ctx.self(), insectoids);
                            }
                        })
                        .order(OrderSpec.charges(1), ctx -> ctx.spawn(DRONE, ctx.side(), ctx.row().orElseThrow()))),
                // Damage an enemy unit by 4, then Spawn a Drone on a random allied row for each point of excess
                // damage dealt.
                card(NATURAL_SELECTION, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, NATURAL_SELECTION_DAMAGE))
                        .deathblow((ctx, kill) -> {
                            for (int i = 0; i < kill.excess(); i++) {
                                ctx.spawn(DRONE, ctx.side(), Targets.randomRow(ctx));
                            }
                        })),
                // Whenever you play an Insectoid, gain 1 Armor. Exposed: Destroy self.
                card(KIKIMORE_WORKER, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, INSECTOID)) {
                                ctx.gainArmor(ctx.self(), 1);
                            }
                        })
                        .exposed(ctx -> ctx.destroy(ctx.self()))),
                // Deathwish: Spawn 3 Drones on this row.
                card(ENDREGA_EGGS, CardScript.builder()
                        .deathwish(ctx -> {
                            for (int i = 0; i < EGGS_DRONES; i++) {
                                ctx.spawn(DRONE, ctx.side(), ctx.row().orElseThrow());
                            }
                        })));
    }

    /// The cards (units and artifacts) on the board card's row.
    private static int cardsOnRow(GameState state, int id) {
        return state.cards(state.sideOf(id), state.zoneOf(id)).length;
    }
}
