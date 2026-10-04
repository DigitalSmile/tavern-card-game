package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Monsters tokens that cards of the scripted factions create (ADR 0030). Monsters decks are not
/// in scope yet; these only make the created cards behave.
public final class MonstersTokenCards {

    /// Sandor de Baccalà spawns it into the opponent's deck.
    public static final int DRONE = 132304;

    private MonstersTokenCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Doomed.
                card(DRONE, CardScript.builder().statuses(Status.DOOMED)));
    }
}
