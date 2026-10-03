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

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.leader;
import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.special;
import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.stratagem;
import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.unit;
import static io.github.digitalsmile.gwent.rules.card.CardColor.BRONZE;
import static io.github.digitalsmile.gwent.rules.card.CardColor.GOLD;
import static io.github.digitalsmile.gwent.rules.card.Faction.NORTHERN_REALMS;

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
                unit(KAEDWENI_SERGEANT, "Kaedweni Sergeant", NORTHERN_REALMS, BRONZE, 5, 0, 5, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.charges(3), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 1))),
                // Deploy: Damage an enemy unit by 2. Order: Damage an enemy unit by 2.
                unit(SILE_DE_TANSARVILLE, "Síle de Tansarville", NORTHERN_REALMS, GOLD, 6, 0, 6, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))),
                // Zeal. Order: Lock an enemy unit.
                unit(MARGARITA_LAUX_ANTILLE, "Margarita Laux-Antille", NORTHERN_REALMS, GOLD, 6, 0, 6, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.LOCK))),
                // Zeal. Order (Ranged): Boost a unit by 1. Charges: 4
                unit(NENNEKE, "Nenneke", NORTHERN_REALMS, GOLD, 5, 0, 9, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.charges(4), Abilities.ON_RANGED, ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.boost(target, 1))),
                // Deploy: Damage an enemy unit by 1. Order: Damage an enemy unit by 2.
                unit(BALLISTA, "Ballista", NORTHERN_REALMS, BRONZE, 4, 0, 4, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))),
                // Deploy: Boost adjacent units by 2.
                unit(FIELD_MEDIC, "Field Medic", NORTHERN_REALMS, BRONZE, 2, 0, 4, CardScript.builder()
                        .deploy(ctx -> ctx.adjacent().forEach(id -> ctx.boost(id, 2)))),
                // Order (Melee): Damage an enemy unit by 2.
                unit(AEDIRNIAN_MAULER, "Aedirnian Mauler", NORTHERN_REALMS, BRONZE, 4, 0, 4, CardScript.builder()
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))),
                // When played or Summoned from the deck, boost self by 3.
                unit(KAEDWENI_KNIGHT, "Kaedweni Knight", NORTHERN_REALMS, BRONZE, 5, 0, 4, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), 3))
                        .summoned(ctx -> ctx.boost(ctx.self(), 3))),
                // Formation. Order: Damage a unit by 1. Inspired: Damage by 3 instead.
                unit(LYRIAN_LANDSKNECHT, "Lyrian Landsknecht", NORTHERN_REALMS, BRONZE, 4, 0, 5, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit,
                                (ctx, target) -> ctx.damage(target, Abilities.inspired(ctx) ? 3 : 1))),
                // Formation. Order: Boost an allied unit by 2. Inspired: Give it 2 Armor.
                unit(RADOVIDS_ROYAL_GUARDS, "Radovid's Royal Guards", NORTHERN_REALMS, BRONZE, 4, 0, 4, CardScript.builder()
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
                unit(CINTRIAN_ARTIFICER, "Cintrian Artificer", NORTHERN_REALMS, BRONZE, 4, 0, 4, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.give(target, Status.SHIELD))),
                // Shield. Deploy: Spawn a base copy of self on this row.
                unit(IMMORTAL_CAVALRY, "Immortal Cavalry", NORTHERN_REALMS, BRONZE, 4, 0, 5, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .deploy(ctx -> ctx.spawn(ctx.state().def(ctx.self()).id(), ctx.side(),
                                ctx.row().orElse(Row.MELEE)))),
                // Disloyal. Deathwish: Damage all units on this row by 3.
                unit(SABRINA_GLEVISSIG, "Sabrina Glevissig", NORTHERN_REALMS, GOLD, 1, 0, 8, CardScript.builder()
                        .disloyal()
                        .deathwish(ctx -> ctx.thisRow().forEach(id -> ctx.damage(id, 3)))),
                // Order: Summon all copies of self from your deck to this row.
                unit(BLUE_STRIPES_COMMANDO, "Blue Stripes Commando", NORTHERN_REALMS, BRONZE, 5, 0, 6,
                        CardScript.builder().order(OrderSpec.once(), ctx -> ctx.deck().stream()
                                .filter(id -> ctx.state().def(id).id() == ctx.state().def(ctx.self()).id())
                                .forEach(id -> ctx.summon(id, ctx.row().orElse(Row.MELEE))))),
                // At the end of your turn, boost the unit to the right by 1.
                unit(TEMERIAN_DRUMMER, "Temerian Drummer", NORTHERN_REALMS, BRONZE, 5, 0, 5, CardScript.builder()
                        .turnEnd(ctx -> Board.rightOf(ctx.state(), ctx.self()).ifPresent(id -> ctx.boost(id, 1)))),
                // Formation. Order: Give an enemy unit Bleeding (3).
                unit(KERACK_CUTTHROAT, "Kerack Cutthroat", NORTHERN_REALMS, BRONZE, 3, 0, 4, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, 3))),
                // Whenever this unit receives a boost, damage a random enemy unit by 1.
                unit(TRIDAM_INFANTRY, "Tridam Infantry", NORTHERN_REALMS, BRONZE, 5, 0, 4, CardScript.builder()
                        .whenever(Reaction.BOOSTED, (ctx, _, subject, _) -> {
                            if (subject == ctx.self()) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 1));
                            }
                        })),
                // Whenever this unit receives a boost, damage a random enemy unit by the same amount.
                unit(FALIBOR, "Falibor", NORTHERN_REALMS, GOLD, 6, 0, 11, CardScript.builder()
                        .whenever(Reaction.BOOSTED, (ctx, _, subject, amount) -> {
                            if (subject == ctx.self()) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, amount));
                            }
                        })),
                // Whenever you play a unit with Orders, boost self by 1.
                unit(LYRIAN_CAVALRY, "Lyrian Cavalry", NORTHERN_REALMS, BRONZE, 4, 0, 4, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, subject, _) -> {
                            if (player == ctx.side() && ctx.state().def(subject).keywords().contains("order")) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Shield. Whenever this unit loses its Shield, boost self by 2.
                unit(KAEDWENI_CAVALRY, "Kaedweni Cavalry", NORTHERN_REALMS, BRONZE, 4, 0, 4, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .whenever(Reaction.SHIELD_LOST, (ctx, _, subject, _) -> {
                            if (subject == ctx.self()) {
                                ctx.boost(ctx.self(), 2);
                            }
                        })),
                // Shield. Melee: Whenever this unit loses its Shield, boost it by 2. At the end of your turn, gain Shield.
                unit(IMMORTALS, "Immortals", NORTHERN_REALMS, GOLD, 5, 0, 7, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .whenever(Reaction.SHIELD_LOST, (ctx, _, subject, _) -> {
                            if (subject == ctx.self() && ctx.state().zoneOf(ctx.self()) == Row.MELEE.zone()) {
                                ctx.boost(ctx.self(), 2);
                            }
                        })
                        .turnEnd(ctx -> ctx.give(ctx.self(), Status.SHIELD))),
                // Whenever you use an Order ability, damage a random enemy unit by 1.
                unit(ONAGER, "Onager", NORTHERN_REALMS, BRONZE, 4, 0, 7, CardScript.builder()
                        .whenever(Reaction.ORDER_USED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 1));
                            }
                        })),
                // Order: Boost an allied unit by 4. Whenever you play a non-Neutral unit, give it Zeal.
                unit(ILDIKO, "Ildiko", NORTHERN_REALMS, GOLD, 6, 0, 9, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 4))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, subject, _) -> {
                            if (player == ctx.side() && ctx.state().def(subject).faction() != Faction.NEUTRAL) {
                                ctx.give(subject, Status.ZEAL);
                            }
                        })),
                // Whenever Dun Banner receives a boost, Summon all copies of it from your deck to this row.
                unit(DUN_BANNER, "Dun Banner", NORTHERN_REALMS, BRONZE, 4, 0, 4, CardScript.builder()
                        .whenever(Reaction.BOOSTED, (ctx, _, subject, _) -> {
                            if (subject == ctx.self()) {
                                int cardId = ctx.state().def(ctx.self()).id();
                                ctx.deck().stream().filter(id -> ctx.state().def(id).id() == cardId)
                                        .forEach(id -> ctx.summon(id, ctx.row().orElse(Row.MELEE)));
                            }
                        })),
                // Play a Knight from your deck and boost it by 1 for each Knight you control.
                special(KNIGHTHOOD, "Knighthood", NORTHERN_REALMS, GOLD, 8, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::deckUnits,
                                        (s, id) -> s.def(id).categories().contains("Knight")),
                                (ctx, target) -> {
                                    ctx.playFromDeck(target);
                                    ctx.boost(target, Targets.alliedWithCategory(ctx, "Knight").size() + 1);
                                })),
                // Order: Boost an allied unit by 2 and give it a Shield. Charges: 3
                leader(SHIELDWALL, "Shieldwall", NORTHERN_REALMS, 15, CardScript.builder()
                        .order(OrderSpec.charges(3), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 2);
                            ctx.give(target, Status.SHIELD);
                        })),
                // Order: Boost an allied unit by 2. If it's a non-Neutral unit, also give it Zeal. Charges: 3
                leader(INSPIRED_ZEAL, "Inspired Zeal", NORTHERN_REALMS, 15, CardScript.builder()
                        .order(OrderSpec.charges(3), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 2);
                            if (ctx.state().def(target).faction() != Faction.NEUTRAL) {
                                ctx.give(target, Status.ZEAL);
                            }
                        })),
                // Order: Boost an allied unit by 4 and give it Shield.
                stratagem(ENGINEERING_SOLUTION, "Engineering Solution", NORTHERN_REALMS, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 4);
                            ctx.give(target, Status.SHIELD);
                        })));
    }
}
