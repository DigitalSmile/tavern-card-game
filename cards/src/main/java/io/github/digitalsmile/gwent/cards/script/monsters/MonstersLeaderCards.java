package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.GameView;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.DRONE;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.EKIMMARA;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.GERNICHORAS_FRUIT;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.WOODLAND_SPIRIT;

/// The Monsters leader abilities of the base set besides Carapace (the starter deck): White Frost,
/// Arachas Swarm, Force of Nature and Overwhelming Hunger; Blood Scent of the Crimson Curse and
/// Fruits of Ysgith of Thronebreaker (ADR 0112). A leader ability's
/// "Whenever …" and "At the start of your turn" listen from the command zone (ADR 0020). Each entry
/// quotes the card text.
public final class MonstersLeaderCards {

    public static final int WHITE_FROST = 200055;
    public static final int ARACHAS_SWARM = 201743;
    public static final int FORCE_OF_NATURE = 132103;
    public static final int OVERWHELMING_HUNGER = 202572;
    public static final int BLOOD_SCENT = 202185;
    public static final int FRUITS_OF_YSGITH = 202117;

    private static final String WILD_HUNT = "Wild Hunt";
    private static final String ORGANIC = "Organic";
    private static final int WHITE_FROST_TURNS = 2;
    private static final int BLOOD_SCENT_CHARGES = 3;
    private static final int BLOOD_SCENT_BLEEDING = 3;
    /// Overwhelming Hunger's continuation memo: the row code above the destroyed unit's power.
    private static final int POWER_BITS = 12;
    private static final int POWER_MASK = (1 << POWER_BITS) - 1;

    private MonstersLeaderCards() {
    }

    public static List<ScriptedCard> all() {
        // Arachas Swarm: "Whenever you play an Organic card, Spawn a Drone on a random allied row" (units
        // and specials).
        ReactionAbility swarm = (ctx, player, played, _) -> {
            if (player == ctx.side() && ctx.state().hasCategory(played, ORGANIC)) {
                ctx.spawn(DRONE, ctx.side(), Targets.randomRow(ctx));
            }
        };
        return List.of(
                // Order: Move an enemy unit to the other row and Spawn Frost on its row for 2 turns. Charges: 2.
                // Whenever you play a Wild Hunt unit, if there's Frost on the opposite row, boost it by 1.
                card(WHITE_FROST, CardScript.builder()
                        .order(OrderSpec.charges(2), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            var state = ctx.state();
                            var row = Board.rowOf(state, target).orElseThrow().other();
                            ctx.move(target, row);
                            ctx.spawnRowEffect(new RowRef(state.sideOf(target), row).code(), RowEffect.FROST,
                                    WHITE_FROST_TURNS);
                        })
                        .wheneverIn(Zone.COMMAND, Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player == ctx.side() && state.sideOf(unit) == ctx.side()
                                    && state.hasCategory(unit, WILD_HUNT) && frostOpposite(state, unit)) {
                                ctx.boost(unit, 1);
                            }
                        })),
                // Order: Spawn a Drone on an allied row. Charges: 5. Whenever you play an Organic card, Spawn a
                // Drone on a random allied row.
                card(ARACHAS_SWARM, CardScript.builder()
                        .order(OrderSpec.charges(5), ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.side()),
                                (ctx, row) -> ctx.spawn(DRONE, ctx.side(), RowRef.of(row).row()))
                        .wheneverIn(Zone.COMMAND, Reaction.UNIT_PLAYED, swarm)
                        .wheneverIn(Zone.COMMAND, Reaction.SPECIAL_PLAYED, swarm)),
                // Order: Spawn and play Woodland Spirit.
                card(FORCE_OF_NATURE, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.createAndPlay(WOODLAND_SPIRIT))),
                // Order: Destroy an allied unit, then Spawn an Ekimmara on its row and boost it by the destroyed
                // unit's power. Charges: 2. (The Ekimmara is found again on the row after the Spawn, as a
                // Deathwish of the destroyed unit may Spawn first.)
                card(OVERWHELMING_HUNGER, CardScript.builder()
                        .order(OrderSpec.charges(2), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            var state = ctx.state();
                            var row = Board.rowOf(state, target).orElseThrow();
                            int power = state.power(target);
                            ctx.destroy(target);
                            ctx.spawn(EKIMMARA, ctx.side(), row);
                            ctx.then(2, new RowRef(ctx.side(), row).code() << POWER_BITS | Math.min(power, POWER_MASK));
                        })
                        .step(2, ctx -> {
                            int power = ctx.memo() & POWER_MASK;
                            newest(ctx.unitsOn(ctx.memo() >>> POWER_BITS), ctx.state(), EKIMMARA)
                                    .ifPresent(ekimmara -> {
                                        if (power > 0) {
                                            ctx.boost(ekimmara, power);
                                        }
                                    });
                        })),
                // Order: Give an enemy unit Bleeding (3). Charges: 3 Once all Charges are used up, Spawn an Ekimmara
                // on a random allied row. (The use that spends the last charge Spawns it after its Bleeding; a
                // leader ability does not hear its own ORDER_USED.)
                card(BLOOD_SCENT, CardScript.builder()
                        .order(OrderSpec.charges(BLOOD_SCENT_CHARGES), ctx -> {
                            ctx.choose(1);
                            if (ctx.state().charges(ctx.self()) == 0) {
                                ctx.then(2);
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, BLOOD_SCENT_BLEEDING))
                        .step(2, ctx -> ctx.spawn(EKIMMARA, ctx.side(), Targets.randomRow(ctx)))),
                // Order: Spawn a Gernichora's Fruit on an allied row. At the start of your turn, if you do not
                // control any Gernichora's Fruits, reset this ability.
                card(FRUITS_OF_YSGITH, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.side()),
                                (ctx, row) -> ctx.spawn(GERNICHORAS_FRUIT, ctx.side(), RowRef.of(row).row()))
                        .wheneverIn(Zone.COMMAND, Reaction.TURN_STARTED, (ctx, player, _, _) -> {
                            if (player == ctx.side() && !Conditions.controls(ctx, GERNICHORAS_FRUIT)) {
                                ctx.resetOrder(ctx.self());
                            }
                        })));
    }

    /// Whether `unit` is still on the board (a Trap may have destroyed it since its play, ADR 0111) and the
    /// row facing its row has Frost.
    private static boolean frostOpposite(GameView state, int unit) {
        return Board.rowOf(state, unit).map(row -> state.rowEffect(GameState.opponent(state.sideOf(unit)), row)
                .equals(Optional.of(RowEffect.FROST))).orElse(false);
    }

    /// The newest instance of `cardId` among `ids`: the one a Spawn just made.
    private static Optional<Integer> newest(List<Integer> ids, GameView state, int cardId) {
        return ids.stream().filter(id -> state.def(id).id() == cardId).max(Integer::compare);
    }
}
