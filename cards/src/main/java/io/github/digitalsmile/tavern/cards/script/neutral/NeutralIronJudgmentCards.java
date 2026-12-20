package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.rules.card.Faction.NEUTRAL;

/// Neutral cards of the Iron Judgment set (ADR 0028), with Knickers (no mechanic in the text),
/// Olgierd: Immortal and Living Armor (fixed power, power that follows the armor; ADR 0034).
public final class NeutralIronJudgmentCards {

    public static final int GERALT_AXII = 202396;
    public static final int IRIS_SHADE = 202399;
    public static final int ONE_EYED_BETSY = 202401;
    public static final int VLODIMIR_VON_EVEREC = 202402;
    public static final int FREE_COMPANY = 202403;
    public static final int SURRENDER = 202406;
    public static final int IRON_FALCON_KNIFE_JUGGLER = 202408;
    public static final int IRON_FALCON_TROUBADOUR = 202410;
    public static final int WAGON = 202412;
    public static final int SAPPER = 202414;
    public static final int HIGHWAYMEN = 202415;
    public static final int ARMORERS_WORKSHOP = 202416;
    public static final int KNICKERS = 202397;
    public static final int OLGIERD_IMMORTAL = 202398;
    public static final int LIVING_ARMOR = 202404;
    public static final int PIERCING_MISSILE = 202411;
    public static final int IRON_FALCON_INFANTRY = 202409;
    public static final int WAGENBURG = 202407;
    public static final int MANTLET = 202413;
    public static final int GASCON_IRON_FALCON = 202400;
    public static final int ARMORY = 202405;

    private static final String WITCHER = "Witcher";
    private static final String BOMB = "Bomb";
    private static final int BETSY_DRAWS = 2;
    private static final int FREE_COMPANY_COOLDOWN = 3;
    private static final int SURRENDER_AMOUNT = 2;
    private static final int WORKSHOP = 2;
    private static final int WORKSHOP_WITH_ANOTHER = 3;

    private NeutralIronJudgmentCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        return List.of(
                // Deploy: Seize a unit with power up to the number of allied Witchers on this row.
                card(GERALT_AXII, CardScript.builder()
                        .deployTarget(ctx -> {
                            long witchers = ctx.thisRow().stream().filter(id -> ctx.state().hasCategory(id, WITCHER)).count();
                            return ctx.enemyUnits().stream().filter(id -> ctx.state().power(id) <= witchers).toList();
                        }, (ctx, target) -> ctx.seize(target))),
                // Deploy: Remove a unit's Armor and boost self by that amount.
                card(IRIS_SHADE, CardScript.builder()
                        .deployTarget(ctx -> ctx.otherUnits().stream().filter(id -> ctx.state().armor(id) > 0).toList(),
                                (ctx, target) -> {
                                    int armor = ctx.state().armor(target);
                                    ctx.loseArmor(target, armor);
                                    ctx.boost(ctx.self(), armor);
                                })),
                // Deploy: Draw up to 2 Bonded units, then shuffle the same number of cards back into your deck.
                // Order: Replay an allied Bonded unit. (The topmost Bonded units are drawn; the step counts the
                // cards that arrived.)
                card(ONE_EYED_BETSY, CardScript.builder()
                        .deploy(ctx -> {
                            topBonded(ctx, BETSY_DRAWS).forEach(ctx::drawCard);
                            ctx.then(1, ctx.hand().size());
                        })
                        .step(1, ctx -> {
                            int drawn = ctx.hand().size() - ctx.memo();
                            if (drawn > 0) {
                                ctx.chooseUpTo(2, drawn);
                            }
                        })
                        .choice(2, EffectContext::hand, (ctx, card) -> ctx.shuffleIntoDeck(card))
                        .order(OrderSpec.once(), ctx -> ctx.choose(3))
                        .choice(3, ctx -> ctx.otherAllyUnits().stream().filter(id -> Targets.bondedUnit(ctx.state(), id)).toList(),
                                Abilities::replay)),
                // Deploy: Swap a unit's power with Armor.
                card(VLODIMIR_VON_EVEREC, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> {
                            int power = ctx.state().power(target);
                            int armor = ctx.state().armor(target);
                            if (power > armor) {
                                ctx.gainArmor(target, power - armor);
                            } else {
                                ctx.loseArmor(target, armor - power);
                            }
                            ctx.setPower(target, armor);
                        })),
                // Order: Choose an allied Bonded unit, then play its top copy from your deck. Cooldown: 3
                card(FREE_COMPANY, CardScript.builder()
                        .orderTarget(OrderSpec.cooldown(FREE_COMPANY_COOLDOWN), ctx -> ctx.allyUnits().stream()
                                        .filter(id -> Targets.bondedUnit(ctx.state(), id) && topCopy(ctx, id) >= 0).toList(),
                                (ctx, unit) -> ctx.playFromDeck(topCopy(ctx, unit)))),
                // Remove 2 Armor from all units on a row and damage them by 2.
                card(SURRENDER, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, EffectContext::allRows, (ctx, row) -> ctx.unitsOn(row).forEach(unit -> {
                            ctx.loseArmor(unit, SURRENDER_AMOUNT);
                            ctx.damage(unit, SURRENDER_AMOUNT);
                        }))),
                // Zeal. Order: Damage an enemy unit by 1. Bonded: Also give it Bleeding (1). Whenever you play a
                // Bonded unit, refresh the Order.
                card(IRON_FALCON_KNIFE_JUGGLER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1, Conditions.bonded(ctx) ? 1 : 0))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 1);
                            if (ctx.memo() == 1) {
                                ctx.giveBleeding(target, 1);
                            }
                        })
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && Targets.bondedUnit(ctx.state(), unit)) {
                                ctx.resetOrder(ctx.self());
                            }
                        })),
                // Deploy: Spawn a 1-power Locked copy of a Bonded unit from your starting deck on this row.
                card(IRON_FALCON_TROUBADOUR, CardScript.builder()
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.startingDeck(false, Sources.unit().and(Sources.keyword("bonded"))),
                                (ctx, cardId) -> ctx.spawnAt(cardId, ctx.side(), ctx.row().orElseThrow(), -1, 1,
                                        Status.LOCK))),
                // Deploy: Banish the bronze unit to the right, then gain Resilience. Order: Transform self into a
                // base copy of the Banished unit. Exposed: Purify self. (The counter keeps the Banished card id.)
                card(WAGON, CardScript.builder()
                        .deploy(ctx -> {
                            Board.rightOf(ctx.state(), ctx.self())
                                    .filter(id -> Targets.unit(ctx.state(), id) && Targets.bronze(ctx.state(), id))
                                    .ifPresent(id -> {
                                        ctx.banish(id);
                                        ctx.addCounter(ctx.self(), ctx.state().def(id).id() - ctx.counter());
                                    });
                            ctx.give(ctx.self(), Status.RESILIENCE);
                        })
                        .order(OrderSpec.once(), (state, self) -> state.counter(self) > 0,
                                ctx -> ctx.transform(ctx.self(), ctx.counter()))
                        .exposed(ctx -> ctx.purify(ctx.self()))),
                // Deploy: Play a Bomb from your hand, then draw a card. Barricade: Whenever you play a Bomb,
                // damage a random enemy unit by 1.
                card(SAPPER, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, ctx -> Targets.hand(ctx, Targets.category(BOMB)), (ctx, bomb) -> ctx.playFromHand(bomb))
                        .step(2, ctx -> ctx.draw(ctx.side()))
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, card, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(card, BOMB) && Conditions.barricade(ctx)) {
                                ctx.random(ctx.enemyUnits()).ifPresent(target -> ctx.damage(target, 1));
                            }
                        })),
                // When you play a Bonded unit that you already control a copy of, Summon self from your deck to
                // your Melee row. Exposed: Move self to the top of your deck.
                card(HIGHWAYMEN, CardScript.builder()
                        .wheneverIn(Zone.DECK, Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && Targets.bondedUnit(ctx.state(), unit) && hasCopy(ctx.state(), player, unit)) {
                                ctx.summonFrom(ctx.self(), Zone.DECK, Row.MELEE, -1);
                            }
                        })
                        .exposed(ctx -> ctx.putOnTop(ctx.self()))),
                // Boost 3 adjacent units by 2 and give them 2 Armor. If you have an Armorer's Workshop in your
                // graveyard, boost 3 adjacent units by 3 and give them 3 Armor instead.
                card(ARMORERS_WORKSHOP, CardScript.builder()
                        .deployTarget(Targets::alliedUnit, (ctx, center) -> {
                            boolean another = !Targets.graveyard(ctx, ctx.side(),
                                    (s, id) -> id != ctx.self() && s.def(id).id() == ARMORERS_WORKSHOP).isEmpty();
                            int amount = another ? WORKSHOP_WITH_ANOTHER : WORKSHOP;
                            var units = new ArrayList<Integer>(List.of(center));
                            units.addAll(Board.adjacent(ctx.state(), center));
                            units.forEach(unit -> {
                                ctx.boost(unit, amount);
                                ctx.gainArmor(unit, amount);
                            });
                        })),
                // Damage an enemy unit by 4, ignoring its Armor.
                card(PIERCING_MISSILE, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.damageIgnoringArmor(target, 4))),
                // At the end of your turn, boost self by 1 if this is the only card on its row.
                // Bonded: At the end of your turn, boost self by 1 instead.
                card(IRON_FALCON_INFANTRY, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (Conditions.bonded(ctx) || ctx.thisRow().size() == 1) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Barricade: At the end of your turn, give 1 Armor to adjacent units.
                card(WAGENBURG, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (Conditions.barricade(ctx)) {
                                ctx.adjacent().forEach(id -> ctx.gainArmor(id, 1));
                            }
                        })),
                // Melee: Whenever you play a unit, give it 1 Armor. Barricade: Give it 2 Armor instead.
                card(MANTLET, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, subject, _) -> {
                            if (player == ctx.side() && ctx.state().zoneOf(ctx.self()) == Row.MELEE.zone()) {
                                ctx.gainArmor(subject, Conditions.barricade(ctx) ? 2 : 1);
                            }
                        })),
                // Deploy: Create and play a bronze Neutral Bandit unit.
                card(GASCON_IRON_FALCON, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.bronze().and(Sources.unit())
                                .and(Sources.faction(NEUTRAL)).and(Sources.category("Bandit"))),
                                EffectContext::createAndPlay)),
                // Resilience. Deploy: Boost an allied unit by 6. Order: Give an allied unit 3 Armor.
                card(ARMORY, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.choose(1))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 6))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.gainArmor(target, 3))));
    }

    /// The topmost `n` Bonded units of the controller's deck.
    private static List<Integer> topBonded(EffectContext ctx, int n) {
        var found = new ArrayList<Integer>();
        var deck = ctx.deck();
        for (int i = deck.size() - 1; i >= 0 && found.size() < n; i--) {
            if (Targets.bondedUnit(ctx.state(), deck.get(i))) {
                found.add(deck.get(i));
            }
        }
        return found;
    }

    /// The topmost deck copy of `unit`'s card, or -1.
    private static int topCopy(EffectContext ctx, int unit) {
        int cardId = ctx.state().def(unit).id();
        return Targets.topOfDeck(ctx, ctx.side(), (s, id) -> s.def(id).id() == cardId).orElse(-1);
    }

    /// Whether `player` controls another copy of `unit`'s card on the board.
    private static boolean hasCopy(GameView state, int player, int unit) {
        int cardId = state.def(unit).id();
        return Board.cards(state, player).stream().anyMatch(id -> id != unit && state.def(id).id() == cardId);
    }

    /// The last in-scope cards (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // This unit may raid the battlefield to aid you in battle. (The text names no mechanic: a unit
                // without ability.)
                card(KNICKERS, CardScript.builder()),
                // This card's power cannot be changed by other abilities.
                card(OLGIERD_IMMORTAL, CardScript.builder().fixedPower()),
                // This unit's power is always equal to its Armor.
                card(LIVING_ARMOR, CardScript.builder().powerIsArmor()));
    }
}
