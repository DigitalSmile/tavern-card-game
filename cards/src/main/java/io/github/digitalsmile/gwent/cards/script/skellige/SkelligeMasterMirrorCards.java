package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.bloodthirst;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.raidDamage;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeKeywords.veteran;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.BEAR_ABOMINATION;
import static io.github.digitalsmile.gwent.cards.script.skellige.SkelligeTokenCards.HARALD_WARMONGER;

/// The Master Mirror set's Skellige cards (slice 3d): the clans at war, Harald an Craite and his evolutions, the
/// Drummonds and Tuirseach raiders, Veterans and Rupture. Each entry quotes the card text it implements.
public final class SkelligeMasterMirrorCards {

    // specials
    public static final int BLOOD_EAGLE = 202619;
    public static final int WAR_OF_CLANS = 202622;
    // bronzes
    public static final int TUIRSEACH_INVADER = 202623;
    public static final int AN_CRAITE_RAIDERS = 202624;
    public static final int DRUMMOND_VILLAGER = 202625;
    public static final int DRUMMOND_BERSERKER = 202626;
    // golds
    public static final int HARALD_AN_CRAITE = 202615;
    public static final int TYRGGVI_TUIRSEACH = 202618;
    public static final int SKJORDAL_DRUMMOND = 202620;
    public static final int HERKJA_DRUMMOND = 202621;

    /// The question of Harald's forms: "Play a bronze Warrior from your graveyard and give it Doomed"
    /// ([#raiseWarrior]).
    static final int RAISE_WARRIOR_STEP = 1;

    private static final String WARRIOR = "Warrior";

    /// A Deathblow special's continuation packs the target and "always trigger the Deathblow" into one memo:
    /// `target * 2 + always`.
    private static final int ALWAYS_STRIDE = 2;

    private static final int BLOOD_EAGLE_DAMAGE = 2;
    private static final int BLOOD_EAGLE_PROVISION = 7;
    private static final int BLOOD_EAGLE_BLOODTHIRST = 3;
    private static final int WAR_OF_CLANS_DAMAGE = 2;
    private static final int WAR_OF_CLANS_PROVISION = 4;
    private static final int RAIDERS_BLOODTHIRST = 3;
    private static final int RAIDERS_DAMAGE = 2;
    private static final int VILLAGER_BLEEDING = 4;
    private static final int BERSERKER_BERSERK = 3;
    private static final int HARALD_SELF_DAMAGE = 2;
    private static final int HERKJA_SPLIT = 3;

    private SkelligeMasterMirrorCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Echo. Damage an enemy unit by 2, then play a Warrior from your deck with a provision cost of 7 or
                // less. Deathblow: Play a Warrior from your deck instead. Bloodthirst 3: Always trigger the
                // Deathblow ability. (Bloodthirst is counted before the blow; without an enemy unit, no Warrior.)
                card(BLOOD_EAGLE, Abilities.echo(CardScript.builder())
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            boolean always = bloodthirst(ctx, BLOOD_EAGLE_BLOODTHIRST);
                            ctx.damage(target, raidDamage(ctx, BLOOD_EAGLE_DAMAGE));
                            ctx.then(2, target * ALWAYS_STRIDE + (always ? 1 : 0));
                        })
                        .step(2, ctx -> ctx.choose(deathblow(ctx) ? 4 : 3))
                        .choice(3, ctx -> Targets.deck(ctx, (s, id) -> warrior(s, id)
                                && s.def(id).provision() <= BLOOD_EAGLE_PROVISION), EffectContext::playFromDeck)
                        .choice(4, ctx -> Targets.deck(ctx, SkelligeMasterMirrorCards::warrior),
                                EffectContext::playFromDeck)),
                // Damage an enemy unit by 2. Deathblow: Play a 4-provision cost Warrior from your graveyard and give
                // it Doomed. Devotion: Always trigger the Deathblow ability.
                card(WAR_OF_CLANS, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, raidDamage(ctx, WAR_OF_CLANS_DAMAGE));
                            ctx.then(2, target * ALWAYS_STRIDE + (Conditions.devotion(ctx) ? 1 : 0));
                        })
                        .step(2, ctx -> {
                            if (deathblow(ctx)) {
                                ctx.choose(3);
                            }
                        })
                        .choice(3, ctx -> Targets.graveyard(ctx, ctx.side(), (s, id) -> warrior(s, id)
                                && s.def(id).provision() == WAR_OF_CLANS_PROVISION), (ctx, warrior) -> {
                            ctx.give(warrior, Status.DOOMED);
                            ctx.playFromGraveyard(warrior);
                        })),
                // Veil. Veteran.
                card(TUIRSEACH_INVADER, veteran(CardScript.builder().statuses(Status.VEIL))),
                // Veteran. Deploy (Bloodthirst 3): Gain Zeal. Order: Damage a unit by 2.
                card(AN_CRAITE_RAIDERS, veteran(CardScript.builder())
                        .deploy(ctx -> {
                            if (bloodthirst(ctx, RAIDERS_BLOODTHIRST)) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, RAIDERS_DAMAGE))),
                // Deploy: Give the unit to the right Bleeding (4), then give an enemy unit Bleeding (4).
                card(DRUMMOND_VILLAGER, CardScript.builder()
                        .deploy(ctx -> {
                            Board.rightOf(ctx.state(), ctx.self()).ifPresent(id -> ctx.giveBleeding(id, VILLAGER_BLEEDING));
                            ctx.choose(1);
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, VILLAGER_BLEEDING))),
                // At the end of your turn, damage self and a random enemy unit by 1. Berserk 3: Transform into a Bear
                // Abomination.
                card(DRUMMOND_BERSERKER, CardScript.builder()
                        .turnEnd(ctx -> {
                            ctx.damage(ctx.self(), 1);
                            ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 1));
                        })
                        .whenever(Reaction.UNIT_DAMAGED,
                                SkelligeKeywords.berserk(BERSERKER_BERSERK, ctx -> ctx.transform(ctx.self(), BEAR_ABOMINATION)))),
                // Deploy: Play a bronze Warrior from your graveyard, give it Doomed and damage self by 2. At the start
                // of the round, while in hand or deck, evolve. (Harald damages himself with or without a Warrior.)
                card(HARALD_AN_CRAITE, Abilities.evolve(HARALD_WARMONGER, raiseWarrior(CardScript.builder()))
                        .deploy(ctx -> {
                            ctx.choose(RAISE_WARRIOR_STEP);
                            ctx.damage(ctx.self(), HARALD_SELF_DAMAGE);
                        })),
                // Veteran. Deploy: Give an enemy unit Rupture.
                card(TYRGGVI_TUIRSEACH, veteran(CardScript.builder())
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.RUPTURE))),
                // Devotion: Veteran. Deploy: Damage an enemy unit by Skjordal's base power.
                card(SKJORDAL_DRUMMOND, SkelligeKeywords.devotionVeteran(CardScript.builder())
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ctx.state().basePower(ctx.self())))),
                // Veil. Zeal. Order (Melee): Split 3 damage randomly between enemy units on a row. At the end of your
                // turn, if the Order is not used, damage a random enemy unit by 1. (Not used: its charge is left.)
                card(HERKJA_DRUMMOND, CardScript.builder()
                        .statuses(Status.VEIL, Status.ZEAL)
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> ctx.splitDamageOnRow(row, HERKJA_SPLIT))
                        .turnEnd(ctx -> {
                            if (ctx.state().charges(ctx.self()) > 0) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 1));
                            }
                        })));
    }

    /// Registers [#RAISE_WARRIOR_STEP] on `script`: a bronze Warrior from the controller's graveyard is played
    /// and gets Doomed (marked before it leaves the graveyard, so a Veiled one is Doomed too).
    static CardScript.Builder raiseWarrior(CardScript.Builder script) {
        return script.choice(RAISE_WARRIOR_STEP, ctx -> Targets.graveyard(ctx, ctx.side(),
                (s, id) -> warrior(s, id) && Targets.bronze(s, id)), (ctx, warrior) -> {
            ctx.give(warrior, Status.DOOMED);
            ctx.playFromGraveyard(warrior);
        });
    }

    /// Whether the card is a Warrior unit.
    static boolean warrior(GameState state, int id) {
        return Targets.unit(state, id) && state.hasCategory(id, WARRIOR);
    }

    /// In a Deathblow special's continuation: whether its target was destroyed by the blow, or the memo says
    /// to always trigger the Deathblow.
    private static boolean deathblow(EffectContext ctx) {
        int target = ctx.memo() / ALWAYS_STRIDE;
        boolean always = ctx.memo() % ALWAYS_STRIDE == 1;
        return always || !Board.isOnBoard(ctx.state(), target);
    }
}
