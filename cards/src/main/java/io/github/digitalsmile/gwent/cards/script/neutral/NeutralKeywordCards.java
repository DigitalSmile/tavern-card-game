package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.script.Ability;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.rules.card.Faction.NEUTRAL;


/// Neutral cards with the keywords of M2 batches 4 and 5: Poison, Deathblow, Seize, Adrenaline,
/// Bonded, Barricade, Create. Each entry quotes the card text it implements.
public final class NeutralKeywordCards {

    public static final int KING_COBRA = 202486;
    public static final int MARAAL = 202479;
    public static final int BASILISK_VENOM = 202491;
    public static final int DEVILS_PUFFBALL = 202207;
    public static final int ARACHAS_VENOM = 200023;
    public static final int DANCING_STAR = 202206;
    public static final int NORTHERN_WIND = 202208;
    public static final int SAMUM = 202210;
    public static final int GREGOIRE_DE_GORGON = 202199;
    public static final int VIGOS_MUZZLE = 200225;
    public static final int ESKEL = 112202;
    public static final int VESEMIR = 112203;
    public static final int LAMBERT = 112204;
    public static final int CUTTHROAT = 202217;
    public static final int IRON_FALCON_INFANTRY = 202409;
    public static final int CARAVAN_VANGUARD = 202484;
    public static final int WAGENBURG = 202407;
    public static final int MANTLET = 202413;
    public static final int UMAS_CURSE = 200058;
    public static final int AGUARA_TRUE_FORM = 200056;
    public static final int TRISS_TELEKINESIS = 201773;
    public static final int GASCON_IRON_FALCON = 202400;

    private NeutralKeywordCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Deploy: Poison an enemy unit.
                card(KING_COBRA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.poison(target))),
                // Deploy: Poison an enemy unit. Order (Melee): Poison an enemy unit.
                card(MARAAL, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.poison(target))),
                // Order: Poison a unit.
                card(BASILISK_VENOM, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.poison(target))),
                // Damage an enemy unit by 3. Deathblow: Poison adjacent enemy units.
                card(DEVILS_PUFFBALL, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3))
                        .deathblow((ctx, kill) -> kill.adjacent().forEach(ctx::poison))),
                // Damage a unit by 3. Deathblow: Also damage adjacent units by 3.
                card(ARACHAS_VENOM, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 3))
                        .deathblow((ctx, kill) -> kill.adjacent().forEach(id -> ctx.damage(id, 3)))),
                // Damage an enemy unit by 3. Deathblow: Damage the unit to the right by 1 less.
                card(DANCING_STAR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3))
                        .deathblow((ctx, kill) -> kill.rightUnit().ifPresent(id -> ctx.damage(id, 2)))),
                // Damage a unit by 4. Deathblow: Banish it.
                card(NORTHERN_WIND, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 4))
                        .deathblow((ctx, kill) -> ctx.banish(kill.victim()))),
                // Damage a unit by 3. Deathblow: Move the adjacent units to the other row.
                card(SAMUM, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 3))
                        .deathblow((ctx, kill) -> kill.adjacent().forEach(id -> ctx.move(id, kill.row().other())))),
                // Deploy (Melee): Damage an enemy unit by 1. Deathblow: Boost self by 8 and gain a Shield.
                card(GREGOIRE_DE_GORGON, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .deathblow((ctx, _) -> {
                            ctx.boost(ctx.self(), 8);
                            ctx.give(ctx.self(), Status.SHIELD);
                        })),
                // Lock an enemy unit with 6 or less power and Seize it.
                card(VIGOS_MUZZLE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) <= 6), (ctx, target) -> {
                            ctx.give(target, Status.LOCK);
                            ctx.seize(target);
                        })),
                // Deploy (Adrenaline 4): Summon Vesemir and Lambert from your deck.
                card(ESKEL, CardScript.builder()
                        .deploy(summonWitchers(VESEMIR, LAMBERT))),
                // Deploy (Adrenaline 4): Summon Eskel and Lambert from your deck.
                card(VESEMIR, CardScript.builder()
                        .deploy(summonWitchers(ESKEL, LAMBERT))),
                // Deploy (Adrenaline 4): Summon Eskel and Vesemir from your deck.
                card(LAMBERT, CardScript.builder()
                        .deploy(summonWitchers(ESKEL, VESEMIR))),
                // Deploy: Destroy an enemy unit with 2 or less power. Bonded: … with 4 or less power instead.
                card(CUTTHROAT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> {
                            int limit = Conditions.bonded(ctx) ? 4 : 2;
                            return ctx.enemyUnits().stream().filter(id -> ctx.state().power(id) <= limit).toList();
                        }, (ctx, target) -> ctx.destroy(target))),
                // At the end of your turn, boost self by 1 if this is the only card on its row.
                // Bonded: At the end of your turn, boost self by 1 instead.
                card(IRON_FALCON_INFANTRY, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (Conditions.bonded(ctx) || ctx.thisRow().size() == 1) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy (Melee): Boost self by 3. Deploy (Ranged): Spawn a base copy of self on this
                // row. Bonded: Combine both abilities instead.
                card(CARAVAN_VANGUARD, CardScript.builder()
                        .deploy(ctx -> {
                            boolean bonded = Conditions.bonded(ctx);
                            var row = ctx.row().orElseThrow();
                            if (bonded || row == Row.MELEE) {
                                ctx.boost(ctx.self(), 3);
                            }
                            if (bonded || row == Row.RANGED) {
                                ctx.spawn(ctx.state().def(ctx.self()).id(), ctx.state().sideOf(ctx.self()), row);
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
                // Create and play a gold unit from any faction.
                card(UMAS_CURSE, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.gold().and(Sources.unit())), EffectContext::createAndPlay)),
                // Deploy (Ranged): Create and play a special card from any faction.
                card(AGUARA_TRUE_FORM, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.create(1)))
                        .creation(1, Sources.catalog(Sources.special()), EffectContext::createAndPlay)),
                // Deploy (Ranged): Create and play a bronze special card from either player's starting deck.
                card(TRISS_TELEKINESIS, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.create(1)))
                        .creation(1, Sources.bothStartingDecks(Sources.bronze().and(Sources.special())),
                                EffectContext::createAndPlay)),
                // Deploy: Create and play a bronze Neutral Bandit unit.
                card(GASCON_IRON_FALCON, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.bronze().and(Sources.unit())
                                .and(Sources.faction(NEUTRAL)).and(Sources.category("Bandit"))),
                                EffectContext::createAndPlay)));
    }

    /// `Deploy (Adrenaline 4): Summon … from your deck` to this unit's row.
    private static Ability summonWitchers(int first, int second) {
        return ctx -> {
            if (!Conditions.adrenaline(ctx, 4)) {
                return;
            }
            Optional<Row> row = ctx.row();
            for (int cardId : List.of(first, second)) {
                deckCopy(ctx, cardId).ifPresent(id -> row.ifPresent(r -> ctx.summon(id, r)));
            }
        };
    }

    private static Optional<Integer> deckCopy(EffectContext ctx, int cardId) {
        return ctx.deck().stream().filter(id -> ctx.state().def(id).id() == cardId).findFirst();
    }
}
