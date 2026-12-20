package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.script.Ability;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;

/// Nilfgaard cards of the Master Mirror set (ADR 0033) with Duny, and the evolving Usurper with his
/// Operatives (ADR 0018).
public final class NilfgaardMasterMirrorCards {

    public static final int URCHEON_OF_ERLENWALD = 202661;
    public static final int DUNY = 202662;
    public static final int SEDITIOUS_ARISTOCRATS = 202665;
    public static final int MAGE_INFILTRATOR = 202666;
    public static final int ANGRY_MOB = 202667;
    public static final int AMNESTY = 202663;
    public static final int FERGUS_VAR_EMREIS = 202660;
    public static final int MAGE_TORTURER = 202664;
    public static final int BRAATHENS = 202658;
    public static final int USURPER_OFFICER = 202655;
    public static final int USURPER_GENERAL = 202656;
    public static final int USURPER_EMPEROR = 202657;
    public static final int OPERATIVE = 202669;

    private static final int SPAWN_ROW = 1;

    private NilfgaardMasterMirrorCards() {
    }

    public static List<ScriptedCard> all() {
        Ability dunyEnters = ctx -> ctx.boost(ctx.self(), spyingEnemies(ctx));
        return List.of(
                // Veil. Zeal. Order (Melee): Transform self into Duny. At the end of your turn, boost a random allied
                // unit by 1. (Duny's "when entering the battlefield" boost follows the Transform.)
                card(URCHEON_OF_ERLENWALD, CardScript.builder()
                        .statuses(Status.VEIL, Status.ZEAL)
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> {
                            int spying = spyingEnemies(ctx);
                            ctx.transform(ctx.self(), DUNY);
                            ctx.boost(ctx.self(), spying);
                        })
                        .turnEnd(ctx -> ctx.random(ctx.otherAllyUnits()).ifPresent(id -> ctx.boost(id, 1)))),
                // Immunity. When entering the battlefield, boost self by 1 for each Spying enemy unit.
                card(DUNY, CardScript.builder()
                        .statuses(Status.IMMUNITY)
                        .deploy(dunyEnters)
                        .summoned(dunyEnters)),
                // Deploy: Boost self by 1 for each Spying enemy unit. Whenever an enemy unit gains Spying, boost self by 1.
                card(SEDITIOUS_ARISTOCRATS, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(),
                                (int) ctx.enemyUnits().stream().filter(id -> ctx.state().hasStatus(id, Status.SPYING)).count()))
                        .whenever(Reaction.STATUS_GAINED, (ctx, player, _, status) -> {
                            if (player == ctx.enemy() && status == Status.SPYING.ordinal()) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Disloyal. Deploy: Damage adjacent units by 3. Deathblow: Move self to the opposite row
                // and remove Spying.
                card(MAGE_INFILTRATOR, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> ctx.adjacent().forEach(id -> ctx.damage(id, 3)))
                        .deathblow((ctx, _) -> {
                            if (ctx.state().hasStatus(ctx.self(), Status.SPYING)) {
                                ctx.seize(ctx.self());
                            }
                        })),
                // Deploy: Damage an enemy unit by 2. Conspiracy: Boost self by 2.
                card(ANGRY_MOB, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> {
                            if (Conditions.conspiracy(ctx.state(), target)) {
                                ctx.boost(ctx.self(), 2);
                            }
                            ctx.damage(target, 2);
                        })),
                // Seize an enemy unit with 3 or less power. Conspiracy: Also boost it by 2.
                // Devotion: Always trigger the Conspiracy ability.
                card(AMNESTY, CardScript.builder()
                        .deployTarget(Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) <= 3), (ctx, target) -> {
                            boolean conspiracy = Conditions.devotion(ctx) || Conditions.conspiracy(ctx.state(), target);
                            ctx.seize(target);
                            if (conspiracy) {
                                ctx.boost(target, 2);
                            }
                        })),
                // Deploy: Give an enemy unit Spying. Devotion: Give 3 enemy units Spying instead.
                card(FERGUS_VAR_EMREIS, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, Conditions.devotion(ctx) ? 3 : 1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.SPYING))),
                // Veil. Assimilate. Deploy: Give an enemy unit Spying.
                card(MAGE_TORTURER, Abilities.assimilate(1, CardScript.builder()
                        .statuses(Status.VEIL)
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.SPYING)))),
                // Assimilate. Deploy: Create and play a bronze Disloyal unit from your starting deck.
                card(BRAATHENS, Abilities.assimilate(1, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.startingDeck(false,
                                        Sources.bronze().and(Sources.unit()).and(Sources.keyword("disloyal"))),
                                EffectContext::createAndPlay))),
                // Deploy: Spawn an Operative on an enemy row and give it Spying. Zeal. Order: Seize all Spying
                // Operatives. At the start of the round, while in hand or deck, evolve.
                card(USURPER_OFFICER, Abilities.evolve(USURPER_GENERAL, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .deploy(ctx -> ctx.chooseRow(SPAWN_ROW))
                        .choice(SPAWN_ROW, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> spawnOperative(ctx, RowRef.of(row).row()))
                        .order(OrderSpec.once(), NilfgaardMasterMirrorCards::seizeOperatives))),
                // Deploy: Spawn an Operative on each enemy row and give them Spying. Zeal. Order: Seize all
                // Spying Operatives. Devotion: At the start of the round, while in hand or deck, evolve.
                card(USURPER_GENERAL, Abilities.evolveWithDevotion(USURPER_EMPEROR, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .deploy(operativesOnEachRow())
                        .order(OrderSpec.once(), NilfgaardMasterMirrorCards::seizeOperatives))),
                // Veil. Deploy: Spawn an Operative on each enemy row and give them Spying. Zeal. Order: Seize all
                // Spying Operatives. Whenever an enemy unit gains Spying, boost self by 1.
                card(USURPER_EMPEROR, CardScript.builder()
                        .statuses(Status.VEIL, Status.ZEAL)
                        .deploy(operativesOnEachRow())
                        .order(OrderSpec.once(), NilfgaardMasterMirrorCards::seizeOperatives)
                        .whenever(Reaction.STATUS_GAINED, (ctx, _, unit, status) -> {
                            if (status == Status.SPYING.ordinal() && ctx.state().sideOf(unit) != ctx.side()) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Doomed. (Token.)
                card(OPERATIVE, CardScript.builder().statuses(Status.DOOMED)));
    }

    private static int spyingEnemies(EffectContext ctx) {
        return (int) ctx.enemyUnits().stream().filter(id -> ctx.state().hasStatus(id, Status.SPYING)).count();
    }

    private static void spawnOperative(EffectContext ctx, Row row) {
        ctx.spawnAt(OPERATIVE, ctx.enemy(), row, -1, -1, Status.SPYING);
    }

    private static Ability operativesOnEachRow() {
        return ctx -> {
            for (var row : Row.values()) {
                spawnOperative(ctx, row);
            }
        };
    }

    /// "Seize all Spying Operatives" on the enemy side.
    private static void seizeOperatives(EffectContext ctx) {
        ctx.enemyUnits().stream()
                .filter(id -> ctx.state().def(id).id() == OPERATIVE && ctx.state().hasStatus(id, Status.SPYING))
                .forEach(ctx::seize);
    }
}
