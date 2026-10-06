package io.github.digitalsmile.gwent.app.match.view;

import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.state.Zone;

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
    /// @param statuses current statuses, lower case (`shield`, `lock`)
    /// @param ability  ability text, plain
    public record Known(String name, CardDef def, int power, int armor, List<String> statuses, String ability) {

        public Known {
            statuses = List.copyOf(statuses);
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
