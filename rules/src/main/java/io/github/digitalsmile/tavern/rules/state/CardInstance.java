package io.github.digitalsmile.tavern.rules.state;

import io.github.digitalsmile.tavern.rules.card.CardDef;

import java.util.Objects;

/// Snapshot of one card in a match (plan section 4.2: CardDef vs. CardInstance).
///
/// The game state stores instances column-wise in arrays indexed by instance id; this record
/// is the read-only view handed to tests, agents and the console. It does not track later changes.
///
/// @param id     instance id, unique within the match, `0 ..< GameState.instanceCount()`
/// @param def    static card data
/// @param owner  player (0 or 1) whose deck the card came from
/// @param power  current power
/// @param armor  current armor
public record CardInstance(int id, CardDef def, int owner, int power, int armor) {

    public CardInstance {
        Objects.requireNonNull(def, "def");
    }
}
