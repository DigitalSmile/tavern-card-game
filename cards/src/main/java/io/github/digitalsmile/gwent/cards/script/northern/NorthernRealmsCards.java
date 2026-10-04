package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;


/// Northern Realms cards. Each entry quotes the card text it implements.
public final class NorthernRealmsCards {

    public static final int KAEDWENI_SERGEANT = 122214;
    public static final int SILE_DE_TANSARVILLE = 122205;
    public static final int MARGARITA_LAUX_ANTILLE = 122211;
    public static final int NENNEKE = 122212;
    public static final int BALLISTA = 122301;
    public static final int FIELD_MEDIC = 122312;
    public static final int AEDIRNIAN_MAULER = 200540;
    public static final int KAEDWENI_KNIGHT = 201622;
    public static final int LYRIAN_LANDSKNECHT = 202156;
    public static final int RADOVIDS_ROYAL_GUARDS = 202421;
    public static final int CINTRIAN_ARTIFICER = 202258;
    public static final int IMMORTAL_CAVALRY = 202509;
    public static final int SABRINA_GLEVISSIG = 122206;
    public static final int BLUE_STRIPES_COMMANDO = 122311;
    public static final int TEMERIAN_DRUMMER = 200299;
    public static final int KERACK_CUTTHROAT = 202653;
    public static final int TRIDAM_INFANTRY = 200171;
    public static final int FALIBOR = 202151;
    public static final int LYRIAN_CAVALRY = 202153;
    public static final int KAEDWENI_CAVALRY = 122314;
    public static final int IMMORTALS = 202506;
    public static final int ONAGER = 203262;
    public static final int ILDIKO = 202645;
    public static final int DUN_BANNER = 122313;
    public static final int KNIGHTHOOD = 202262;
    public static final int SHIELDWALL = 201595;
    public static final int INSPIRED_ZEAL = 200168;
    public static final int ENGINEERING_SOLUTION = 202502;

    private NorthernRealmsCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Formation. Order: Boost an allied unit by 1. Charges: 3
                card(KAEDWENI_SERGEANT, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.charges(3), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 1))),
                // Deploy: Damage an enemy unit by 2. Order: Damage an enemy unit by 2.
                card(SILE_DE_TANSARVILLE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))),
                // Zeal. Order: Lock an enemy unit.
                card(MARGARITA_LAUX_ANTILLE, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.LOCK))),
                // Zeal. Order (Ranged): Boost a unit by 1. Charges: 4
                card(NENNEKE, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.charges(4), Abilities.ON_RANGED, ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.boost(target, 1))),
                // Deploy: Damage an enemy unit by 1. Order: Damage an enemy unit by 2.
                card(BALLISTA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))),
                // Deploy: Boost adjacent units by 2.
                card(FIELD_MEDIC, CardScript.builder()
                        .deploy(ctx -> ctx.adjacent().forEach(id -> ctx.boost(id, 2)))),
                // Order (Melee): Damage an enemy unit by 2.
                card(AEDIRNIAN_MAULER, CardScript.builder()
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))),
                // When played or Summoned from the deck, boost self by 3.
                card(KAEDWENI_KNIGHT, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), 3))
                        .summoned(ctx -> ctx.boost(ctx.self(), 3))),
                // Formation. Order: Damage a unit by 1. Inspired: Damage by 3 instead.
                card(LYRIAN_LANDSKNECHT, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit,
                                (ctx, target) -> ctx.damage(target, Abilities.inspired(ctx) ? 3 : 1))),
                // Formation. Order: Boost an allied unit by 2. Inspired: Give it 2 Armor.
                card(RADOVIDS_ROYAL_GUARDS, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            boolean inspired = Abilities.inspired(ctx);
                            ctx.boost(target, 2);
                            if (inspired) {
                                ctx.gainArmor(target, 2);
                            }
                        })),
                // Formation. Order: Give an allied unit a Shield.
                card(CINTRIAN_ARTIFICER, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.give(target, Status.SHIELD))),
                // Shield. Deploy: Spawn a base copy of self on this row.
                card(IMMORTAL_CAVALRY, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .deploy(ctx -> ctx.spawn(ctx.state().def(ctx.self()).id(), ctx.side(),
                                ctx.row().orElse(Row.MELEE)))),
                // Disloyal. Deathwish: Damage all units on this row by 3.
                card(SABRINA_GLEVISSIG, CardScript.builder()
                        .disloyal()
                        .deathwish(ctx -> ctx.thisRow().forEach(id -> ctx.damage(id, 3)))),
                // Order: Summon all copies of self from your deck to this row.
                card(BLUE_STRIPES_COMMANDO, CardScript.builder().order(OrderSpec.once(), ctx -> ctx.deck().stream()
                                .filter(id -> ctx.state().def(id).id() == ctx.state().def(ctx.self()).id())
                                .forEach(id -> ctx.summon(id, ctx.row().orElse(Row.MELEE))))),
                // At the end of your turn, boost the unit to the right by 1.
                card(TEMERIAN_DRUMMER, CardScript.builder()
                        .turnEnd(ctx -> Board.rightOf(ctx.state(), ctx.self()).ifPresent(id -> ctx.boost(id, 1)))),
                // Formation. Order: Give an enemy unit Bleeding (3).
                card(KERACK_CUTTHROAT, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, 3))),
                // Whenever this unit receives a boost, damage a random enemy unit by 1.
                card(TRIDAM_INFANTRY, CardScript.builder()
                        .whenever(Reaction.BOOSTED, (ctx, _, subject, _) -> {
                            if (subject == ctx.self()) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 1));
                            }
                        })),
                // Whenever this unit receives a boost, damage a random enemy unit by the same amount.
                card(FALIBOR, CardScript.builder()
                        .whenever(Reaction.BOOSTED, (ctx, _, subject, amount) -> {
                            if (subject == ctx.self()) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, amount));
                            }
                        })),
                // Whenever you play a unit with Orders, boost self by 1.
                card(LYRIAN_CAVALRY, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, subject, _) -> {
                            if (player == ctx.side() && ctx.state().def(subject).keywords().contains("order")) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Shield. Whenever this unit loses its Shield, boost self by 2.
                card(KAEDWENI_CAVALRY, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .whenever(Reaction.SHIELD_LOST, (ctx, _, subject, _) -> {
                            if (subject == ctx.self()) {
                                ctx.boost(ctx.self(), 2);
                            }
                        })),
                // Shield. Melee: Whenever this unit loses its Shield, boost it by 2. At the end of your turn, gain Shield.
                card(IMMORTALS, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .whenever(Reaction.SHIELD_LOST, (ctx, _, subject, _) -> {
                            if (subject == ctx.self() && ctx.state().zoneOf(ctx.self()) == Row.MELEE.zone()) {
                                ctx.boost(ctx.self(), 2);
                            }
                        })
                        .turnEnd(ctx -> ctx.give(ctx.self(), Status.SHIELD))),
                // Whenever you use an Order ability, damage a random enemy unit by 1.
                card(ONAGER, CardScript.builder()
                        .whenever(Reaction.ORDER_USED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 1));
                            }
                        })),
                // Order: Boost an allied unit by 4. Whenever you play a non-Neutral unit, give it Zeal.
                card(ILDIKO, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 4))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, subject, _) -> {
                            if (player == ctx.side() && ctx.state().def(subject).faction() != Faction.NEUTRAL) {
                                ctx.give(subject, Status.ZEAL);
                            }
                        })),
                // Whenever Dun Banner receives a boost, Summon all copies of it from your deck to this row.
                card(DUN_BANNER, CardScript.builder()
                        .whenever(Reaction.BOOSTED, (ctx, _, subject, _) -> {
                            if (subject == ctx.self()) {
                                int cardId = ctx.state().def(ctx.self()).id();
                                ctx.deck().stream().filter(id -> ctx.state().def(id).id() == cardId)
                                        .forEach(id -> ctx.summon(id, ctx.row().orElse(Row.MELEE)));
                            }
                        })),
                // Play a Knight from your deck and boost it by 1 for each Knight you control.
                card(KNIGHTHOOD, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::deckUnits,
                                        (s, id) -> s.def(id).categories().contains("Knight")),
                                (ctx, target) -> {
                                    ctx.playFromDeck(target);
                                    ctx.boost(target, Targets.alliedWithCategory(ctx, "Knight").size() + 1);
                                })),
                // Order: Boost an allied unit by 2 and give it a Shield. Charges: 3
                card(SHIELDWALL, CardScript.builder()
                        .order(OrderSpec.charges(3), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 2);
                            ctx.give(target, Status.SHIELD);
                        })),
                // Order: Boost an allied unit by 2. If it's a non-Neutral unit, also give it Zeal. Charges: 3
                card(INSPIRED_ZEAL, CardScript.builder()
                        .order(OrderSpec.charges(3), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 2);
                            if (ctx.state().def(target).faction() != Faction.NEUTRAL) {
                                ctx.give(target, Status.ZEAL);
                            }
                        })),
                // Order: Boost an allied unit by 4 and give it Shield.
                card(ENGINEERING_SOLUTION, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 4);
                            ctx.give(target, Status.SHIELD);
                        })));
    }
}
