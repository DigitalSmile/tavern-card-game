package io.github.digitalsmile.gwent.roster.dossier;

import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.state.Row;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

/// What one finished match showed about a player (game-flow 2.4), read from its replay after the
/// match, when everything is open, as a tournament shows the deck lists ([MatchReader]).
///
/// @param decklist  the deck the player played
/// @param passHands the cards in the player's hand when they passed, by round
/// @param bleed     the cards the player played in a round they began a round win up, if they did
/// @param maxBurst  the largest gain of the player's score lead over one of their turns
/// @param rows      the units the player played to each row
/// @param engines   the player's units that stood tallest at a round's end, three a round: card id
///                  to the power they stood at
/// @param mulligans the cards (ids) the player sent back in the mulligans
public record Observation(DeckList decklist, Map<Integer, Integer> passHands, OptionalInt bleed, int maxBurst,
                          Map<Row, Integer> rows, Map<Integer, Integer> engines, List<Integer> mulligans) {

    public Observation {
        Objects.requireNonNull(decklist, "decklist");
        passHands = Map.copyOf(passHands);
        Objects.requireNonNull(bleed, "bleed");
        rows = rows.isEmpty() ? Map.of() : Map.copyOf(new EnumMap<>(rows));
        engines = Map.copyOf(engines);
        mulligans = List.copyOf(mulligans);
    }
}
