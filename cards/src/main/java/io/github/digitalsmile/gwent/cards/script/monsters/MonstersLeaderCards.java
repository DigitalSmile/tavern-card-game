package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.DRONE;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.EKIMMARA;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.WOODLAND_SPIRIT;

/// The Monsters leader abilities of the base set besides Carapace (the starter deck): White Frost,
/// Arachas Swarm, Force of Nature and Overwhelming Hunger (the expansion's slice 2). A leader
/// ability's "Whenever …" listens from the command zone (ADR 0020). Each entry quotes the card text.
public final class MonstersLeaderCards {

    public static final int WHITE_FROST = 200055;
    public static final int ARACHAS_SWARM = 201743;
    public static final int FORCE_OF_NATURE = 132103;
    public static final int OVERWHELMING_HUNGER = 202572;

    private static final String WILD_HUNT = "Wild Hunt";
    private static final String ORGANIC = "Organic";
    private static final int WHITE_FROST_TURNS = 2;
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
                        })));
    }

    /// Whether `unit` is still on the board (a Trap may have destroyed it since its play, ADR 0111) and the
    /// row facing its row has Frost.
    private static boolean frostOpposite(GameState state, int unit) {
        return Board.rowOf(state, unit).map(row -> state.rowEffect(GameState.opponent(state.sideOf(unit)), row)
                .equals(Optional.of(RowEffect.FROST))).orElse(false);
    }

    /// The newest instance of `cardId` among `ids`: the one a Spawn just made.
    private static Optional<Integer> newest(List<Integer> ids, GameState state, int cardId) {
        return ids.stream().filter(id -> state.def(id).id() == cardId).max(Integer::compare);
    }
}
