package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Scenarios;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelBaseSetCards.SCOIATAEL_NEOPHYTE;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelKeywords.harmony;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.ELF;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.MELEE_STEP;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.RANGED_STEP;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.WAYLAY;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;

/// The Scoia'tael cards of the Merchants of Ofir set: Vernossiel's band of Elven Deadeyes and the
/// faction stratagem Aen Seidhe Saber. Each entry quotes the card text it implements.
/// Choice steps: 1 is the melee half of a row-split Deploy, 2 the ranged half.
public final class ScoiataelMerchantsOfOfirCards {

    public static final int AEN_SEIDHE_SABER = 202532;
    public static final int ETRIEL = 202533;
    public static final int MUIRLEGA = 202534;
    public static final int VERNOSSIEL = 202535;
    public static final int FEIGN_DEATH = 202536;
    public static final int VERNOSSIELS_COMMANDO = 202537;
    public static final int VRIHEDD_SABOTEUR = 202538;
    public static final int NATURES_REBUKE = 202539;
    public static final int TRAINED_HAWK = 202540;

    private static final String TREANT = "Treant";
    private static final int ETRIEL_DAMAGE = 3;
    private static final int ETRIEL_BONDED_DAMAGE = 7;
    private static final int MUIRLEGA_DAMAGE = 3;
    private static final int VERNOSSIEL_DAMAGE = 2;
    private static final int VERNOSSIEL_DEADEYES = 2;
    private static final int REBUKE_DAMAGE = 5;
    private static final int REBUKE_BOOST = 2;
    private static final int HAWK_DAMAGE = 2;
    /// A card's own target question.
    private static final int TARGET_STEP = 3;
    /// One Elven Deadeye's shot for Vernossiel: the random enemy is drawn when it fires.
    private static final int DEADEYE_STEP = 4;

    private ScoiataelMerchantsOfOfirCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.of(stratagems(), specialsAndArtifacts(), bronzes(), golds()).flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> stratagems() {
        return List.of(
                // Order: Spawn and play a Scoia'tael Neophyte.
                card(AEN_SEIDHE_SABER, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.createAndPlay(SCOIATAEL_NEOPHYTE))));
    }

    private static List<ScriptedCard> specialsAndArtifacts() {
        return List.of(
                // Damage an enemy unit by 5. Deathblow: Boost a random allied Treant by 2.
                card(NATURES_REBUKE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(TARGET_STEP))
                        .choice(TARGET_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, REBUKE_DAMAGE))
                        .deathblow((ctx, _) -> ctx.random(Targets.alliedWithCategory(ctx, TREANT))
                                .ifPresent(treant -> ctx.boost(treant, REBUKE_BOOST)))),
                // Doomed. Scenario: Progress whenever you play an Elf. Prologue: Spawn a Vernossiel's Commando on
                // this row. Chapter 1: Spawn 2 Elven Deadeyes on this row. Chapter 2: Spawn and play Waylay.
                card(FEIGN_DEATH, Scenarios.scenario(
                                (ctx, unit) -> ctx.state().hasCategory(unit, ELF),
                                ctx -> ctx.row().ifPresent(row -> ctx.spawn(VERNOSSIELS_COMMANDO, ctx.side(), row)),
                                ctx -> ctx.row().ifPresent(row -> {
                                    for (int i = 0; i < VERNOSSIEL_DEADEYES; i++) {
                                        ctx.spawn(ELVEN_DEADEYE, ctx.side(), row);
                                    }
                                }),
                                ctx -> ctx.createAndPlay(WAYLAY))
                        .statuses(Status.DOOMED)));
    }

    private static List<ScriptedCard> bronzes() {
        return List.of(
                // At the end of your turn, boost self by 1 if you control only Elf units. Ignore the condition if you
                // control Vernossiel. (The Commando is an Elf itself.)
                card(VERNOSSIELS_COMMANDO, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (Conditions.controls(ctx, VERNOSSIEL)
                                    || ctx.allyUnits().stream().allMatch(id -> ctx.state().hasCategory(id, ELF))) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy: If you control an artifact, Spawn an Elven Deadeye on this row. (An artifact on your rows;
                // a face-down Trap is one.)
                card(VRIHEDD_SABOTEUR, CardScript.builder()
                        .deploy(ctx -> {
                            if (Board.cards(ctx.state(), ctx.side()).stream()
                                    .anyMatch(id -> ctx.state().def(id).type() == CardType.ARTIFACT)) {
                                ctx.row().ifPresent(row -> ctx.spawn(ELVEN_DEADEYE, ctx.side(), row));
                            }
                        })),
                // Harmony. Deploy (Melee): Damage an enemy unit by 2. Deploy (Ranged): Move a unit to the other row.
                card(TRAINED_HAWK, harmony(CardScript.builder()
                        .deploy(ScoiataelStarterCards::chooseByRow)
                        .choice(MELEE_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, HAWK_DAMAGE))
                        .choice(RANGED_STEP, Targets::anyUnit, ScoiataelStarterCards::moveToOtherRow))));
    }

    private static List<ScriptedCard> golds() {
        return List.of(
                // Deploy: Damage an enemy unit by 3. If you control Muirlega, damage by 7 instead.
                card(ETRIEL, CardScript.builder()
                        .deploy(ctx -> ctx.choose(TARGET_STEP))
                        .choice(TARGET_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target,
                                Conditions.controls(ctx, MUIRLEGA) ? ETRIEL_BONDED_DAMAGE : ETRIEL_DAMAGE))),
                // Deploy: Damage an enemy unit by 3. If you control Etriel, also damage adjacent units by 3. (The units
                // next to the target when it is picked.)
                card(MUIRLEGA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(TARGET_STEP))
                        .choice(TARGET_STEP, Targets::enemyUnit, (ctx, target) -> {
                            var adjacent = Board.adjacent(ctx.state(), target);
                            ctx.damage(target, MUIRLEGA_DAMAGE);
                            if (Conditions.controls(ctx, ETRIEL)) {
                                adjacent.forEach(unit -> ctx.damage(unit, MUIRLEGA_DAMAGE));
                            }
                        })),
                // Deploy (Melee): Each allied Elven Deadeye damages a random enemy unit by 2. Deploy (Ranged): Spawn 2
                // Elven Deadeyes on this row. (One shot per Deadeye on the board at Deploy, each at a random enemy
                // drawn when it fires; the damage is Vernossiel's.)
                card(VERNOSSIEL, CardScript.builder()
                        .deploy(ctx -> {
                            if (ScoiataelStarterCards.onMelee(ctx)) {
                                deadeyes(ctx).forEach(_ -> ctx.then(DEADEYE_STEP));
                            } else {
                                for (int i = 0; i < VERNOSSIEL_DEADEYES; i++) {
                                    ctx.spawn(ELVEN_DEADEYE, ctx.side(), ctx.row().orElseThrow());
                                }
                            }
                        })
                        .step(DEADEYE_STEP, ctx -> ctx.random(ctx.enemyUnits())
                                .ifPresent(target -> ctx.damage(target, VERNOSSIEL_DAMAGE)))));
    }

    /// The allied Elven Deadeyes on the board.
    private static List<Integer> deadeyes(EffectContext ctx) {
        return ctx.allyUnits().stream().filter(id -> ctx.state().def(id).id() == ELVEN_DEADEYE).toList();
    }
}
