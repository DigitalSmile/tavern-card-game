package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Monsters tokens that scripted cards create (ADR 0030): the Drone of Sandor de Baccalà, Arachas
/// Swarm and the Arachas cards, the Harpy of the Harpy Egg (the Monsters starter deck), the Ekimmara
/// of Overwhelming Hunger, the Woodland Spirit of Force of Nature and the Frightener that Frightener:
/// Dormant awakens into (the Monsters base set); the Gernichora's Fruit of Fruits of Ysgith (slice 3b,
/// ADR 0112); the Rat of the Merchants of Ofir Specters and Wererat (slice 3c).
public final class MonstersTokenCards {

    /// Sandor de Baccalà spawns it into the opponent's deck; Arachas Swarm, Arachas Nest and Arachas
    /// Behemoth spawn it on the controller's rows.
    public static final int DRONE = 132304;
    /// A Harpy Egg's Deathwish spawns it.
    public static final int HARPY = 132315;
    /// Overwhelming Hunger spawns it on the destroyed unit's row; Blood Scent, Crimson Curse, Katakan and
    /// Dettlaff van der Eretein spawn it too.
    public static final int EKIMMARA = 132313;
    /// Force of Nature spawns and plays it.
    public static final int WOODLAND_SPIRIT = 202706;
    /// Frightener: Dormant transforms into it.
    public static final int FRIGHTENER_AWAKENED = 202104;
    /// Fruits of Ysgith spawns it on an allied row.
    public static final int GERNICHORAS_FRUIT = 202183;
    /// Plague Maiden, Noonwraith, Nightwraith and Wererat spawn it.
    public static final int RAT = 202567;

    private MonstersTokenCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Doomed.
                card(DRONE, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed.
                card(HARPY, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed.
                card(EKIMMARA, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed.
                card(WOODLAND_SPIRIT, CardScript.builder().statuses(Status.DOOMED)),
                // Immunity.
                card(FRIGHTENER_AWAKENED, CardScript.builder().statuses(Status.IMMUNITY)),
                // Doomed. Thrive.
                card(GERNICHORAS_FRUIT, MonstersKeywords.thrive(CardScript.builder().statuses(Status.DOOMED))),
                // Doomed.
                card(RAT, CardScript.builder().statuses(Status.DOOMED)));
    }
}
