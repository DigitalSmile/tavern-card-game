package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersIronJudgmentCards.KIKIMORE_WORKER;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.DRONE;

/// The Monsters cards of the Uroboros set (the expansion's slice 3e): the Kikimores and their Drones, the Ogroids and
/// Might, Lara Dorren and Vereena. Acid Spit's ability is the infusion [Infusions#ACID]. Each entry quotes the card
/// text it implements.
public final class MonstersUroborosCards {

    public static final int HIVE_MIND = 203226;
    public static final int ACID_SPIT = 203227;
    public static final int KIKIMORE_STALKER = 203228;
    public static final int KIKIMORE_HATCHLING = 203229;
    public static final int KING_CHRUM = 203263;
    public static final int TUGO_THE_ELDER = 203264;
    public static final int LORD_RIPTIDE = 203265;
    public static final int GIRDLE_OF_GIANT_STRENGTH = 203266;
    public static final int OGRE_WARRIOR = 203267;
    public static final int ENRAGED_CYCLOPS = 203268;
    public static final int LARA_DORREN = 203283;
    public static final int VEREENA = 203284;

    private static final String INSECTOID = "Insectoid";
    private static final String ORGANIC = "Organic";
    private static final String OGROID = "Ogroid";
    private static final String WILD_HUNT = "Wild Hunt";

    /// The bronze Kikimore units of the pool (Kikimore Warrior is a Syndicate card, out of scope), in card id order.
    private static final List<Integer> KIKIMORES = List.of(KIKIMORE_WORKER, KIKIMORE_STALKER, KIKIMORE_HATCHLING);
    private static final int HIVE_PICKS = 4;
    /// Hive Mind's counter: a pick per 2 bits (the Kikimore's index + 1, in the order chosen), the next pick to use
    /// above them, the turn of the last transform above that.
    private static final int PICK_BITS = 2;
    private static final int PICK_MASK = (1 << PICK_BITS) - 1;
    private static final int HIVE_NEXT_SHIFT = PICK_BITS * HIVE_PICKS;
    private static final int HIVE_NEXT_MASK = 7;
    private static final int HIVE_TURN_SHIFT = 12;
    private static final int HATCHLING_COOLDOWN = 1;
    private static final int MIGHT_POWER = 10;
    private static final int GIRDLE_BOOST = 10;
    private static final int OGRE_BOOST = 2;
    private static final int CYCLOPS_TIMER = 7;
    private static final int CYCLOPS_BASE_POWER = 10;
    private static final int LARA_BOOST = 2;
    private static final int VEREENA_BLEEDING = 4;
    private static final int CHRUM_MIGHT = 80;

    private MonstersUroborosCards() {
    }

    public static List<ScriptedCard> all() {
        // Kikimore Hatchling: "Whenever you play an Organic card, boost self by 1" (units and specials).
        ReactionAbility organic = (ctx, player, played, _) -> {
            if (player == ctx.side() && ctx.state().hasCategory(played, ORGANIC)) {
                ctx.boost(ctx.self(), 1);
            }
        };
        return List.of(
                // Choose 4 different bronze Kikimore units. While in your graveyard, the first time you Spawn a Drone on
                // the battlefield each allied turn, transform it into the next chosen Kikimore unit. (The pool has three:
                // Kikimore Worker, Stalker and Hatchling, so all three are chosen in an order; then no more transforms.)
                card(HIVE_MIND, CardScript.builder()
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, (ctx, catalog) -> KIKIMORES.stream().filter(id -> !picks(ctx.counter()).contains(id))
                                .map(catalog::require).toList(), (ctx, kikimore) -> {
                                    int picked = picks(ctx.counter()).size();
                                    ctx.addCounter(ctx.self(), (KIKIMORES.indexOf(kikimore) + 1) << (PICK_BITS * picked));
                                    if (picked + 1 < Math.min(HIVE_PICKS, KIKIMORES.size())) {
                                        ctx.chooseCard(1);
                                    }
                                })
                        .wheneverIn(Zone.GRAVEYARD, Reaction.UNIT_SPAWNED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            int counter = ctx.counter();
                            var picks = picks(counter);
                            int next = (counter >> HIVE_NEXT_SHIFT) & HIVE_NEXT_MASK;
                            if (player != ctx.side() || state.activePlayer() != ctx.side() || state.def(unit).id() != DRONE
                                    || (counter >> HIVE_TURN_SHIFT) == state.turn() || next >= picks.size()
                                    || !Board.isOnBoard(state, unit)) {
                                return;
                            }
                            ctx.transform(unit, picks.get(next));
                            int updated = (state.turn() << HIVE_TURN_SHIFT) | ((next + 1) << HIVE_NEXT_SHIFT)
                                    | (counter & ((1 << HIVE_NEXT_SHIFT) - 1));
                            ctx.addCounter(ctx.self(), updated - counter);
                        })),
                // Infuse an enemy unit with "If this unit has more than 1 power, whenever your opponent Spawns one or more
                // units, damage self by 1. When own power reaches 1, Infuse this ability to adjacent units which don't
                // have it".
                card(ACID_SPIT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.infuse(target, Infusions.ACID))),
                // Veil. Zeal. Order (Predator): Damage an enemy unit by 1 or Consume an allied Drone. Charge: 1 Whenever
                // you Spawn one or more Insectoids, gain a Charge. (Predator narrows both; a Charge per Insectoid
                // Spawned on your side.)
                card(KIKIMORE_STALKER, CardScript.builder()
                        .statuses(Status.VEIL, Status.ZEAL)
                        .order(OrderSpec.charges(1), ctx -> ctx.choose(1))
                        .choice(1, MonstersKeywords.predator(ctx -> Stream.concat(ctx.enemyUnits().stream(),
                                ctx.otherAllyUnits().stream().filter(id -> ctx.state().def(id).id() == DRONE)).toList()),
                                (ctx, target) -> {
                                    if (ctx.state().sideOf(target) == ctx.side()) {
                                        MonstersKeywords.consume(ctx, target);
                                    } else {
                                        ctx.damage(target, 1);
                                    }
                                })
                        .whenever(Reaction.UNIT_SPAWNED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && unit != ctx.self() && ctx.state().hasCategory(unit, INSECTOID)) {
                                ctx.gainCharges(ctx.self(), 1);
                            }
                        })),
                // Order: Remove 1 boost from self, then Spawn a Drone on this row. Cooldown: 1 Whenever you play an
                // Organic card, boost self by 1. (The Order waits for a boost; removing it is no damage.)
                card(KIKIMORE_HATCHLING, CardScript.builder()
                        .order(OrderSpec.cooldown(HATCHLING_COOLDOWN), Board::isBoosted, ctx -> {
                            var state = ctx.state();
                            ctx.setPower(ctx.self(), state.power(ctx.self()) - 1);
                            ctx.spawn(DRONE, state.sideOf(ctx.self()), Board.rowOf(state, ctx.self()).orElseThrow());
                        })
                        .whenever(Reaction.UNIT_PLAYED, organic)
                        .whenever(Reaction.SPECIAL_PLAYED, organic)),
                // Deploy (Might): Gain Resilience. The base power of this card is equal to the number of Ogroids in your
                // starting deck. (Set at the start of the game; a card that was not in the starting deck sets it on
                // Deploy, before Might is checked.)
                card(KING_CHRUM, CardScript.builder()
                        .gameStart(MonstersUroborosCards::chrumBasePower)
                        .deploy(ctx -> {
                            if (!ctx.state().fromStartingDeck(ctx.self())) {
                                chrumBasePower(ctx);
                            }
                            ctx.then(CHRUM_MIGHT);
                        })
                        .step(CHRUM_MIGHT, ctx -> {
                            if (Board.isOnBoard(ctx.state(), ctx.self()) && MonstersKeywords.might(ctx)) {
                                ctx.give(ctx.self(), Status.RESILIENCE);
                            }
                        })),
                // At the end of your turn, boost the lowest-power unit you control by 1. Might: Boost all lowest-power
                // units you control by 1 instead. (Himself included.)
                card(TUGO_THE_ELDER, CardScript.builder()
                        .turnEnd(ctx -> {
                            var state = ctx.state();
                            if (MonstersKeywords.might(ctx)) {
                                Board.lowestPower(state, ctx.allyUnits()).forEach(id -> ctx.boost(id, 1));
                            } else {
                                Board.lowestOne(state, ctx.allyUnits()).ifPresent(id -> ctx.boost(id, 1));
                            }
                        })),
                // Deploy (Melee): Clash with the highest-power enemy unit. Might: At the end of your turn, while in hand,
                // gain 1 Armor.
                card(LORD_RIPTIDE, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> Targets.highestEnemy(ctx)
                                .ifPresent(enemy -> SkelligeKeywords.clash(ctx, ctx.self(), enemy))))
                        .wheneverIn(Zone.HAND, Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            if (player == ctx.side() && MonstersKeywords.might(ctx)) {
                                ctx.gainArmor(ctx.self(), 1);
                            }
                        })),
                // Boost an allied unit by 10. Might: When you play an Ogroid, play self from your graveyard and gain
                // Doomed. (Might is checked with the Ogroid on the board; Doomed comes first, so it is banished after.)
                card(GIRDLE_OF_GIANT_STRENGTH, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, GIRDLE_BOOST))
                        .wheneverIn(Zone.GRAVEYARD, Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, OGROID) && MonstersKeywords.might(ctx)) {
                                ctx.give(ctx.self(), Status.DOOMED);
                                ctx.playFromGraveyard(ctx.self());
                            }
                        })),
                // Deploy: Boost self by 2 for each allied unit with 10 or more power. (Other allied units.)
                card(OGRE_WARRIOR, CardScript.builder()
                        .deploy(ctx -> {
                            int mighty = (int) ctx.otherAllyUnits().stream()
                                    .filter(id -> ctx.state().power(id) >= MIGHT_POWER).count();
                            if (mighty > 0) {
                                ctx.boost(ctx.self(), OGRE_BOOST * mighty);
                            }
                        })),
                // Timer 7: Set own base power to 10. Deploy: Reduce the Timer by 1 for each Ogroid in your hand.
                card(ENRAGED_CYCLOPS, CardScript.builder()
                        .timer(CYCLOPS_TIMER, ctx -> ctx.increaseBasePower(ctx.self(),
                                CYCLOPS_BASE_POWER - ctx.state().basePower(ctx.self())))
                        .deploy(ctx -> {
                            int ogroids = (int) ctx.hand().stream().filter(id -> ctx.state().hasCategory(id, OGROID)).count();
                            if (ogroids > 0) {
                                ctx.setTimer(ctx.self(), Math.max(0, ctx.state().timer(ctx.self()) - ogroids));
                            }
                        })),
                // Disloyal. Deploy: Damage self by the total duration of Frost on enemy rows. Deathwish: Boost all enemy
                // units by 2. When your opponent plays a gold Wild Hunt unit while Lara Dorren is in your graveyard, they
                // also replay Lara Dorren from your graveyard and give it Doomed. (Her Deploy reads the rows of the
                // opponent of whoever played her; her Deathwish boosts the units facing the side she died on; Doomed
                // comes before the replay.)
                card(LARA_DORREN, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> {
                            int frost = MonstersCursedToadCards.frostDuration(ctx.state(), ctx.enemy());
                            if (frost > 0) {
                                ctx.damage(ctx.self(), frost);
                            }
                        })
                        .deathwish(ctx -> ctx.enemyUnits().forEach(id -> ctx.boost(id, LARA_BOOST)))
                        .wheneverIn(Zone.GRAVEYARD, Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player == ctx.enemy() && state.def(unit).color() == CardColor.GOLD
                                    && state.hasCategory(unit, WILD_HUNT)) {
                                ctx.give(ctx.self(), Status.DOOMED);
                                ctx.playFromGraveyard(ctx.self(), ctx.enemy());
                            }
                        })),
                // Deploy: Give an enemy unit Bleeding (4). Bleeding enemy units cannot be boosted.
                card(VEREENA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, VEREENA_BLEEDING))
                        .blocksBoosts((state, self, target) -> state.sideOf(target) != state.sideOf(self)
                                && state.vitality(target) < 0)));
    }

    /// The infused ability of [Infusions#ACID] (Acid Spit): "If this unit has more than 1 power, whenever your opponent
    /// Spawns one or more units, damage self by 1. When own power reaches 1, Infuse this ability to adjacent units which
    /// don't have it". (A damage per unit Spawned on the opponent's side; reaching 1 is through damage.)
    public static CardScript acid() {
        return CardScript.builder()
                .whenever(Reaction.UNIT_SPAWNED, (ctx, player, _, _) -> {
                    if (player == ctx.enemy() && ctx.state().power(ctx.self()) > 1) {
                        ctx.damage(ctx.self(), 1);
                    }
                })
                .whenever(Reaction.UNIT_DAMAGED, (ctx, _, unit, _) -> {
                    var state = ctx.state();
                    if (unit == ctx.self() && state.power(ctx.self()) == 1) {
                        Board.adjacent(state, ctx.self()).stream()
                                .filter(id -> (state.infusions(id) & (1 << Infusions.ACID)) == 0)
                                .forEach(id -> ctx.infuse(id, Infusions.ACID));
                    }
                })
                .build();
    }

    /// The chosen Kikimores in Hive Mind's counter, in the order chosen.
    private static List<Integer> picks(int counter) {
        var picks = new ArrayList<Integer>(HIVE_PICKS);
        for (int i = 0; i < HIVE_PICKS; i++) {
            int index = (counter >> (PICK_BITS * i)) & PICK_MASK;
            if (index > 0) {
                picks.add(KIKIMORES.get(index - 1));
            }
        }
        return picks;
    }

    /// King Chrum's base power: the Ogroids in the controller's starting deck (himself included), by their definitions.
    private static void chrumBasePower(EffectContext ctx) {
        int ogroids = (int) ctx.startingDeck(ctx.side()).stream()
                .filter(id -> ctx.state().def(id).categories().contains(OGROID)).count();
        int base = ctx.state().basePower(ctx.self());
        if (ogroids != base) {
            ctx.increaseBasePower(ctx.self(), ogroids - base);
        }
    }
}
