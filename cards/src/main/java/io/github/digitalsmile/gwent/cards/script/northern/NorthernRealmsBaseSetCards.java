package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.effect.DeckPosition;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsCards.BLUE_STRIPES_COMMANDO;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.KAEDWENI_REVENANT;

/// Northern Realms cards of M2 slice 13 (ADR 0023): the base set's unscripted Northern Realms cards;
/// Ronvid the Incessant (Unmillable set) since slice 22 (ADR 0034).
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

    private static final String SOLDIER = "Soldier";
    private static final String HUMAN = "Human";
    private static final String SPECTER = "Specter";
    private static final int FLAIL_BLEEDING = 8;
    private static final int PRISCILLA_AMOUNT = 4;
    private static final int RONVID_BOOST = 5;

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
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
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
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, boosted(ctx.state(), ctx.self())))
                        .deathblow((ctx, _) -> ctx.reset(ctx.self()))),
                // Deploy: Shuffle a bronze non-Neutral unit and all copies of it from your graveyard into your deck.
                card(PRINCESS_PAVETTA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.side(), (s, id) -> Targets.unit(s, id)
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
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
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
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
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
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 5))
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
    private static int boosted(GameState state, int id) {
        return Math.max(0, state.power(id) - state.def(id).power());
    }

    /// Cards of M2 slice 22 (ADR 0034): Ronvid the Incessant, of the Unmillable set.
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
}
