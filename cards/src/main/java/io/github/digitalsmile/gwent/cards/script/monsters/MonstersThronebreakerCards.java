package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.state.Row;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// The Monsters cards of the Thronebreaker set (the expansion's slice 3b, ADR 0112): Keltullis and
/// Glustyworp. The set's leader ability, Fruits of Ysgith, is in [MonstersLeaderCards], its Gernichora's
/// Fruit in [MonstersTokenCards]. Each entry quotes the card text it implements.
public final class MonstersThronebreakerCards {

    public static final int KELTULLIS = 202103;
    public static final int GLUSTYWORP = 202105;

    private static final int GLUSTYWORP_POWER = 1;
    private static final int GLUSTYWORP_BOOST = 2;

    private MonstersThronebreakerCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Melee: At the end of your turn, destroy the lowest-power unit on the side with the most units.
                // (Keltullis counts on its own side and may be the lowest; on a tie in units, no side has the
                // most and nothing is destroyed.)
                card(KELTULLIS, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (ctx.state().zoneOf(ctx.self()) != Row.MELEE.zone()) {
                                return;
                            }
                            var own = ctx.allyUnits();
                            var theirs = ctx.enemyUnits();
                            if (own.size() != theirs.size()) {
                                Board.lowestOne(ctx.state(), own.size() > theirs.size() ? own : theirs)
                                        .ifPresent(ctx::destroy);
                            }
                        })),
                // Deploy: Destroy all units with 1 power. For each unit destroyed, boost self by 2. (The units with
                // 1 power on Deploy are destroyed one step each; one that a Deathwish before it took off the board
                // is not destroyed and does not count.)
                card(GLUSTYWORP, CardScript.builder()
                        .deploy(ctx -> ctx.otherUnits().stream().filter(id -> ctx.state().power(id) == GLUSTYWORP_POWER)
                                .forEach(id -> ctx.then(1, id)))
                        .step(1, ctx -> {
                            if (Board.isOnBoard(ctx.state(), ctx.memo())) {
                                ctx.destroy(ctx.memo());
                                ctx.boost(ctx.self(), GLUSTYWORP_BOOST);
                            }
                        })));
    }
}
