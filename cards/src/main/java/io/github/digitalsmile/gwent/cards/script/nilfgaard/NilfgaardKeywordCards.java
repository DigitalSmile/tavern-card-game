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

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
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
                card(FANGS_OF_THE_EMPIRE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.poison(target))),
                // Poison an enemy unit, then Spawn a base copy of it on the opposite row.
                card(CADAVERINE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            var row = Board.rowOf(ctx.state(), target);
                            ctx.poison(target);
                            row.ifPresent(r -> ctx.spawn(ctx.state().def(target).id(), ctx.side(), r));
                        })),
                // Assimilate. Deploy (Melee): Poison a unit. Deploy (Ranged): Purify a unit.
                card(VAN_MOORLEHEMS_CUPBEARER, Abilities.assimilate(1, CardScript.builder()
                                .deploy(ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                                .choice(1, Targets::anyUnit, (ctx, target) -> ctx.poison(target))
                                .choice(2, Targets::anyUnit, (ctx, target) -> ctx.purify(target)))),
                // Zeal. Order: Damage an enemy unit by 1. Charge: 1. Deathblow: Gain 1 Armor.
                // Whenever an enemy unit gains Spying, gain 1 Charge.
                card(IMPERA_ENFORCERS, CardScript.builder()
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
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            if (Conditions.conspiracy(ctx.state(), target)) {
                                ctx.boost(ctx.self(), 2);
                            }
                            ctx.damage(target, 2);
                        })),
                // Deploy (Melee): Seize an enemy unit with 3 or less power.
                card(SWEERS, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) <= 3),
                                (ctx, target) -> ctx.seize(target))),
                // Seize an enemy unit with 3 or less power. Conspiracy: Also boost it by 2.
                // Devotion: Always trigger the Conspiracy ability.
                card(AMNESTY, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) <= 3), (ctx, target) -> {
                            boolean conspiracy = Conditions.devotion(ctx) || Conditions.conspiracy(ctx.state(), target);
                            ctx.seize(target);
                            if (conspiracy) {
                                ctx.boost(target, 2);
                            }
                        })),
                // Order: Lock an enemy unit. Conspiracy: Seize it instead.
                card(VATTIER_DE_RIDEAUX, CardScript.builder()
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
                card(KNIGHT_CHALLENGER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveVitality(ctx.self(),
                                Math.max(0, ctx.state().power(target) - ctx.state().def(target).power())))
                        .grace(8, ctx -> ctx.allUnits().forEach(id -> ctx.boost(id, 1)))),
                // Exposed: Boost the highest-power enemy unit by 3.
                card(ARD_FEAINN_TORTOISE, CardScript.builder()
                        .exposed(ctx -> Targets.highestEnemy(ctx).ifPresent(id -> ctx.boost(id, 3)))),
                // Deploy: Give an enemy unit Spying. Devotion: Give 3 enemy units Spying instead.
                card(FERGUS_VAR_EMREIS, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, Conditions.devotion(ctx) ? 3 : 1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.SPYING))),
                // Veil. Assimilate. Deploy: Give an enemy unit Spying.
                card(MAGE_TORTURER, Abilities.assimilate(1, CardScript.builder()
                        .statuses(Status.VEIL)
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.SPYING)))),
                // Assimilate. Deploy: Purify a unit.
                card(IMPERIAL_DIVINER, Abilities.assimilate(1,
                        CardScript.builder()
                                .deploy(ctx -> ctx.choose(1))
                                .choice(1, Targets::anyUnit, (ctx, target) -> ctx.purify(target)))),
                // Assimilate 2.
                card(GLYNNIS_AEP_LOERNACH, Abilities.assimilate(2, CardScript.builder())),
                // Create and play a bronze card from your opponent's faction.
                card(IMPERIAL_DIPLOMACY, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.opponentFaction(Sources.bronze()), EffectContext::createAndPlay)),
                // Create and play a unit from your opponent's starting deck.
                card(BRIBERY, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.startingDeck(true, Sources.unit()), EffectContext::createAndPlay)),
                // Create and play a bronze Nilfgaard card.
                card(DAZHBOG_RUNESTONE, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.bronze().and(Sources.faction(NILFGAARD))),
                                EffectContext::createAndPlay)),
                // Assimilate. Deploy: Create and play a bronze Disloyal unit from your starting deck.
                card(BRAATHENS, Abilities.assimilate(1, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.startingDeck(false,
                                        Sources.bronze().and(Sources.unit()).and(Sources.keyword("disloyal"))),
                                EffectContext::createAndPlay))),
                // Assimilate. Deploy: Create and play a 1-power copy of a bronze unit from your starting deck.
                card(ARTORIUS_VIGO, Abilities.assimilate(1,
                        CardScript.builder()
                                .deploy(ctx -> ctx.create(1))
                                .creation(1, Sources.startingDeck(false, Sources.bronze().and(Sources.unit())),
                                        (ctx, cardId) -> ctx.createAndPlay(cardId, 1)))));
    }
}
