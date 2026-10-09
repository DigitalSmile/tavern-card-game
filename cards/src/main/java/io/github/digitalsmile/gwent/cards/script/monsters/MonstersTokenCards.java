package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Monsters tokens that scripted cards create (ADR 0030): the Drone of Sandor de Baccalà and
/// the Harpy of the Harpy Egg (the Monsters starter deck).
public final class MonstersTokenCards {

    /// Sandor de Baccalà spawns it into the opponent's deck.
    public static final int DRONE = 132304;
    /// A Harpy Egg's Deathwish spawns it.
    public static final int HARPY = 132315;

    private MonstersTokenCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Doomed.
                card(DRONE, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed.
                card(HARPY, CardScript.builder().statuses(Status.DOOMED)));
    }
}
