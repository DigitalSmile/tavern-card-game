package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.EITHNE_MOTHER;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.SHAPING_NATURE_BOOST;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.SHAPING_NATURE_VEIL;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.SHAPING_NATURE_VITALITY;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.YOUNG_DRYAD;

/// The Scoia'tael cards of the Master Mirror set: Eithné and the Dryads and Treants of Brokilon. Eithné's
/// evolutions and the modes of Shaping Nature are in [ScoiataelTokenCards]. Each entry quotes the card text it
/// implements.
public final class ScoiataelMasterMirrorCards {

    public static final int EITHNE_YOUNG_QUEEN = 202670;
    public static final int FOREST_PROTECTOR = 202673;
    public static final int SHAPING_NATURE = 202674;
    public static final int FREIXENET = 202675;
    public static final int DUNCA = 202676;
    public static final int CIRCLE_OF_LIFE = 202677;
    public static final int HAMADRYAD = 202678;
    public static final int DUEN_CANELL_GUARDIAN = 202679;
    public static final int OAKCRITTERS = 202680;
    public static final int ABANDONED_GIRL = 202681;

    private static final String NATURE = "Nature";
    private static final String DRYAD = "Dryad";
    private static final int FREIXENET_COOLDOWN = 4;
    private static final int DUNCA_DAMAGE = 3;
    private static final int CIRCLE_DAMAGE = 3;
    private static final int CIRCLE_BOOST = 2;
    private static final int GUARDIAN_DAMAGE = 2;
    private static final int OAKCRITTERS_BLEEDING = 4;
    /// A card's own target question.
    private static final int TARGET_STEP = 1;
    /// Shaping Nature's mode, a pick among its three mode cards.
    private static final int MODE_STEP = 2;
    /// Circle of Life's Deathblow question.
    private static final int DEATHBLOW_STEP = 3;
    /// Circle of Life's "then" continuation.
    private static final int THEN_STEP = 4;

    private ScoiataelMasterMirrorCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.of(specials(), bronzes(), golds()).flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> specials() {
        return List.of(
                // Echo. Choose one: Boost an allied unit by 7 and give it Veil. Boost an allied unit by 9. Boost an
                // allied unit by 6 and give it Vitality (6). (A mode is picked among the three Shaping Nature cards
                // and runs here; none of them is played.)
                card(SHAPING_NATURE, ScoiataelTokenCards.shapingNatureModes(Abilities.echo(CardScript.builder()))
                        .deploy(ctx -> ctx.chooseCard(MODE_STEP))
                        .creation(MODE_STEP, Sources.cards(SHAPING_NATURE_VEIL, SHAPING_NATURE_BOOST, SHAPING_NATURE_VITALITY),
                                ScoiataelTokenCards::shapeNature)),
                // Damage an enemy unit by 3, then boost a random non-Neutral unit in your hand by 2. Deathblow: Boost a
                // non-Neutral unit in your hand instead. (The counter marks a Deathblow until the boost.)
                card(CIRCLE_OF_LIFE, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(TARGET_STEP);
                            ctx.then(THEN_STEP);
                        })
                        .choice(TARGET_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, CIRCLE_DAMAGE))
                        .deathblow((ctx, _) -> {
                            ctx.addCounter(ctx.self(), 1);
                            ctx.choose(DEATHBLOW_STEP);
                        })
                        .choice(DEATHBLOW_STEP, ScoiataelMasterMirrorCards::nonNeutralHandUnits,
                                (ctx, unit) -> ctx.boost(unit, CIRCLE_BOOST))
                        .step(THEN_STEP, ctx -> {
                            if (ctx.counter() > 0) {
                                ctx.addCounter(ctx.self(), -ctx.counter());
                            } else {
                                ctx.random(nonNeutralHandUnits(ctx)).ifPresent(unit -> ctx.boost(unit, CIRCLE_BOOST));
                            }
                        })));
    }

    private static List<ScriptedCard> bronzes() {
        return List.of(
                // Symbiosis. At the end of your turn, if this unit has Vitality, boost self by 1. (Checked as the turn
                // ends, before the Vitality ticks.)
                card(HAMADRYAD, ScoiataelKeywords.symbiosis(CardScript.builder()
                        .whenever(Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            if (player == ctx.side() && ctx.state().vitality(ctx.self()) > 0) {
                                ctx.boost(ctx.self(), 1);
                            }
                        }))),
                // Veil. Symbiosis. Order: Damage an enemy unit by 2.
                card(DUEN_CANELL_GUARDIAN, ScoiataelKeywords.symbiosis(CardScript.builder()
                        .statuses(Status.VEIL)
                        .order(OrderSpec.once(), ctx -> ctx.choose(TARGET_STEP))
                        .choice(TARGET_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, GUARDIAN_DAMAGE)))),
                // Deploy (Melee): Give an enemy unit Bleeding (4). Deploy (Ranged): Spawn a base copy of self on this
                // row. Devotion: Combine both abilities instead.
                card(OAKCRITTERS, CardScript.builder()
                        .deploy(ctx -> {
                            boolean devotion = Conditions.devotion(ctx);
                            boolean melee = ScoiataelStarterCards.onMelee(ctx);
                            if (devotion || melee) {
                                ctx.choose(TARGET_STEP);
                            }
                            if (devotion || !melee) {
                                ctx.spawn(OAKCRITTERS, ctx.side(), ctx.row().orElseThrow());
                            }
                        })
                        .choice(TARGET_STEP, Targets::enemyUnit,
                                (ctx, target) -> ctx.giveBleeding(target, OAKCRITTERS_BLEEDING))),
                // Order: Transform into a Young Dryad without changing power, then gain Vitality equal to the number of
                // Dryads on this row. (Self is one of them.)
                card(ABANDONED_GIRL, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> {
                            int power = ctx.state().power(ctx.self());
                            int dryads = 1 + (int) ctx.thisRow().stream()
                                    .filter(id -> id != ctx.self() && ctx.state().hasCategory(id, DRYAD)).count();
                            ctx.transform(ctx.self(), YOUNG_DRYAD);
                            ctx.setPower(ctx.self(), power);
                            ctx.giveVitality(ctx.self(), dryads);
                        })));
    }

    private static List<ScriptedCard> golds() {
        return List.of(
                // Deploy: Spawn a Young Dryad on this row. At the start of the round, while in hand or deck, evolve.
                card(EITHNE_YOUNG_QUEEN, Abilities.evolve(EITHNE_MOTHER, CardScript.builder()
                        .deploy(ctx -> ctx.spawn(YOUNG_DRYAD, ctx.side(), ctx.row().orElseThrow())))),
                // Deploy: Play a bronze Nature card from your graveyard.
                card(FOREST_PROTECTOR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(TARGET_STEP))
                        .choice(TARGET_STEP, ctx -> Targets.graveyard(ctx, ctx.side(),
                                        (s, id) -> Targets.bronze(s, id) && s.hasCategory(id, NATURE)),
                                (ctx, card) -> ctx.playFromGraveyard(card))),
                // Zeal. Order (Ranged): Spawn a Young Dryad on this row. Cooldown: 4 Devotion: At the end of your turn,
                // reduce the Cooldown by the duration of Vitality on self. (Read as the turn ends, before the Vitality
                // ticks.)
                card(FREIXENET, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(FREIXENET_COOLDOWN), Abilities.ON_RANGED,
                                ctx -> ctx.spawn(YOUNG_DRYAD, ctx.side(), Row.RANGED))
                        .whenever(Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            int vitality = ctx.state().vitality(ctx.self());
                            if (player == ctx.side() && vitality > 0 && Conditions.devotion(ctx)) {
                                ctx.reduceCooldown(ctx.self(), vitality);
                            }
                        })),
                // Veil. Zeal. Order (Melee): Damage an enemy unit by 3. At the end of your turn, if the Order is not
                // used, boost a random non-Neutral unit in your hand by 1. (Not used: it still has its charge.)
                card(DUNCA, CardScript.builder()
                        .statuses(Status.VEIL, Status.ZEAL)
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> ctx.choose(TARGET_STEP))
                        .choice(TARGET_STEP, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, DUNCA_DAMAGE))
                        .turnEnd(ctx -> {
                            if (ctx.state().charges(ctx.self()) > 0) {
                                ctx.random(nonNeutralHandUnits(ctx)).ifPresent(unit -> ctx.boost(unit, 1));
                            }
                        })));
    }

    /// "A non-Neutral unit in your hand".
    static List<Integer> nonNeutralHandUnits(EffectContext ctx) {
        return Board.handUnits(ctx.state(), ctx.side()).stream()
                .filter(id -> ctx.state().def(id).faction() != Faction.NEUTRAL).toList();
    }
}
