package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.effect.Trigger;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.Ability;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.HARPY;

/// Monsters cards of the starter deck "Hungry Hollow": Carapace, units that eat allies (Consume)
/// and allies that reward dying (Deathwish), Thrive, plus the Harpy Egg that Celaeno Harpy
/// spawns. Each entry quotes the card text it implements.
public final class MonstersStarterCards {

    public static final int CARAPACE = 131101;
    public static final int NEKKER = 132305;
    public static final int GHOUL = 132306;
    public static final int SLYZARD = 200539;
    public static final int FOGLET = 132301;
    public static final int BRIDGE_TROLL = 201700;
    public static final int ROTFIEND = 200295;
    public static final int CELAENO_HARPY = 132217;
    public static final int VRAN_WARRIOR = 132308;
    public static final int GRIFFIN = 132307;
    public static final int HIDEOUS_FEAST = 132409;
    public static final int PREDATORY_DIVE = 132312;
    public static final int ABAYA = 132203;
    public static final int IMPERIAL_MANTICORE = 132209;
    public static final int MIRUNA = 132108;
    public static final int WERECAT = 201599;
    public static final int TOAD_PRINCE = 132216;
    public static final int OZZREL = 201698;
    public static final int KAYRAN = 132107;
    public static final int MOURNTART = 132202;
    public static final int HARPY_EGG = 132316;

    private static final int FOG_TURNS = 3;
    private static final int KAYRAN_MEALS = 3;
    /// "a unit with 4 or less power" (Toad Prince, Miruna).
    private static final int SMALL_UNIT = 4;

    private MonstersStarterCards() {
    }

    public static List<ScriptedCard> all() {
        // Werecat: "Damage all enemy units on the opposite row by 1", as its Deploy and its Deathwish
        // (run from the row it died on, which a Deploy repeated from the graveyard would not know).
        Ability werecatSwipe = ctx -> ctx.oppositeRow().forEach(id -> ctx.damage(id, 1));
        return List.of(
                // Order: Boost an allied unit by 3. If it's a non-Neutral unit, also give it Veil. Charges: 3
                card(CARAPACE, CardScript.builder()
                        .order(OrderSpec.charges(3), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 3);
                            if (ctx.state().def(target).faction() != Faction.NEUTRAL) {
                                ctx.give(target, Status.VEIL);
                            }
                        })),
                // Thrive. Deploy: Spawn a base copy of self on this row.
                card(NEKKER, MonstersKeywords.thrive(CardScript.builder())
                        .deploy(ctx -> ctx.spawn(ctx.state().def(ctx.self()).id(), ctx.side(), ctx.row().orElseThrow()))),
                // Deploy (Melee): Consume a bronze unit in your graveyard.
                card(GHOUL, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.side(),
                                (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)), MonstersKeywords::consume)),
                // Order: Consume an allied unit on this row. Cooldown: 1
                card(SLYZARD, CardScript.builder()
                        .order(OrderSpec.cooldown(1), ctx -> ctx.choose(1))
                        .choice(1, MonstersStarterCards::alliesOnThisRow, MonstersKeywords::consume)),
                // Deathwish: Spawn Fog on the opposite row for 3 turns.
                card(FOGLET, CardScript.builder()
                        .deathwish(ctx -> ctx.spawnRowEffect(new RowRef(ctx.enemy(), ctx.row().orElseThrow()).code(),
                                RowEffect.FOG, FOG_TURNS))),
                // Deathwish: Boost the lowest-power allied unit by 4.
                card(BRIDGE_TROLL, CardScript.builder()
                        .deathwish(ctx -> Board.lowestOne(ctx.state(), ctx.allyUnits()).ifPresent(id -> ctx.boost(id, 4)))),
                // Deathwish: Damage a random enemy unit by 5.
                card(ROTFIEND, CardScript.builder()
                        .deathwish(ctx -> ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 5)))),
                // Deploy: Consume an allied unit. Bonded: Also Spawn a Harpy Egg on this row. (Bonded is checked
                // when the Deploy starts; the Egg appears after the meal, so it is never on the menu.)
                card(CELAENO_HARPY, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            if (Conditions.bonded(ctx)) {
                                ctx.spawn(HARPY_EGG, ctx.side(), ctx.row().orElseThrow());
                            }
                        })
                        .choice(1, Targets::alliedUnit, MonstersKeywords::consume)),
                // Whenever a unit is destroyed during your turn, boost self by 1.
                card(VRAN_WARRIOR, CardScript.builder()
                        .whenever(Reaction.UNIT_DESTROYED, (ctx, _, subject, _) -> {
                            if (ctx.state().activePlayer() == ctx.side() && Targets.unit(ctx.state(), subject)) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy: Destroy an allied unit on this row. If there are no targets, destroy self.
                card(GRIFFIN, CardScript.builder()
                        .deploy(ctx -> {
                            if (alliesOnThisRow(ctx).isEmpty()) {
                                ctx.destroy(ctx.self());
                            } else {
                                ctx.choose(1);
                            }
                        })
                        .choice(1, MonstersStarterCards::alliesOnThisRow, (ctx, target) -> ctx.destroy(target))),
                // Damage an enemy unit by 3 and boost an allied unit by 3.
                card(HIDEOUS_FEAST, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.choose(2);
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 3))),
                // Each player destroys their lowest-power unit.
                card(PREDATORY_DIVE, CardScript.builder()
                        .deploy(ctx -> {
                            for (int side : List.of(ctx.side(), ctx.enemy())) {
                                Board.lowestOne(ctx.state(), Board.units(ctx.state(), side)).ifPresent(ctx::destroy);
                            }
                        })),
                // Thrive. Deploy: Trigger an allied unit's Deathwish ability. (Not a Locked unit's: a Lock
                // disables its Deathwish.)
                card(ABAYA, MonstersKeywords.thrive(CardScript.builder())
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> ctx.otherAllyUnits().stream()
                                        .filter(id -> !ctx.state().hasStatus(id, Status.LOCK))
                                        .filter(id -> ctx.script(id).map(s -> s.has(Trigger.DEATHWISH)).orElse(false))
                                        .toList(),
                                (ctx, target) -> ctx.triggerDeathwish(target))),
                // Deathwish: Destroy the lowest-power enemy unit.
                card(IMPERIAL_MANTICORE, CardScript.builder()
                        .deathwish(ctx -> Board.lowestOne(ctx.state(), ctx.enemyUnits()).ifPresent(ctx::destroy))),
                // Deathwish: Seize a random enemy unit with 4 or less power.
                card(MIRUNA, CardScript.builder()
                        .deathwish(ctx -> ctx.random(ctx.enemyUnits().stream()
                                .filter(id -> ctx.state().power(id) <= SMALL_UNIT).toList()).ifPresent(ctx::seize))),
                // Thrive. Deploy: Damage all enemy units on the opposite row by 1. Deathwish: Repeat the Deploy
                // ability.
                card(WERECAT, MonstersKeywords.thrive(CardScript.builder())
                        .deploy(werecatSwipe)
                        .deathwish(werecatSwipe)),
                // Deploy (Melee): Consume a unit with 4 or less power.
                card(TOAD_PRINCE, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets.where(Targets::anyUnit, (s, id) -> s.power(id) <= SMALL_UNIT),
                                MonstersKeywords::consume)),
                // Deploy (Melee): Consume a unit from your opponent's graveyard. Deploy (Ranged): Consume a unit
                // from your graveyard.
                card(OZZREL, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.graveyard(ctx,
                                        ctx.row().equals(Optional.of(Row.MELEE)) ? ctx.enemy() : ctx.side(), Targets::unit),
                                MonstersKeywords::consume)),
                // Immunity. Deploy: Consume 3 allied units. (Three picks, one after the other, each applied before
                // the next.)
                card(KAYRAN, CardScript.builder()
                        .statuses(Status.IMMUNITY)
                        .deploy(ctx -> ctx.chooseUpTo(1, KAYRAN_MEALS))
                        .choice(1, Targets::alliedUnit, MonstersKeywords::consume)),
                // Deploy: Banish all units in your graveyard, then boost self by 1 for each.
                card(MOURNTART, CardScript.builder()
                        .deploy(ctx -> {
                            var units = Targets.graveyard(ctx, ctx.side(), Targets::unit);
                            units.forEach(ctx::banish);
                            if (!units.isEmpty()) {
                                ctx.boost(ctx.self(), units.size());
                            }
                        })),
                // Deathwish: Spawn a Harpy on this row.
                card(HARPY_EGG, CardScript.builder()
                        .deathwish(ctx -> ctx.spawn(HARPY, ctx.side(), ctx.row().orElseThrow()))));
    }

    /// "an allied unit on this row": the other units on the card's row.
    private static List<Integer> alliesOnThisRow(EffectContext ctx) {
        return ctx.thisRow().stream().filter(id -> id != ctx.self()).toList();
    }
}
