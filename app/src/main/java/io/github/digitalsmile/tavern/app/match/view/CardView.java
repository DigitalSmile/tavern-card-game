package io.github.digitalsmile.tavern.app.match.view;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.Optional;

/// What the view may show of a card on the table, keyed by its instance id. A card hidden from the
/// human (the opponent's hand) shows nothing but where it is.
///
/// @param instanceId the scene key
/// @param side       the side it is on: 0 the human's, 1 the opponent's
/// @param zone       hand or row
/// @param card       name, definition and live values; empty when hidden
public record CardView(int instanceId, int side, Zone zone, Optional<Known> card) {

    /// A card the human can see.
    ///
    /// @param name     display name
    /// @param def      static data
    /// @param power    current power
    /// @param armor    current armor
    /// @param statuses current statuses, in the rules' order
    /// @param ability  ability text, plain
    /// @param charges  uses of its Order or leader ability left: -1 unlimited, 0 none (ADR 0046)
    /// @param cooldown turns until its Order or leader ability can be used again, 0 when it can
    public record Known(String name, CardDef def, int power, int armor, List<Status> statuses, String ability,
                        int charges, int cooldown) {

        public Known {
            statuses = List.copyOf(statuses);
        }

        /// A card with no Order to count.
        public Known(String name, CardDef def, int power, int armor, List<Status> statuses, String ability) {
            this(name, def, power, armor, statuses, ability, 0, 0);
        }

        /// Power above the printed value (boosted) is positive, below (damaged) negative.
        public int powerDelta() {
            return power - def.power();
        }
    }

    public boolean hidden() {
        return card.isEmpty();
    }
}
