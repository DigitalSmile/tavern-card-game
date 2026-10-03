package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.special;
import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.unit;
import static io.github.digitalsmile.gwent.rules.card.CardColor.BRONZE;
import static io.github.digitalsmile.gwent.rules.card.CardColor.GOLD;
import static io.github.digitalsmile.gwent.rules.card.Faction.NILFGAARD;

/// Nilfgaard cards with the keywords of M2 batches 4 and 5: Poison, Seize, Conspiracy, Deathblow,
/// Grace, Exposed, Devotion, Assimilate, Create. Each entry quotes the card text it implements.
public final class NilfgaardKeywordCards {

    public static final int FANGS_OF_THE_EMPIRE = 202247;
    public static final int CADAVERINE = 201662;
    public static final int VAN_MOORLEHEMS_CUPBEARER = 202546;
    public static final int IMPERA_ENFORCERS = 162308;
    public static final int MAGE_INFILTRATOR = 202666;
    public static final int ANGRY_MOB = 202667;
    public static final int SWEERS = 162206;
    public static final int AMNESTY = 202663;
    public static final int VATTIER_DE_RIDEAUX = 162103;
    public static final int KNIGHT_CHALLENGER = 203144;
    public static final int ARD_FEAINN_TORTOISE = 202451;
    public static final int FERGUS_VAR_EMREIS = 202660;
    public static final int MAGE_TORTURER = 202664;
    public static final int IMPERIAL_DIVINER = 202246;
    public static final int GLYNNIS_AEP_LOERNACH = 202449;
    public static final int IMPERIAL_DIPLOMACY = 162315;
    public static final int BRIBERY = 163201;
    public static final int DAZHBOG_RUNESTONE = 201583;
    public static final int BRAATHENS = 202658;
    public static final int ARTORIUS_VIGO = 202239;

    private NilfgaardKeywordCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Deploy: Poison an enemy unit.
                unit(FANGS_OF_THE_EMPIRE, "Fangs of the Empire", NILFGAARD, BRONZE, 4, 0, 4, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.poison(target))),
                // Poison an enemy unit, then Spawn a base copy of it on the opposite row.
                special(CADAVERINE, "Cadaverine", NILFGAARD, GOLD, 7, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            var row = Board.rowOf(ctx.state(), target);
                            ctx.poison(target);
                            row.ifPresent(r -> ctx.spawn(ctx.state().def(target).id(), ctx.side(), r));
                        })),
                // Assimilate. Deploy (Melee): Poison a unit. Deploy (Ranged): Purify a unit.
                unit(VAN_MOORLEHEMS_CUPBEARER, "Van Moorlehem's Cupbearer", NILFGAARD, GOLD, 5, 0, 6,
                        Abilities.assimilate(1, CardScript.builder()
                                .deploy(ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                                .choice(1, Targets::anyUnit, (ctx, target) -> ctx.poison(target))
                                .choice(2, Targets::anyUnit, (ctx, target) -> ctx.purify(target)))),
                // Zeal. Order: Damage an enemy unit by 1. Charge: 1. Deathblow: Gain 1 Armor.
                // Whenever an enemy unit gains Spying, gain 1 Charge.
                unit(IMPERA_ENFORCERS, "Impera Enforcers", NILFGAARD, BRONZE, 4, 1, 5, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.charges(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .deathblow((ctx, _) -> ctx.gainArmor(ctx.self(), 1))
                        .whenever(Reaction.STATUS_GAINED, (ctx, player, _, status) -> {
                            if (player == ctx.enemy() && status == Status.SPYING.ordinal()) {
                                ctx.gainCharges(ctx.self(), 1);
                            }
                        })),
                // Disloyal. Deploy: Damage adjacent units by 3. Deathblow: Move self to the opposite row
                // and remove Spying.
                unit(MAGE_INFILTRATOR, "Mage Infiltrator", NILFGAARD, BRONZE, 1, 0, 4, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> ctx.adjacent().forEach(id -> ctx.damage(id, 3)))
                        .deathblow((ctx, _) -> {
                            if (ctx.state().hasStatus(ctx.self(), Status.SPYING)) {
                                ctx.seize(ctx.self());
                            }
                        })),
                // Deploy: Damage an enemy unit by 2. Conspiracy: Boost self by 2.
                unit(ANGRY_MOB, "Angry Mob", NILFGAARD, BRONZE, 3, 0, 4, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            if (Conditions.conspiracy(ctx.state(), target)) {
                                ctx.boost(ctx.self(), 2);
                            }
                            ctx.damage(target, 2);
                        })),
                // Deploy (Melee): Seize an enemy unit with 3 or less power.
                unit(SWEERS, "Sweers", NILFGAARD, GOLD, 5, 0, 7, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) <= 3),
                                (ctx, target) -> ctx.seize(target))),
                // Seize an enemy unit with 3 or less power. Conspiracy: Also boost it by 2.
                // Devotion: Always trigger the Conspiracy ability.
                special(AMNESTY, "Amnesty", NILFGAARD, BRONZE, 5, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) <= 3), (ctx, target) -> {
                            boolean conspiracy = Conditions.devotion(ctx) || Conditions.conspiracy(ctx.state(), target);
                            ctx.seize(target);
                            if (conspiracy) {
                                ctx.boost(target, 2);
                            }
                        })),
                // Order: Lock an enemy unit. Conspiracy: Seize it instead.
                unit(VATTIER_DE_RIDEAUX, "Vattier de Rideaux", NILFGAARD, GOLD, 3, 0, 11, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            if (Conditions.conspiracy(ctx.state(), target)) {
                                ctx.seize(target);
                            } else {
                                ctx.give(target, Status.LOCK);
                            }
                        })),
                // Deploy: Gain Vitality equal to the amount of boost an enemy unit has.
                // Grace 8: Boost all units by 1.
                unit(KNIGHT_CHALLENGER, "Knight Challenger", NILFGAARD, BRONZE, 6, 0, 4, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveVitality(ctx.self(),
                                Math.max(0, ctx.state().power(target) - ctx.state().def(target).power())))
                        .grace(8, ctx -> ctx.allUnits().forEach(id -> ctx.boost(id, 1)))),
                // Exposed: Boost the highest-power enemy unit by 3.
                unit(ARD_FEAINN_TORTOISE, "Ard Feainn Tortoise", NILFGAARD, BRONZE, 7, 2, 4, CardScript.builder()
                        .exposed(ctx -> Targets.highestEnemy(ctx).ifPresent(id -> ctx.boost(id, 3)))),
                // Deploy: Give an enemy unit Spying. Devotion: Give 3 enemy units Spying instead.
                unit(FERGUS_VAR_EMREIS, "Fergus var Emreis", NILFGAARD, GOLD, 7, 0, 6, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, Conditions.devotion(ctx) ? 3 : 1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.SPYING))),
                // Veil. Assimilate. Deploy: Give an enemy unit Spying.
                unit(MAGE_TORTURER, "Mage Torturer", NILFGAARD, BRONZE, 5, 0, 5, Abilities.assimilate(1, CardScript.builder()
                        .statuses(Status.VEIL)
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.SPYING)))),
                // Assimilate. Deploy: Purify a unit.
                unit(IMPERIAL_DIVINER, "Imperial Diviner", NILFGAARD, BRONZE, 5, 0, 5, Abilities.assimilate(1,
                        CardScript.builder()
                                .deploy(ctx -> ctx.choose(1))
                                .choice(1, Targets::anyUnit, (ctx, target) -> ctx.purify(target)))),
                // Assimilate 2.
                unit(GLYNNIS_AEP_LOERNACH, "Glynnis aep Loernach", NILFGAARD, GOLD, 4, 2, 6,
                        Abilities.assimilate(2, CardScript.builder())),
                // Create and play a bronze card from your opponent's faction.
                special(IMPERIAL_DIPLOMACY, "Imperial Diplomacy", NILFGAARD, BRONZE, 4, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.opponentFaction(Sources.bronze()), EffectContext::createAndPlay)),
                // Create and play a unit from your opponent's starting deck.
                special(BRIBERY, "Bribery", NILFGAARD, GOLD, 8, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.startingDeck(true, Sources.unit()), EffectContext::createAndPlay)),
                // Create and play a bronze Nilfgaard card.
                special(DAZHBOG_RUNESTONE, "Dazhbog Runestone", NILFGAARD, GOLD, 5, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.bronze().and(Sources.faction(NILFGAARD))),
                                EffectContext::createAndPlay)),
                // Assimilate. Deploy: Create and play a bronze Disloyal unit from your starting deck.
                unit(BRAATHENS, "Braathens", NILFGAARD, GOLD, 4, 0, 10, Abilities.assimilate(1, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.startingDeck(false,
                                        Sources.bronze().and(Sources.unit()).and(Sources.keyword("disloyal"))),
                                EffectContext::createAndPlay))),
                // Assimilate. Deploy: Create and play a 1-power copy of a bronze unit from your starting deck.
                unit(ARTORIUS_VIGO, "Artorius Vigo", NILFGAARD, GOLD, 2, 0, 9, Abilities.assimilate(1,
                        CardScript.builder()
                                .deploy(ctx -> ctx.create(1))
                                .creation(1, Sources.startingDeck(false, Sources.bronze().and(Sources.unit())),
                                        (ctx, cardId) -> ctx.createAndPlay(cardId, 1)))));
    }
}
