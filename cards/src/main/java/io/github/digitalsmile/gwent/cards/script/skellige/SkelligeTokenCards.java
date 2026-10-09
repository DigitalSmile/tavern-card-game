package io.github.digitalsmile.gwent.cards.script.skellige;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Skellige tokens that scripted cards create: the Harald's Pals of Harald Houndsnout and the
/// Deafening Siren of Rage of the Sea. Each entry quotes the card text it implements.
public final class SkelligeTokenCards {

    /// Harald Houndsnout spawns three of them.
    public static final int HARALDS_PAL = 201574;
    /// Rage of the Sea spawns it opposite the Rain.
    public static final int DEAFENING_SIREN = 202181;

    private SkelligeTokenCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Doomed. Deathwish: Damage a random enemy unit by 2.
                card(HARALDS_PAL, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deathwish(ctx -> ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 2)))),
                // Doomed.
                card(DEAFENING_SIREN, CardScript.builder().statuses(Status.DOOMED)));
    }
}
