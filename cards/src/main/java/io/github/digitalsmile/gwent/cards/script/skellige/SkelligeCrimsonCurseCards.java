package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.berserk;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.bloodthirst;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.raidDamage;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.BEAR_ABOMINATION;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.CHAMPION_OF_SVALBLOD;

/// The Crimson Curse set's Skellige cards (ADR 0112): the Svalblod cult, who wound their own units for
/// Berserk payoffs and turn into Bear Abominations. Ursine Ritual, the set's leader ability, is in
/// [SkelligeLeaderCards]; the tokens are in [SkelligeTokenCards]. Each entry quotes the card text it
/// implements.
public final class SkelligeCrimsonCurseCards {

    // specials
    public static final int PRIMAL_SAVAGERY = 202287;
    // bronzes
    public static final int SVALBLOD_RAVAGER = 152301;
    public static final int SVALBLOD_BUTCHER = 152302;
    public static final int SVALBLOD_PRIEST = 202284;
    public static final int SVALBLOD_CULTIST = 202285;
    public static final int SVALBLOD_FANATIC = 202286;
    public static final int DISGRACED_BRAWLER = 202288;
    // golds
    public static final int KNUT_THE_CALLOUS = 202277;
    public static final int SVALBLOD_TOTEM = 202278;
    public static final int ARTIS = 202279;
    public static final int VILDKAARL = 202280;
    public static final int ARNVALD = 202281;
    public static final int SIGVALD = 202282;
    public static final int CORRUPTED_FLAMINICA = 202283;

    private static final String BEAST = "Beast";
    private static final String CULTIST = "Cultist";

    private static final int SAVAGERY_DAMAGE = 2;
    private static final int RAVAGER_DAMAGE = 2;
    private static final int RAVAGER_BLOODTHIRST = 2;
    private static final int RAVAGER_BLEEDING = 2;
    private static final int BUTCHER_DAMAGE = 2;
    private static final int BUTCHER_BLEEDING = 3;
    private static final int PRIEST_BOOST = 2;
    private static final int FANATIC_BERSERK = 2;
    private static final int BRAWLER_BLOODTHIRST = 1;
    private static final int BRAWLER_BERSERK = 3;
    private static final int KNUT_BERSERK = 5;
    private static final int TOTEM_DAMAGE = 2;
    private static final int TOTEM_COOLDOWN = 1;
    private static final int ARTIS_PROVISION = 4;
    private static final int VILDKAARL_BERSERK = 2;
    private static final int FLAMINICA_BOOST = 2;

    private SkelligeCrimsonCurseCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Damage an enemy unit by 2. Deathblow: Also Spawn a Bear Abomination on a random allied row.
                card(PRIMAL_SAVAGERY, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, raidDamage(ctx, SAVAGERY_DAMAGE)))
                        .deathblow((ctx, _) -> ctx.spawn(BEAR_ABOMINATION, ctx.side(), Targets.randomRow(ctx)))),
                // Deploy (Melee): Damage an enemy unit by 2. Bloodthirst 2: Also give it Bleeding (2).
                card(SVALBLOD_RAVAGER, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            boolean thirsty = bloodthirst(ctx, RAVAGER_BLOODTHIRST);
                            ctx.damage(target, RAVAGER_DAMAGE);
                            if (thirsty) {
                                ctx.giveBleeding(target, RAVAGER_BLEEDING);
                            }
                        })),
                // Deploy: Damage an allied unit by 2, then give an enemy unit Bleeding (3). (Without an allied unit
                // to damage, no Bleeding, as with the Priest's "then".)
                card(SVALBLOD_BUTCHER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.damage(target, BUTCHER_DAMAGE);
                            ctx.choose(2);
                        })
                        .choice(2, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, BUTCHER_BLEEDING))),
                // At the end of your turn, damage the unit to the right by 1, then boost self by 2. (Without a unit
                // to the right, no boost.)
                card(SVALBLOD_PRIEST, CardScript.builder()
                        .turnEnd(ctx -> Board.rightOf(ctx.state(), ctx.self()).ifPresent(right -> {
                            ctx.damage(right, 1);
                            ctx.boost(ctx.self(), PRIEST_BOOST);
                        }))),
                // At the end of your turn, Heal the unit to the left by 1 and damage the unit to the right by 1.
                card(SVALBLOD_CULTIST, CardScript.builder()
                        .turnEnd(ctx -> {
                            leftOf(ctx.state(), ctx.self()).ifPresent(left -> ctx.heal(left, 1));
                            Board.rightOf(ctx.state(), ctx.self()).ifPresent(right -> ctx.damage(right, 1));
                        })),
                // Berserk 2: Transform into a Bear Abomination.
                card(SVALBLOD_FANATIC, CardScript.builder()
                        .whenever(Reaction.UNIT_DAMAGED,
                                berserk(FANATIC_BERSERK, ctx -> ctx.transform(ctx.self(), BEAR_ABOMINATION)))),
                // Deploy (Bloodthirst 1): Lock self. Berserk 3: Destroy self. (Locked, his Berserk no longer
                // triggers.)
                card(DISGRACED_BRAWLER, CardScript.builder()
                        .deploy(ctx -> {
                            if (bloodthirst(ctx, BRAWLER_BLOODTHIRST)) {
                                ctx.give(ctx.self(), Status.LOCK);
                            }
                        })
                        .whenever(Reaction.UNIT_DAMAGED, berserk(BRAWLER_BERSERK, ctx -> ctx.destroy(ctx.self())))),
                // Zeal. Order: Damage an allied unit by half of its current power, then damage an enemy unit by the
                // same amount. Berserk 5: At the end of your turn, refresh this ability. (The allied unit is not
                // Knut himself, as elsewhere; the half is taken before the damage.)
                card(KNUT_THE_CALLOUS, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            int half = Abilities.half(ctx.state(), ctx.state().power(target));
                            if (half > 0) {
                                ctx.damage(target, half);
                                ctx.choose(2, half);
                            }
                        })
                        .choice(2, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ctx.memo()))
                        .turnEnd(ctx -> {
                            if (ctx.state().power(ctx.self()) <= KNUT_BERSERK) {
                                ctx.resetOrder(ctx.self());
                            }
                        })),
                // Resilience. Deploy: Spawn a Svalblod Fanatic on each side of this card. Order: Damage an allied
                // unit by 2. Cooldown: 1
                card(SVALBLOD_TOTEM, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> {
                            var row = ctx.row().orElseThrow();
                            int at = Arrays.stream(ctx.state().cards(ctx.side(), row.zone())).boxed().toList()
                                    .indexOf(ctx.self());
                            ctx.spawnAt(SVALBLOD_FANATIC, ctx.side(), row, at);
                            ctx.spawnAt(SVALBLOD_FANATIC, ctx.side(), row, at + 2);
                        })
                        .order(OrderSpec.cooldown(TOTEM_COOLDOWN), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.damage(target, TOTEM_DAMAGE))),
                // Deploy: Play a 4-provision Cultist from your deck. Ranged: Whenever a unit is played, damage it by
                // half its power. (Either player's unit, the Cultist Artis plays included.)
                card(ARTIS, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && s.hasCategory(id, CULTIST)
                                && s.def(id).provision() == ARTIS_PROVISION), (ctx, card) -> ctx.playFromDeck(card))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, _, unit, _) -> {
                            var state = ctx.state();
                            if (ctx.row().equals(Optional.of(Row.RANGED)) && Board.isOnBoard(state, unit)) {
                                int half = Abilities.half(state, state.power(unit));
                                if (half > 0) {
                                    ctx.damage(unit, half);
                                }
                            }
                        })),
                // Berserk 2: Transform into Champion of Svalblod.
                card(VILDKAARL, CardScript.builder()
                        .whenever(Reaction.UNIT_DAMAGED,
                                berserk(VILDKAARL_BERSERK, ctx -> ctx.transform(ctx.self(), CHAMPION_OF_SVALBLOD)))),
                // Deploy: Transform a damaged allied unit into a Bear Abomination.
                card(ARNVALD, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::alliedUnit, SkelligeKeywords::damaged),
                                (ctx, target) -> ctx.transform(target, BEAR_ABOMINATION))),
                // Whenever this unit is damaged by other non-status abilities, gain Bleeding for the same duration
                // instead. Order: Damage a unit by the duration of Bleeding on self, then Purify self. If it was an
                // enemy unit, damage self by that amount. If it was an allied unit, boost self by that amount.
                card(SIGVALD, CardScript.builder()
                        .bleedsInstead()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1, bleeding(ctx.state(), ctx.self())))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            int amount = ctx.memo();
                            boolean enemy = ctx.state().sideOf(target) == ctx.enemy();
                            ctx.damage(target, amount);
                            ctx.purify(ctx.self());
                            if (enemy) {
                                ctx.damage(ctx.self(), amount);
                            } else {
                                ctx.boost(ctx.self(), amount);
                            }
                        })),
                // Deploy: Boost self by 2 for each unique Beast in your graveyard.
                card(CORRUPTED_FLAMINICA, CardScript.builder()
                        .deploy(ctx -> {
                            long beasts = Targets.graveyard(ctx, ctx.side(), Targets.category(BEAST)).stream()
                                    .map(id -> ctx.state().def(id).id()).distinct().count();
                            if (beasts > 0) {
                                ctx.boost(ctx.self(), FLAMINICA_BOOST * (int) beasts);
                            }
                        })));
    }

    /// The turns of Bleeding on a unit, 0 without Bleeding.
    private static int bleeding(GameState state, int id) {
        return Math.max(0, -state.vitality(id));
    }

    /// The unit directly left of a board unit, if any.
    private static Optional<Integer> leftOf(GameState state, int id) {
        var row = Board.rowOf(state, id);
        if (row.isEmpty()) {
            return Optional.empty();
        }
        var units = Board.row(state, state.sideOf(id), row.get());
        int index = units.indexOf(id);
        return index > 0 ? Optional.of(units.get(index - 1)) : Optional.empty();
    }
}
