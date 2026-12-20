package io.github.digitalsmile.tavern.cards.script.monsters;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.common.Statuses.bleeding;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersTokenCards.EKIMMARA;

/// The Monsters base set's Blood Moon card (ADR 0111): Dettlaff van der Eretein, who waited for the row
/// effect. Each entry quotes the card text it implements.
public final class MonstersBloodMoonCards {

    public static final int DETTLAFF_VAN_DER_ERETEIN = 202888;

    private static final String VAMPIRE = "Vampire";
    private static final int BLOOD_MOON_TURNS = 2;
    private static final int DETTLAFF_COOLDOWN = 1;

    private MonstersBloodMoonCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Deploy: Spawn Blood Moon on an enemy row for 2 turns. Increase the duration by 1 for each
                // adjacent Vampire. Order: Damage an enemy unit with Bleeding by 1. Deathblow: Spawn an Ekimmara on
                // this row. Cooldown: 1
                card(DETTLAFF_VAN_DER_ERETEIN, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> {
                            long vampires = ctx.adjacent().stream()
                                    .filter(id -> ctx.state().hasCategory(id, VAMPIRE)).count();
                            ctx.spawnRowEffect(row, RowEffect.BLOOD_MOON, BLOOD_MOON_TURNS + (int) vampires);
                        })
                        .order(OrderSpec.cooldown(DETTLAFF_COOLDOWN), ctx -> ctx.choose(2))
                        .choice(2, ctx -> ctx.enemyUnits().stream().filter(id -> bleeding(ctx.state(), id)).toList(),
                                (ctx, unit) -> ctx.damage(unit, 1))
                        .deathblow((ctx, _) -> ctx.row().ifPresent(row -> ctx.spawn(EKIMMARA, ctx.side(), row)))));
    }
}
