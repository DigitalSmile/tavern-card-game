package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.effect.DeckPosition;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.leader;
import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.special;
import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.unit;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards.VOLUNTEER;
import static io.github.digitalsmile.gwent.rules.card.CardColor.BRONZE;
import static io.github.digitalsmile.gwent.rules.card.CardColor.GOLD;
import static io.github.digitalsmile.gwent.rules.card.Faction.NORTHERN_REALMS;

/// Northern Realms cards of M2 batch 7: what the Northern Realms starter deck still needed (leader
/// charges, cooldown reactions, deck boosts, timers, a hand reaction), plus Runeword and Smoke Them
/// Out!. Each entry quotes the card text it implements.
public final class NorthernRealmsStarterCards {

    public static final int STOCKPILE = 202148;
    public static final int BLUE_STRIPES_SCOUT = 122310;
    public static final int SIEGE_MASTER = 122318;
    public static final int TEMERIAN_INFANTRY = 122316;
    public static final int BOMBARDMENT = 122303;
    public static final int DANDELION = 122201;
    public static final int BLOODY_BARON = 122101;
    public static final int QUEEN_MEVE = 202887;
    public static final int KING_HENSELT = 203098;
    public static final int RUNEWORD = 202255;
    public static final int SMOKE_THEM_OUT = 202649;

    private static final String SIEGE_ENGINE = "Siege Engine";
    private static final int QUEEN_MEVE_TIMER = 3;
    /// Base power of a Volunteer (dump 14.4.0); Smoke Them Out! spawns them boosted by 1.
    private static final int VOLUNTEER_POWER = 2;

    private NorthernRealmsStarterCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Order: Spawn a Volunteer on an allied row, then reduce the Cooldown of each non-Neutral unit on
                // that row by 1. Charges: 3
                leader(STOCKPILE, "Stockpile", NORTHERN_REALMS, 16, CardScript.builder()
                        .order(OrderSpec.charges(3), ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.side()), (ctx, code) -> {
                            var units = ctx.unitsOn(code).stream()
                                    .filter(id -> ctx.state().def(id).faction() != Faction.NEUTRAL).toList();
                            var ref = RowRef.of(code);
                            ctx.spawn(VOLUNTEER, ref.side(), ref.row());
                            units.forEach(id -> ctx.reduceCooldown(id, 1));
                        })),
                // Deploy (Melee): Spawn a base copy of a bronze non-Neutral allied unit at the bottom of your deck.
                unit(BLUE_STRIPES_SCOUT, "Blue Stripes Scout", NORTHERN_REALMS, BRONZE, 4, 0, 4, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets.where(Targets::alliedUnit,
                                        (s, id) -> Targets.bronze(s, id) && s.def(id).faction() != Faction.NEUTRAL),
                                (ctx, target) -> ctx.createInDeck(ctx.state().def(target).id(), ctx.side(),
                                        DeckPosition.BOTTOM))),
                // Order: Reduce an allied unit's Cooldown by 1. When you play a Siege Engine, Summon self from your
                // hand to the left of it, then draw a card.
                unit(SIEGE_MASTER, "Siege Master", NORTHERN_REALMS, BRONZE, 1, 1, 5, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.reduceCooldown(target, 1))
                        .wheneverIn(Zone.HAND, Reaction.UNIT_PLAYED, (ctx, player, subject, _) -> {
                            var state = ctx.state();
                            if (player == ctx.side() && state.zoneOf(subject).isRow() && state.sideOf(subject) == ctx.side()
                                    && state.def(subject).categories().contains(SIEGE_ENGINE)) {
                                ctx.summonFrom(ctx.self(), Zone.HAND, state.zoneOf(subject).row().orElseThrow(),
                                        state.indexOf(subject));
                                ctx.then(1);
                            }
                        })
                        .step(1, ctx -> {
                            if (Board.isOnBoard(ctx.state(), ctx.self())) {
                                ctx.draw(ctx.side());
                            }
                        })),
                // Formation. Order: Boost an allied unit by 2 for each remaining Charge of your leader ability.
                unit(TEMERIAN_INFANTRY, "Temerian Infantry", NORTHERN_REALMS, BRONZE, 3, 0, 6, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target,
                                2 * Math.max(0, ctx.state().charges(ctx.state().leaderInstance(ctx.side())))))),
                // Split 4 damage randomly between all enemy units. Increase the damage by 1 for each Siege Engine
                // you control.
                special(BOMBARDMENT, "Bombardment", NORTHERN_REALMS, BRONZE, 4, CardScript.builder()
                        .deploy(ctx -> ctx.splitDamage(ctx.enemy(), 4 + Targets.alliedWithCategory(ctx, SIEGE_ENGINE).size()))),
                // Order: Boost a unit in your deck by 2. Cooldown: 2. Inspired: At the end of your turn, boost the top
                // unit in your deck by 1.
                unit(DANDELION, "Dandelion", NORTHERN_REALMS, GOLD, 5, 0, 9, CardScript.builder()
                        .order(OrderSpec.cooldown(2), ctx -> ctx.choose(1))
                        .choice(1, Targets::deckUnits, (ctx, target) -> ctx.boost(target, 2))
                        .turnEnd(ctx -> {
                            if (Abilities.inspired(ctx)) {
                                Targets.topOfDeck(ctx, ctx.side(), Targets::unit).ifPresent(id -> ctx.boost(id, 1));
                            }
                        })),
                // Formation. Order: Reset the power of a unit. Inspired: If it was boosted, give it Bleeding equal to
                // the amount of boost it lost.
                unit(BLOODY_BARON, "Bloody Baron", NORTHERN_REALMS, GOLD, 6, 0, 9, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            int boost = ctx.state().power(target) - ctx.state().def(target).power();
                            ctx.reset(target);
                            if (Abilities.inspired(ctx) && boost > 0) {
                                ctx.giveBleeding(target, boost);
                            }
                        })),
                // Deploy: Reduce the Timer by 1 for each adjacent unit with an Inspired ability. Timer 3: Boost all
                // allied units by 1 and reset the Timer. Whenever this unit receives a boost, gain 1 Armor.
                unit(QUEEN_MEVE, "Queen Meve", NORTHERN_REALMS, GOLD, 6, 2, 9, CardScript.builder()
                        .deploy(ctx -> {
                            long inspired = ctx.adjacent().stream()
                                    .filter(id -> Targets.keyword("inspired").test(ctx.state(), id)).count();
                            if (inspired > 0) {
                                ctx.setTimer(ctx.self(), Math.max(0, ctx.state().timer(ctx.self()) - (int) inspired));
                            }
                        })
                        .timer(QUEEN_MEVE_TIMER, ctx -> {
                            ctx.allyUnits().forEach(id -> ctx.boost(id, 1));
                            ctx.setTimer(ctx.self(), QUEEN_MEVE_TIMER);
                        })
                        .whenever(Reaction.BOOSTED, (ctx, _, subject, _) -> {
                            if (subject == ctx.self()) {
                                ctx.gainArmor(ctx.self(), 1);
                            }
                        })),
                // Deploy: Play a Crew unit from your deck. Whenever an adjacent unit's Cooldown decreases, boost self
                // by the same amount.
                unit(KING_HENSELT, "King Henselt", NORTHERN_REALMS, GOLD, 3, 1, 13, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && Targets.keyword("crew").test(s, id)),
                                (ctx, target) -> ctx.playFromDeck(target))
                        .whenever(Reaction.COOLDOWN_REDUCED, (ctx, _, subject, amount) -> {
                            if (ctx.adjacent().contains(subject)) {
                                ctx.boost(ctx.self(), amount);
                            }
                        })),
                // Create and play a bronze Northern Realms Mage and give it a Shield.
                special(RUNEWORD, "Runeword", NORTHERN_REALMS, BRONZE, 5, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.bronze().and(Sources.unit())
                                        .and(Sources.faction(NORTHERN_REALMS)).and(Sources.category("Mage"))),
                                (ctx, cardId) -> ctx.createAndPlay(cardId, -1, Status.SHIELD))),
                // Spawn 2 Volunteers on an allied row. If you control a boosted unit, also boost Spawned Volunteers
                // by 1.
                special(SMOKE_THEM_OUT, "Smoke Them Out!", NORTHERN_REALMS, BRONZE, 4, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.side()), (ctx, code) -> {
                            var ref = RowRef.of(code);
                            boolean boosted = ctx.allyUnits().stream().anyMatch(id -> Board.isBoosted(ctx.state(), id));
                            int power = boosted ? VOLUNTEER_POWER + 1 : -1;
                            for (int i = 0; i < 2; i++) {
                                ctx.spawnAt(VOLUNTEER, ref.side(), ref.row(), -1, power);
                            }
                        })));
    }
}
