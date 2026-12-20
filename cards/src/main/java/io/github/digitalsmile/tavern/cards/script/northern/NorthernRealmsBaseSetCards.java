package io.github.digitalsmile.tavern.cards.script.northern;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.effect.DeckPosition;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.rules.card.Faction.NORTHERN_REALMS;

/// Northern Realms cards of the base set (ADR 0023), its Unmillable cards included (Ronvid the Incessant:
/// ADR 0034), with the tokens they make (Left and Right Fucking Flank, Lubberkin); Keira Metz's Patience and
/// Hubert Rejk's Counter (ADR 0018). A Patience value is the card's base value (the number in brackets) plus its
/// counter.
public final class NorthernRealmsBaseSetCards {

    public static final int BAN_ARD_TUTOR = 200048;
    public static final int BLOODY_FLAIL = 201633;
    public static final int DRAUG = 132101;
    public static final int KING_FOLTEST = 202886;
    public static final int MAD_KIYAN = 201621;
    public static final int PRINCESS_PAVETTA = 122210;
    public static final int PRISCILLA = 122202;
    public static final int ROCHE_MERCILESS = 201777;
    public static final int SABRINAS_INFERNO = 201650;
    public static final int VANDERGRIFTS_BLADE = 201648;
    public static final int RONVID_THE_INCESSANT = 200529;
    public static final int KAEDWENI_SERGEANT = 122214;
    public static final int SILE_DE_TANSARVILLE = 122205;
    public static final int MARGARITA_LAUX_ANTILLE = 122211;
    public static final int NENNEKE = 122212;
    public static final int BALLISTA = 122301;
    public static final int FIELD_MEDIC = 122312;
    public static final int AEDIRNIAN_MAULER = 200540;
    public static final int KAEDWENI_KNIGHT = 201622;
    public static final int LYRIAN_LANDSKNECHT = 202156;
    public static final int SABRINA_GLEVISSIG = 122206;
    public static final int BLUE_STRIPES_COMMANDO = 122311;
    public static final int TEMERIAN_DRUMMER = 200299;
    public static final int TRIDAM_INFANTRY = 200171;
    public static final int FALIBOR = 202151;
    public static final int LYRIAN_CAVALRY = 202153;
    public static final int KAEDWENI_CAVALRY = 122314;
    public static final int DUN_BANNER = 122313;
    public static final int KAEDWENI_REVENANT = 201624;
    public static final int FORBIDDEN_MAGIC = 201628;
    public static final int SELTKIRK_OF_GULET = 201618;
    public static final int VANDERGRIFT = 201620;
    public static final int SIEGE_TOWER = 122304;
    public static final int REINFORCED_TREBUCHET = 122315;
    public static final int ODRIN = Conditions.ODRIN;
    public static final int ZORIA_RUNESTONE = 201582;
    public static final int POOR_FUCKING_INFANTRY = 200234;
    public static final int LEFT_FUCKING_FLANK = 202941;
    public static final int RIGHT_FUCKING_FLANK = 202942;
    public static final int DAMNED_SORCERESS = 201630;
    public static final int LYRIAN_SCYTHEMAN = 202161;
    public static final int VES = 122204;
    public static final int DETHMOLD = 122207;
    public static final int PRINCE_STENNIS = 122208;
    public static final int VINCENT_MEIS = 200098;
    public static final int ANNA_STRENGER = 202152;
    public static final int THALER = 122203;
    public static final int WINCH = 201659;
    public static final int SIEGE_SUPPORT = 122309;
    public static final int REINFORCED_BALLISTA = 122302;
    public static final int FOLTESTS_PRIDE = 201748;
    public static final int BATTERING_RAM = 200049;
    public static final int RIVIAN_PIKEMAN = 202154;
    public static final int LYRIAN_ARBALEST = 202155;
    public static final int VYSOGOTA_OF_CORVO = 202150;
    public static final int CURSED_KNIGHT = 201625;
    public static final int BOTCHLING = 122401;
    public static final int LUBBERKIN = 122402;
    public static final int VERNON_ROCHE = 122102;
    public static final int JOHN_NATALIS = 122103;
    public static final int REINFORCEMENTS = 123201;
    public static final int KEIRA_METZ = 122108;
    public static final int ARETUZA_ADEPT = 200033;
    public static final int HUBERT_REJK = 200088;

    private static final String SOLDIER = "Soldier";
    private static final String HUMAN = "Human";
    private static final String SPECTER = "Specter";
    private static final int FLAIL_BLEEDING = 8;
    private static final int PRISCILLA_AMOUNT = 4;
    private static final int RONVID_BOOST = 5;
    private static final String SPELL = "Spell";
    private static final int HUBERT_COUNTER = 10;

    private NorthernRealmsBaseSetCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        return List.of(
                // Whenever you play a unique special card, boost self by 2. (Unique: no other copy in your
                // starting deck.)
                card(BAN_ARD_TUTOR, CardScript.builder()
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, special, _) -> {
                            int cardId = ctx.state().def(special).id();
                            if (player == ctx.side() && ctx.startingDeck(ctx.side()).stream()
                                    .filter(id -> id != special && ctx.state().def(id).id() == cardId).findAny().isEmpty()) {
                                ctx.boost(ctx.self(), 2);
                            }
                        })),
                // Give an enemy unit Bleeding (8). For each Soldier you control, decrease the Bleeding duration by
                // 1 and damage by 1 instead.
                card(BLOODY_FLAIL, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> {
                            int soldiers = Math.min(FLAIL_BLEEDING, Targets.alliedWithCategory(ctx, SOLDIER).size());
                            if (soldiers > 0) {
                                ctx.damage(target, soldiers);
                            }
                            if (soldiers < FLAIL_BLEEDING) {
                                ctx.giveBleeding(target, FLAIL_BLEEDING - soldiers);
                            }
                        })),
                // Zeal. Order: Transform all Human on an allied row into Kaedweni Revenants without changing
                // their power.
                card(DRAUG, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.side()), (ctx, code) -> {
                            for (int unit : ctx.unitsOn(code)) {
                                if (ctx.state().hasCategory(unit, HUMAN)) {
                                    int power = ctx.state().power(unit);
                                    ctx.transform(unit, KAEDWENI_REVENANT);
                                    ctx.setPower(unit, power);
                                }
                            }
                        })),
                // The first time a bronze non-Neutral unit on your side of the battlefield is boosted each turn,
                // Spawn a base copy of it at the bottom of your deck. Devotion: Also boost the Spawned copy by 1.
                // At the end of your turn, boost a unit to the right by 1. (The counter keeps the turn + 1 of the
                // last copy.)
                card(KING_FOLTEST, CardScript.builder()
                        .whenever(Reaction.BOOSTED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player == ctx.side() && unit != ctx.self() && Board.isOnBoard(state, unit)
                                    && Targets.bronze(state, unit) && state.def(unit).faction() != Faction.NEUTRAL
                                    && ctx.counter() != state.turn() + 1) {
                                ctx.addCounter(ctx.self(), state.turn() + 1 - ctx.counter());
                                ctx.createInDeck(state.def(unit).id(), ctx.side(), DeckPosition.BOTTOM);
                                if (Conditions.devotion(ctx)) {
                                    ctx.then(1);
                                }
                            }
                        })
                        .step(1, ctx -> ctx.deck().stream().findFirst().ifPresent(copy -> ctx.boost(copy, 1)))
                        .turnEnd(ctx -> Board.rightOf(ctx.state(), ctx.self()).ifPresent(id -> ctx.boost(id, 1)))),
                // Formation. Order: Damage an enemy unit by the amount Mad Kiyan is boosted. Deathblow: Reset own
                // power.
                card(MAD_KIYAN, CardScript.builder()
                        .deploy(Abilities.formation())
                        .orderTarget(OrderSpec.once(), Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, boosted(ctx.state(), ctx.self())))
                        .deathblow((ctx, _) -> ctx.reset(ctx.self()))),
                // Deploy: Shuffle a bronze non-Neutral unit and all copies of it from your graveyard into your deck.
                card(PRINCESS_PAVETTA, CardScript.builder()
                        .deployTarget(ctx -> Targets.graveyard(ctx, ctx.side(), (s, id) -> Targets.unit(s, id)
                                        && Targets.bronze(s, id) && s.def(id).faction() != Faction.NEUTRAL),
                                (ctx, unit) -> {
                                    int cardId = ctx.state().def(unit).id();
                                    Targets.graveyard(ctx, ctx.side(), (s, id) -> s.def(id).id() == cardId)
                                            .forEach(ctx::shuffleIntoDeck);
                                })),
                // Zeal. Order: Heal an allied unit by 4 and reset its Cooldown. Inspired: Boost an allied unit by 4
                // and reset its Cooldown instead.
                card(PRISCILLA, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit, (ctx, target) -> {
                            if (Abilities.inspired(ctx)) {
                                ctx.boost(target, PRISCILLA_AMOUNT);
                            } else {
                                ctx.heal(target, PRISCILLA_AMOUNT);
                            }
                            ctx.reduceCooldown(target, ctx.state().cooldown(target));
                        })),
                // Deploy: Damage an enemy unit by 2. Deathblow: Gain Zeal. Order: Spawn a Blue Stripes Commando on
                // this row.
                card(ROCHE_MERCILESS, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .deathblow((ctx, _) -> ctx.give(ctx.self(), Status.ZEAL))
                        .order(OrderSpec.once(),
                                ctx -> ctx.spawn(BLUE_STRIPES_COMMANDO, ctx.side(), ctx.row().orElseThrow()))),
                // Damage each non-Specter unit by 1. If any were destroyed, repeat this ability once. (Destroyed:
                // fewer non-Specter units on the board than were hit.)
                card(SABRINAS_INFERNO, CardScript.builder()
                        .deploy(ctx -> ctx.then(1, inferno(ctx)))
                        .step(1, ctx -> {
                            if (nonSpecters(ctx).size() < ctx.memo()) {
                                inferno(ctx);
                            }
                        })),
                // Deploy: Damage an enemy unit by 5. Deathblow: Store the destroyed unit's base power. The next time
                // you play a unit, boost it by the stored amount, then destroy self. (Stored in the counter. A
                // played unit already gone from the board is skipped and the Blade waits, patch 11.1, ADR 0035.)
                card(VANDERGRIFTS_BLADE, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 5))
                        .deathblow((ctx, kill) -> {
                            if (kill.victim() != ctx.self()) {
                                ctx.addCounter(ctx.self(), ctx.state().def(kill.victim()).power() - ctx.counter());
                            }
                        })
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.counter() > 0 && ctx.state().zoneOf(unit).isRow()) {
                                ctx.boost(unit, ctx.counter());
                                ctx.destroy(ctx.self());
                            }
                        })),
                // Formation. Order: Boost an allied unit by 1. Charges: 3
                card(KAEDWENI_SERGEANT, CardScript.builder()
                        .deploy(Abilities.formation())
                        .orderTarget(OrderSpec.charges(3), Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 1))),
                // Deploy: Damage an enemy unit by 2. Order: Damage an enemy unit by 2.
                card(SILE_DE_TANSARVILLE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))),
                // Zeal. Order: Lock an enemy unit.
                card(MARGARITA_LAUX_ANTILLE, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.once(), Targets::enemyUnit,
                                (ctx, target) -> ctx.give(target, Status.LOCK))),
                // Zeal. Order (Ranged): Boost a unit by 1. Charges: 4
                card(NENNEKE, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.charges(4), Abilities.ON_RANGED, Targets::anyUnit,
                                (ctx, target) -> ctx.boost(target, 1))),
                // Deploy: Damage an enemy unit by 1. Order: Damage an enemy unit by 2.
                card(BALLISTA, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))),
                // Deploy: Boost adjacent units by 2.
                card(FIELD_MEDIC, CardScript.builder()
                        .deploy(ctx -> ctx.adjacent().forEach(id -> ctx.boost(id, 2)))),
                // Order (Melee): Damage an enemy unit by 2.
                card(AEDIRNIAN_MAULER, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Abilities.ON_MELEE, Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, 2))),
                // When played or Summoned from the deck, boost self by 3.
                card(KAEDWENI_KNIGHT, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), 3))
                        .summoned(ctx -> ctx.boost(ctx.self(), 3))),
                // Formation. Order: Damage a unit by 1. Inspired: Damage by 3 instead.
                card(LYRIAN_LANDSKNECHT, CardScript.builder()
                        .deploy(Abilities.formation())
                        .orderTarget(OrderSpec.once(), Targets::anyUnit,
                                (ctx, target) -> ctx.damage(target, Abilities.inspired(ctx) ? 3 : 1))),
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
                // Whenever Dun Banner receives a boost, Summon all copies of it from your deck to this row.
                card(DUN_BANNER, CardScript.builder()
                        .whenever(Reaction.BOOSTED, (ctx, _, subject, _) -> {
                            if (subject == ctx.self()) {
                                int cardId = ctx.state().def(ctx.self()).id();
                                ctx.deck().stream().filter(id -> ctx.state().def(id).id() == cardId)
                                        .forEach(id -> ctx.summon(id, ctx.row().orElse(Row.MELEE)));
                            }
                        })),
                // Order: Damage a unit by 1. Deathblow: Spawn a base copy of Kaedweni Revenant on this row.
                card(KAEDWENI_REVENANT, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .deathblow((ctx, _) -> ctx.row().ifPresent(row ->
                                ctx.spawn(KAEDWENI_REVENANT, ctx.state().sideOf(ctx.self()), row)))),
                // Damage an enemy unit by 2. Deathblow: Spawn a Kaedweni Revenant on a random allied row.
                card(FORBIDDEN_MAGIC, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .deathblow((ctx, _) -> ctx.random(List.of(Row.MELEE.ordinal(), Row.RANGED.ordinal()))
                                .ifPresent(row -> ctx.spawn(KAEDWENI_REVENANT, ctx.side(), Row.values()[row])))),
                // Order (Melee): Duel an enemy unit.
                card(SELTKIRK_OF_GULET, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Abilities.ON_MELEE, Targets::enemyUnit,
                                (ctx, target) -> ctx.duel(target))),
                // Resilience. Shield. Grace 12: Gain Resilience.
                card(VANDERGRIFT, CardScript.builder()
                        .statuses(Status.RESILIENCE, Status.SHIELD)
                        .grace(12, ctx -> ctx.give(ctx.self(), Status.RESILIENCE))),
                // Zeal. Order: Gain Vitality (2). Crew: Boost self by 2 instead. Cooldown: 2.
                card(SIEGE_TOWER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(2), ctx -> {
                            if (Conditions.crew(ctx)) {
                                ctx.boost(ctx.self(), 2);
                            } else {
                                ctx.giveVitality(ctx.self(), 2);
                            }
                        })),
                // Ranged: At the end of your turn, damage a random enemy unit on the Ranged row by 1.
                // Crew: Damage a random enemy unit by 1 instead.
                card(REINFORCED_TREBUCHET, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (!ctx.row().equals(Optional.of(Row.RANGED))) {
                                return;
                            }
                            var targets = Conditions.crew(ctx) ? ctx.enemyUnits()
                                    : Board.row(ctx.state(), ctx.enemy(), Row.RANGED);
                            ctx.random(targets).ifPresent(id -> ctx.damage(id, 1));
                        })),
                // Odrin is a one man Crew. (Conditions.crew counts a neighbouring Odrin as a crew.)
                card(ODRIN, CardScript.builder()),
                // Create and play a bronze Northern Realms card.
                card(ZORIA_RUNESTONE, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.bronze().and(Sources.faction(NORTHERN_REALMS))),
                                EffectContext::createAndPlay)),
                // Deploy: Spawn a Left Fucking Flank and a Right Fucking Flank on each side of this unit.
                // Bonded: Also boost self by 3.
                card(POOR_FUCKING_INFANTRY, CardScript.builder()
                        .deploy(ctx -> {
                            var row = ctx.row().orElseThrow();
                            int side = ctx.state().sideOf(ctx.self());
                            int index = ctx.state().indexOf(ctx.self());
                            ctx.spawnAt(RIGHT_FUCKING_FLANK, side, row, index + 1);
                            ctx.spawnAt(LEFT_FUCKING_FLANK, side, row, index);
                            if (Conditions.bonded(ctx)) {
                                ctx.boost(ctx.self(), 3);
                            }
                        })),
                // Doomed.
                card(LEFT_FUCKING_FLANK, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed.
                card(RIGHT_FUCKING_FLANK, CardScript.builder().statuses(Status.DOOMED)),
                // Zeal. Order: Remove a unit's Shield, then boost self by 2. Cooldown: 1.
                card(DAMNED_SORCERESS, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.cooldown(1),
                                Targets.where(Targets::anyUnit, (s, id) -> s.hasStatus(id, Status.SHIELD)),
                                (ctx, target) -> {
                                    ctx.remove(target, Status.SHIELD);
                                    ctx.boost(ctx.self(), 2);
                                })),
                // Deploy: Boost self by 1 for each boosted unit on this row.
                card(LYRIAN_SCYTHEMAN, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), (int) ctx.thisRow().stream()
                                .filter(id -> Board.isBoosted(ctx.state(), id)).count()))),
                // Deploy: Damage an enemy unit by 2. Order: Give an allied unit Zeal. Cooldown: 3.
                card(VES, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .order(OrderSpec.cooldown(3), ctx -> ctx.choose(2))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.give(target, Status.ZEAL))),
                // Zeal. Order: Boost all allied Mages by 1.
                card(DETHMOLD, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> Targets.alliedWithCategory(ctx, "Mage")
                                .forEach(id -> ctx.boost(id, 1)))),
                // Deploy (Melee): Boost an allied unit by 4. Deploy (Ranged): Boost 4 allied units by 1.
                card(PRINCE_STENNIS, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.row().orElseThrow() == Row.MELEE) {
                                ctx.choose(1);
                            } else {
                                ctx.chooseUpTo(2, 4);
                            }
                        })
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 4))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 1))),
                // Zeal. Order (Melee): Set the power of an unboosted enemy unit to 1.
                card(VINCENT_MEIS, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.once(), Abilities.ON_MELEE,
                                Targets.where(Targets::enemyUnit, (s, id) -> !Board.isBoosted(s, id)),
                                (ctx, target) -> ctx.setPower(target, 1))),
                // At the end of your turn, boost the unit to the right by 1. Inspired: Boost adjacent units
                // by 1 instead.
                card(ANNA_STRENGER, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (Abilities.inspired(ctx)) {
                                ctx.adjacent().forEach(id -> ctx.boost(id, 1));
                            } else {
                                Board.rightOf(ctx.state(), ctx.self()).ifPresent(id -> ctx.boost(id, 1));
                            }
                        })),
                // Formation. Order: If neither player has passed and your opponent's hand is not full, both
                // players draw a card.
                card(THALER, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> {
                            var state = ctx.state();
                            if (!state.hasPassed(0) && !state.hasPassed(1)
                                    && state.zoneSize(ctx.enemy(), Zone.HAND) < state.rules().handLimit()) {
                                ctx.draw(ctx.side());
                                ctx.draw(ctx.enemy());
                            }
                        })),
                // Boost an allied unit by 5 and reduce its Cooldown by 3.
                card(WINCH, CardScript.builder()
                        .deployTarget(Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 5);
                            ctx.reduceCooldown(target, 3);
                        })),
                // Deploy (Melee): Reduce the Cooldown of an allied unit by 1. Deploy (Ranged): Boost an allied
                // unit by 1. Order: Give an allied unit Zeal.
                card(SIEGE_SUPPORT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.reduceCooldown(target, 1))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 1))
                        .order(OrderSpec.once(), ctx -> ctx.choose(3))
                        .choice(3, Targets::alliedUnit, (ctx, target) -> ctx.give(target, Status.ZEAL))),
                // Formation. Resupply. Order: Damage a unit by 1. Cooldown: 1.
                card(REINFORCED_BALLISTA, Abilities.resupply(CardScript.builder()
                                .deploy(Abilities.formation())
                                .orderTarget(OrderSpec.cooldown(1), Targets::anyUnit,
                                        (ctx, target) -> ctx.damage(target, 1)))),
                // Resupply. Zeal. Order: Damage an enemy unit by 2 and its adjacent units by 1. Cooldown: 4.
                // Crew: Set the Cooldown to 2.
                card(FOLTESTS_PRIDE, Abilities.resupply(CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(4), ctx -> {
                            ctx.choose(1);
                            if (Conditions.crew(ctx)) {
                                ctx.reduceCooldown(ctx.self(), 2);
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 2);
                            Board.adjacent(ctx.state(), target).forEach(id -> ctx.damage(id, 1));
                        }))),
                // Resupply. Order (Melee): Move self to the Ranged row. Order (Ranged): Move self to the Melee
                // row, then damage the highest-power enemy unit by 3. Crew: Choose the enemy unit to damage.
                // Cooldown: 2.
                card(BATTERING_RAM, Abilities.resupply(CardScript.builder()
                        .order(OrderSpec.cooldown(2), ctx -> {
                            if (ctx.row().orElseThrow() == Row.MELEE) {
                                ctx.move(ctx.self(), Row.RANGED);
                                return;
                            }
                            ctx.move(ctx.self(), Row.MELEE);
                            if (Conditions.crew(ctx)) {
                                ctx.choose(1);
                            } else {
                                Targets.highestEnemy(ctx).ifPresent(id -> ctx.damage(id, 3));
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3)))),
                // Order: Damage an enemy unit by 2. Deathblow: Reduce the Cooldown of each unit on this row by 1.
                // Inspired: Always trigger the Deathblow ability.
                card(RIVIAN_PIKEMAN, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 2);
                            if (Abilities.inspired(ctx)) {
                                reduceRowCooldowns(ctx);
                            }
                        })
                        .deathblow((ctx, _) -> {
                            if (!Abilities.inspired(ctx)) {
                                reduceRowCooldowns(ctx);
                            }
                        })),
                // Order: Damage a unit by 1. Charge: 1. Whenever you play a card with an Order, gain 1 Charge.
                card(LYRIAN_ARBALEST, CardScript.builder()
                        .orderTarget(OrderSpec.charges(1), Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .whenever(Reaction.UNIT_PLAYED, chargeWhen((ctx, card) -> ctx.state().def(card).keywords().contains("order")))
                        .whenever(Reaction.ARTIFACT_PLAYED,
                                chargeWhen((ctx, card) -> ctx.state().def(card).keywords().contains("order")))),
                // Zeal. Order (Ranged): Boost a unit by 1. Charge: 1. Whenever either player plays a card, gain 1 Charge.
                card(VYSOGOTA_OF_CORVO, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.charges(1), Abilities.ON_RANGED, Targets::anyUnit,
                                (ctx, target) -> ctx.boost(target, 1))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, _, _, _) -> ctx.gainCharges(ctx.self(), 1))
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, _, _, _) -> ctx.gainCharges(ctx.self(), 1))
                        .whenever(Reaction.ARTIFACT_PLAYED, (ctx, _, _, _) -> ctx.gainCharges(ctx.self(), 1))),
                // Deploy: Transform an allied unit that is not a Cursed Knight into a Cursed Knight without
                // changing its power.
                card(CURSED_KNIGHT, CardScript.builder()
                        .deployTarget(Targets.where(Targets::alliedUnit, (s, id) -> s.def(id).id() != CURSED_KNIGHT),
                                (ctx, target) -> {
                                    int power = ctx.state().power(target);
                                    ctx.transform(target, CURSED_KNIGHT);
                                    ctx.setPower(target, power);
                                })),
                // At the end of your turn, damage the highest-power enemy unit by 1. Order: Transform into Lubberkin.
                card(BOTCHLING, CardScript.builder()
                        .turnEnd(ctx -> Targets.highestEnemy(ctx).ifPresent(id -> ctx.damage(id, 1)))
                        .order(OrderSpec.once(), ctx -> ctx.transform(ctx.self(), LUBBERKIN))),
                // At the end of your turn, boost the lowest-power allied unit by 1. Order: Transform into Botchling.
                card(LUBBERKIN, CardScript.builder()
                        .turnEnd(ctx -> ctx.lowestOne(ctx.allyUnits())
                                .ifPresent(id -> ctx.boost(id, 1)))
                        .order(OrderSpec.once(), ctx -> ctx.transform(ctx.self(), BOTCHLING))),
                // Disloyal. Deploy: Play the top 2 cards from your deck.
                card(VERNON_ROCHE, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> {
                            var deck = ctx.deck();
                            for (int i = 0; i < 2 && i < deck.size(); i++) {
                                ctx.playFromDeck(deck.get(deck.size() - 1 - i));
                            }
                        })),
                // Deploy (Melee): Play a Warfare card from your deck.
                card(JOHN_NATALIS, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, ctx -> Targets.deck(ctx, Targets.category("Warfare")), (ctx, target) -> ctx.playFromDeck(target))),
                // Spawn and play a base copy of a bronze allied unit.
                card(REINFORCEMENTS, CardScript.builder()
                        .deployTarget(Targets.where(Targets::alliedUnit, Targets::bronze),
                                (ctx, target) -> ctx.createAndPlay(ctx.state().def(target).id()))),
                // Patience. Order: Play [0] unique bronze Spell(s) from your graveyard and give it/them Doomed.
                card(KEIRA_METZ, CardScript.builder()
                        .patience()
                        .order(OrderSpec.once(), ctx -> {
                            var spells = new ArrayList<>(Targets.graveyard(ctx, ctx.side(),
                                    (s, id) -> Targets.bronze(s, id) && isSpell(s, id)
                                            && s.def(id).type() == CardType.SPECIAL));
                            var played = new HashSet<Integer>();
                            for (int i = 0; i < ctx.counter() && !spells.isEmpty(); i++) {
                                int spell = ctx.random(spells).orElseThrow();
                                played.add(ctx.state().def(spell).id());
                                spells.removeIf(id -> played.contains(ctx.state().def(id).id()));
                                ctx.give(spell, Status.DOOMED);
                                ctx.playFromGraveyard(spell);
                            }
                        })),
                // Whenever an allied unit's Patience is triggered, boost self by 1.
                card(ARETUZA_ADEPT, CardScript.builder()
                        .whenever(Reaction.PATIENCE_TRIGGERED, (ctx, _, unit, _) -> {
                            if (ctx.state().sideOf(unit) == ctx.side()) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Whenever you use an Order ability while this card is in your deck, remove a Counter from it.
                // When the Counter reaches 0, Summon this card from your deck to your Ranged row. Counter: 10
                card(HUBERT_REJK, CardScript.builder()
                        .wheneverIn(Zone.DECK, Reaction.ORDER_USED, (ctx, player, _, _) -> {
                            if (player != ctx.side()) {
                                return;
                            }
                            ctx.addCounter(ctx.self(), 1);
                            if (ctx.counter() + 1 >= HUBERT_COUNTER) {
                                ctx.summon(ctx.self(), Row.RANGED);
                            }
                        })));
    }

    /// One pass of Sabrina's Inferno: 1 damage to every non-Specter unit; returns how many were hit.
    private static int inferno(EffectContext ctx) {
        var targets = nonSpecters(ctx);
        targets.forEach(id -> ctx.damage(id, 1));
        return targets.size();
    }

    private static List<Integer> nonSpecters(EffectContext ctx) {
        return Board.units(ctx.state()).stream().filter(id -> !ctx.state().hasCategory(id, SPECTER)).toList();
    }

    /// How much a unit's power is above its base power.
    private static int boosted(GameView state, int id) {
        return Math.max(0, state.power(id) - state.def(id).power());
    }

    /// The last in-scope cards (ADR 0034): Ronvid the Incessant, of the Unmillable set.
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Deploy: Boost self by 5. When you play a Soldier, Summon self from your graveyard to a random allied
                // row.
                card(RONVID_THE_INCESSANT, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), RONVID_BOOST))
                        .wheneverIn(Zone.GRAVEYARD, Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, SOLDIER)) {
                                ctx.summonFrom(ctx.self(), Zone.GRAVEYARD, Targets.randomRow(ctx), -1);
                            }
                        })));
    }

    private static void reduceRowCooldowns(EffectContext ctx) {
        ctx.thisRow().forEach(id -> ctx.reduceCooldown(id, 1));
    }

    /// "Whenever you play a card that …, gain 1 Charge."
    static ReactionAbility chargeWhen(BiPredicate<EffectContext, Integer> test) {
        return (ctx, player, subject, _) -> {
            if (player == ctx.side() && test.test(ctx, subject)) {
                ctx.gainCharges(ctx.self(), 1);
            }
        };
    }

    private static boolean isSpell(GameView state, int id) {
        return state.hasCategory(id, SPELL);
    }
}
