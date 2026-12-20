package io.github.digitalsmile.tavern.cards.script.scoiatael;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelStarterCards.ELF;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelTokenCards.ELVEN_DEADEYE;

/// The Scoia'tael cards of the Thronebreaker set (ADR 0112): Gabor Zigrin, Barnabas Beckenbauer and
/// the leader ability Deadeye Ambush. Each entry quotes the card text it implements.
public final class ScoiataelThronebreakerCards {

    public static final int DEADEYE_AMBUSH = 202115;

    public static final int GABOR_ZIGRIN = 202106;
    public static final int BARNABAS_BECKENBAUER = 202107;

    private static final String DWARF = "Dwarf";
    private static final String DRYAD = "Dryad";
    private static final int AMBUSH_CHARGES = 3;
    private static final int BARNABAS_BOOST = 3;
    /// Barnabas's questions, one per category in the order of the text, and the step that forgets
    /// the units he picked.
    private static final List<String> BARNABAS_CATEGORIES = List.of(ELF, DWARF, DRYAD);
    private static final int BARNABAS_FORGET = 4;

    private ScoiataelThronebreakerCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Order: Spawn an Elven Deadeye on an allied row. Charges: 3
                card(DEADEYE_AMBUSH, CardScript.builder()
                        .order(OrderSpec.charges(AMBUSH_CHARGES), ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.side()), (ctx, code) -> {
                            var ref = RowRef.of(code);
                            ctx.spawn(ELVEN_DEADEYE, ref.side(), ref.row());
                        })),
                // Deploy (Melee): Gain Resilience. Deploy (Ranged): Gain Immunity. Whenever you play a Dwarf, boost
                // self by 1.
                card(GABOR_ZIGRIN, CardScript.builder()
                        .deploy(ctx -> ctx.row().ifPresent(row ->
                                ctx.give(ctx.self(), row == Row.MELEE ? Status.RESILIENCE : Status.IMMUNITY)))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, DWARF)) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy: Boost an allied Elf, Dwarf, and Dryad by 3. (Three units, one of each category; a unit
                // picked for one is not offered again. Barnabas remembers them until the last pick.)
                card(BARNABAS_BECKENBAUER, barnabas()));
    }

    private static CardScript.Builder barnabas() {
        var script = CardScript.builder()
                .deploy(ctx -> {
                    for (int step = 1; step <= BARNABAS_CATEGORIES.size(); step++) {
                        ctx.choose(step);
                    }
                    ctx.then(BARNABAS_FORGET);
                })
                .step(BARNABAS_FORGET, ctx -> ctx.state().remembered(ctx.self()).forEach(ctx::forget));
        for (int step = 1; step <= BARNABAS_CATEGORIES.size(); step++) {
            var category = BARNABAS_CATEGORIES.get(step - 1);
            script.choice(step, ctx -> Targets.alliedWithCategory(ctx, category).stream()
                    .filter(id -> !ctx.state().remembered(ctx.self()).contains(id)).toList(), (ctx, unit) -> {
                ctx.remember(unit);
                ctx.boost(unit, BARNABAS_BOOST);
            });
        }
        return script;
    }
}
