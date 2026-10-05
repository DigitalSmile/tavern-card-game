package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.rules.script.Ability;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Nilfgaard cards of M2 slice 21 (ADR 0033): the Master Mirror set's unscripted Nilfgaard card and its
/// Duny.
public final class NilfgaardMasterMirrorCards {

    public static final int URCHEON_OF_ERLENWALD = 202661;
    public static final int DUNY = 202662;

    private NilfgaardMasterMirrorCards() {
    }

    public static List<ScriptedCard> all() {
        Ability dunyEnters = ctx -> ctx.boost(ctx.self(), spyingEnemies(ctx));
        return List.of(
                // Veil. Zeal. Order (Melee): Transform self into Duny. At the end of your turn, boost a random allied
                // unit by 1. (Duny's "when entering the battlefield" boost follows the Transform.)
                card(URCHEON_OF_ERLENWALD, CardScript.builder()
                        .statuses(Status.VEIL, Status.ZEAL)
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> {
                            int spying = spyingEnemies(ctx);
                            ctx.transform(ctx.self(), DUNY);
                            ctx.boost(ctx.self(), spying);
                        })
                        .turnEnd(ctx -> ctx.random(ctx.otherAllyUnits()).ifPresent(id -> ctx.boost(id, 1)))),
                // Immunity. When entering the battlefield, boost self by 1 for each Spying enemy unit.
                card(DUNY, CardScript.builder()
                        .statuses(Status.IMMUNITY)
                        .deploy(dunyEnters)
                        .summoned(dunyEnters)));
    }

    private static int spyingEnemies(EffectContext ctx) {
        return (int) ctx.enemyUnits().stream().filter(id -> ctx.state().hasStatus(id, Status.SPYING)).count();
    }
}
