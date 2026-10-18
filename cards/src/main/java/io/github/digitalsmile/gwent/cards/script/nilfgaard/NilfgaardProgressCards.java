package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Scenarios;
import io.github.digitalsmile.gwent.rules.script.Ability;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardCards.THIRSTY_DAME;
import static io.github.digitalsmile.gwent.cards.script.nilfgaard.NilfgaardKeywordCards.FANGS_OF_THE_EMPIRE;

/// Nilfgaard Counter and Scenario cards (ADR 0018): a Counter, the evolving Usurper with his Operatives
/// and the Masquerade Ball Scenario.
public final class NilfgaardProgressCards {

    public static final int DEITHWEN_ARBALEST = 162305;
    public static final int USURPER_OFFICER = 202655;
    public static final int USURPER_GENERAL = 202656;
    public static final int USURPER_EMPEROR = 202657;
    public static final int OPERATIVE = 202669;
    public static final int MASQUERADE_BALL = 202544;

    private static final int DEITHWEN_COUNTER = 6;
    private static final int SPAWN_ROW = 1;

    private NilfgaardProgressCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Whenever an enemy unit gains a status during your turn, damage it by 1. Counter: 6. The
                // Counter goes first: a unit whose damage is a status (Sigvald's Bleeding) reacts again at
                // once, and must see the Counter already spent (ADR 0147).
                card(DEITHWEN_ARBALEST, CardScript.builder()
                        .whenever(Reaction.STATUS_GAINED, (ctx, _, unit, _) -> {
                            var state = ctx.state();
                            if (state.sideOf(unit) != ctx.side() && state.activePlayer() == ctx.side()
                                    && ctx.counter() < DEITHWEN_COUNTER) {
                                ctx.addCounter(ctx.self(), 1);
                                ctx.damage(unit, 1);
                            }
                        })),
                // Deploy: Spawn an Operative on an enemy row and give it Spying. Zeal. Order: Seize all Spying
                // Operatives. At the start of the round, while in hand or deck, evolve.
                card(USURPER_OFFICER, Abilities.evolve(USURPER_GENERAL, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .deploy(ctx -> ctx.chooseRow(SPAWN_ROW))
                        .choice(SPAWN_ROW, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> spawnOperative(ctx, RowRef.of(row).row()))
                        .order(OrderSpec.once(), NilfgaardProgressCards::seizeOperatives))),
                // Deploy: Spawn an Operative on each enemy row and give them Spying. Zeal. Order: Seize all
                // Spying Operatives. Devotion: At the start of the round, while in hand or deck, evolve.
                card(USURPER_GENERAL, Abilities.evolveWithDevotion(USURPER_EMPEROR, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .deploy(operativesOnEachRow())
                        .order(OrderSpec.once(), NilfgaardProgressCards::seizeOperatives))),
                // Veil. Deploy: Spawn an Operative on each enemy row and give them Spying. Zeal. Order: Seize all
                // Spying Operatives. Whenever an enemy unit gains Spying, boost self by 1.
                card(USURPER_EMPEROR, CardScript.builder()
                        .statuses(Status.VEIL, Status.ZEAL)
                        .deploy(operativesOnEachRow())
                        .order(OrderSpec.once(), NilfgaardProgressCards::seizeOperatives)
                        .whenever(Reaction.STATUS_GAINED, (ctx, _, unit, status) -> {
                            if (status == Status.SPYING.ordinal() && ctx.state().sideOf(unit) != ctx.side()) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Doomed. (Token.)
                card(OPERATIVE, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed. Scenario: Progress whenever you play an Aristocrat on your side of the battlefield.
                // Prologue: Spawn a Thirsty Dame on this row. Chapter 1: Spawn and play Fangs of the Empire.
                // Chapter 2: Spawn and play Fangs of the Empire.
                card(MASQUERADE_BALL, Scenarios.scenario(
                                (ctx, unit) -> ctx.state().sideOf(unit) == ctx.side()
                                        && ctx.state().hasCategory(unit, "Aristocrat"),
                                ctx -> ctx.spawn(THIRSTY_DAME, ctx.side(), ctx.row().orElseThrow()),
                                ctx -> ctx.createAndPlay(FANGS_OF_THE_EMPIRE),
                                ctx -> ctx.createAndPlay(FANGS_OF_THE_EMPIRE))
                        .statuses(Status.DOOMED)));
    }

    private static void spawnOperative(EffectContext ctx, Row row) {
        ctx.spawnAt(OPERATIVE, ctx.enemy(), row, -1, -1, Status.SPYING);
    }

    private static Ability operativesOnEachRow() {
        return ctx -> {
            for (var row : Row.values()) {
                spawnOperative(ctx, row);
            }
        };
    }

    /// "Seize all Spying Operatives" on the enemy side.
    private static void seizeOperatives(EffectContext ctx) {
        ctx.enemyUnits().stream()
                .filter(id -> ctx.state().def(id).id() == OPERATIVE && ctx.state().hasStatus(id, Status.SPYING))
                .forEach(ctx::seize);
    }
}
