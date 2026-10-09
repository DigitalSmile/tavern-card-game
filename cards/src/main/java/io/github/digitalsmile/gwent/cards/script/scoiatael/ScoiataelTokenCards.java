package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Scoia'tael tokens the starter deck's cards Spawn (Waylay, Dol Blathanna Archer's Deathblow).
public final class ScoiataelTokenCards {

    public static final int ELVEN_DEADEYE = 202184;

    private ScoiataelTokenCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Doomed.
                card(ELVEN_DEADEYE, CardScript.builder().statuses(Status.DOOMED)));
    }
}
