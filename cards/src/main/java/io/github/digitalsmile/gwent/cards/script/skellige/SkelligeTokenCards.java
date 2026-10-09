package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Leaders;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.cards.script.infusion.Infusions;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Skellige tokens that scripted cards create: the Harald's Pals of Harald Houndsnout, the Deafening
/// Siren of Rage of the Sea, Patricidal Fury and Arnjolf, and the Svalblod cult's Bear Abomination,
/// Champion of Svalblod and Arnjolf the Patricide (ADR 0112), the Crow Clan's Crow and the two modes
/// of Gigascorpion Decoction (slice 3c), Harald an Craite's two evolutions (slice 3d), and Bjorn's Drakkar, the
/// Skellige Wolves and Tyr: Master of An Skellig (slice 3e). Each entry quotes the card text it implements.
public final class SkelligeTokenCards {

    /// Harald Houndsnout spawns three of them.
    public static final int HARALDS_PAL = 201574;
    /// Rage of the Sea spawns it opposite the Rain; Patricidal Fury and Arnjolf spawn it wounded.
    public static final int DEAFENING_SIREN = 202181;
    /// Ursine Ritual, Arnvald, Svalblod Fanatic and Primal Savagery make it.
    public static final int BEAR_ABOMINATION = 202289;
    /// Vildkaarl transforms into it.
    public static final int CHAMPION_OF_SVALBLOD = 202292;
    /// Patricidal Fury plays it once its charges are used up.
    public static final int ARNJOLF_THE_PATRICIDE = 202182;
    /// Mask of Uroboros, Crowmother, Crow's-eye Rhizome spawn it; Axel Three-Eyes and Crow Clan Druid use it.
    public static final int CROW = 202568;
    /// Gigascorpion Decoction's first mode.
    public static final int GIGASCORPION_DECOCTION_CONDENSE = 201709;
    /// Gigascorpion Decoction's second mode.
    public static final int GIGASCORPION_DECOCTION_SPREAD = 201710;
    /// Harald an Craite evolves into it.
    public static final int HARALD_WARMONGER = 202616;
    /// Harald: Warmonger evolves into it.
    public static final int HARALD_THE_CRIPPLE = 202617;
    /// Endless Voyage spawns and refits it.
    public static final int BJORNS_DRAKKAR = 203126;
    /// Feral Bond spawns them on an enemy row.
    public static final int SKELLIGE_WOLVES = 203187;
    /// Tyr: Slayer of Yngvar evolves into it.
    public static final int TYR_MASTER_OF_AN_SKELLIG = 203205;

    /// The continuation that damages a Siren just spawned ([#spawnWoundedSiren]).
    static final int SIREN_STEP = 70;
    /// The unit question of Gigascorpion Decoction: Condense ([#gigascorpionModes]).
    static final int CONDENSE_STEP = 71;
    /// The enemy row question of Gigascorpion Decoction: Spread ([#gigascorpionModes]).
    static final int SPREAD_STEP = 72;

    private static final int GIGASCORPION_HITS = 6;
    private static final int DRAKKAR_DAMAGE = 1;

    private SkelligeTokenCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Doomed. Deathwish: Damage a random enemy unit by 2.
                card(HARALDS_PAL, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deathwish(ctx -> ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 2)))),
                // Doomed.
                card(DEAFENING_SIREN, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed.
                card(BEAR_ABOMINATION, CardScript.builder().statuses(Status.DOOMED)),
                // Order: Destroy an allied unit, then Heal self.
                card(CHAMPION_OF_SVALBLOD, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.destroy(target);
                            ctx.heal(ctx.self());
                        })),
                // Doomed.
                card(CROW, CardScript.builder().statuses(Status.DOOMED)),
                // Damage a unit by 1 six times.
                card(GIGASCORPION_DECOCTION_CONDENSE, gigascorpionModes(CardScript.builder()
                        .deploy(ctx -> gigascorpion(ctx, GIGASCORPION_DECOCTION_CONDENSE)))),
                // Split 6 damage randomly between all units on an enemy row.
                card(GIGASCORPION_DECOCTION_SPREAD, gigascorpionModes(CardScript.builder()
                        .deploy(ctx -> gigascorpion(ctx, GIGASCORPION_DECOCTION_SPREAD)))),
                // Deploy: Play a bronze Warrior from your graveyard and give it Doomed. Devotion: At the start of the
                // round, while in hand or deck, evolve.
                card(HARALD_WARMONGER, Abilities.evolveWithDevotion(HARALD_THE_CRIPPLE,
                        SkelligeMasterMirrorCards.raiseWarrior(CardScript.builder()))
                        .deploy(ctx -> ctx.choose(SkelligeMasterMirrorCards.RAISE_WARRIOR_STEP))),
                // Veil. Deploy: Play a bronze Warrior from your graveyard and give it Doomed. Whenever you play a
                // Warrior, damage a random enemy unit by 1.
                card(HARALD_THE_CRIPPLE, SkelligeMasterMirrorCards.raiseWarrior(CardScript.builder())
                        .statuses(Status.VEIL)
                        .deploy(ctx -> ctx.choose(SkelligeMasterMirrorCards.RAISE_WARRIOR_STEP))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && SkelligeMasterMirrorCards.warrior(ctx.state(), unit)) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 1));
                            }
                        })),
                // Doomed. Deploy: Spawn a Deafening Siren on the opposite row and damage it by 1.
                card(ARNJOLF_THE_PATRICIDE, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> spawnWoundedSiren(ctx, ctx.enemy(), ctx.row().orElseThrow()))
                        .step(SIREN_STEP, SkelligeTokenCards::damageSiren)),
                // Doomed. Order: Damage an enemy unit by 1 and Infuse it with "Whenever this unit takes damage from
                // other abilities, damage self by the same amount". Charge: 1
                card(BJORNS_DRAKKAR, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .order(OrderSpec.charges(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, DRAKKAR_DAMAGE);
                            ctx.infuse(target, Infusions.DRAKKAR_GRAPPLE);
                        })),
                // Doomed. Immunity. Deathwish: Spawn a base copy of self on the opposite row.
                card(SKELLIGE_WOLVES, CardScript.builder()
                        .statuses(Status.DOOMED, Status.IMMUNITY)
                        .deathwish(ctx -> ctx.spawn(SKELLIGE_WOLVES, GameState.opponent(ctx.side()), ctx.row().orElseThrow()))),
                // Doomed. Deploy: Move a bronze non-Neutral unit from your graveyard to your hand, then Discard a card.
                // The first time a bronze unit leaves your graveyard each allied turn, boost it by its base power.
                // (Leaving: played, Summoned, returned or put in the deck; the counter keeps the turn.)
                card(TYR_MASTER_OF_AN_SKELLIG, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.choose(2);
                        })
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.side(), (s, id) -> Targets.unit(s, id)
                                && Targets.bronze(s, id) && s.def(id).faction() != Faction.NEUTRAL), (ctx, unit) -> ctx.returnToHand(unit))
                        .choice(2, EffectContext::hand, (ctx, card) -> ctx.discard(card))
                        .whenever(Reaction.GRAVEYARD_CHANGED, (ctx, side, unit, direction) -> {
                            var state = ctx.state();
                            if (direction < 0 && side == ctx.side() && state.activePlayer() == ctx.side()
                                    && ctx.counter() != state.turn() && Targets.unit(state, unit) && Targets.bronze(state, unit)) {
                                ctx.addCounter(ctx.self(), state.turn() - ctx.counter());
                                ctx.boost(unit, state.basePower(unit));
                            }
                        })));
    }

    /// Registers the questions of Gigascorpion Decoction's modes on `script`: [#CONDENSE_STEP], a unit damaged
    /// by 1 six times, and [#SPREAD_STEP], an enemy row that takes 6 damage split randomly between its units.
    static CardScript.Builder gigascorpionModes(CardScript.Builder script) {
        return script
                .choice(CONDENSE_STEP, Targets::anyUnit, (ctx, target) -> {
                    for (int i = 0; i < GIGASCORPION_HITS; i++) {
                        ctx.damage(target, 1);
                    }
                })
                .choice(SPREAD_STEP, ctx -> ctx.rows(ctx.enemy()),
                        (ctx, row) -> ctx.splitDamageOnRow(row, GIGASCORPION_HITS));
    }

    /// Runs Gigascorpion Decoction's `mode` (one of its two mode cards) from a script with
    /// [#gigascorpionModes].
    static void gigascorpion(EffectContext ctx, int mode) {
        if (mode == GIGASCORPION_DECOCTION_CONDENSE) {
            ctx.choose(CONDENSE_STEP);
        } else {
            ctx.chooseRow(SPREAD_STEP);
        }
    }

    /// "Spawn a Deafening Siren on `row` of `side` and damage it by 1": the script running it registers
    /// [#SIREN_STEP] as [#damageSiren], which finds the new Siren by its instance id.
    static void spawnWoundedSiren(EffectContext ctx, int side, Row row) {
        int siren = Leaders.nextInstance(ctx);
        ctx.spawn(DEAFENING_SIREN, side, row);
        ctx.then(SIREN_STEP, siren);
    }

    /// The second half of [#spawnWoundedSiren]: damages the Siren by 1 if it was spawned (the Spawn
    /// fizzles on a full row).
    static void damageSiren(EffectContext ctx) {
        int siren = ctx.memo();
        var state = ctx.state();
        if (siren < state.instanceCount() && Board.isOnBoard(state, siren) && state.def(siren).id() == DEAFENING_SIREN) {
            ctx.damage(siren, 1);
        }
    }
}
