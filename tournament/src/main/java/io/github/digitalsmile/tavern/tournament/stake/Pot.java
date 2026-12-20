package io.github.digitalsmile.tavern.tournament.stake;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/// A Cup's Pot (game-flow 4.3, Pot per Cup): the cards each entrant paid in at registration. An entrant that
/// paid nothing still plays, but cannot win it; what an entrant paid stays in it when the entrant is out.
///
/// @param paid each paying entrant's cards, by its id, in the order they paid
public record Pot(Map<String, Stake> paid) {

    /// Nothing paid in.
    public static final Pot EMPTY = new Pot(Map.of());

    public Pot {
        paid = Collections.unmodifiableMap(new LinkedHashMap<>(paid));
    }

    /// The Pot with `entrant` having paid `stake`.
    ///
    /// @throws IllegalArgumentException when it has paid already
    public Pot with(String entrant, Stake stake) {
        if (paid.containsKey(entrant)) {
            throw new IllegalArgumentException(entrant + " has paid into the Pot already");
        }
        var next = new LinkedHashMap<>(paid);
        next.put(entrant, stake);
        return new Pot(next);
    }

    /// Whether `entrant` may win it.
    public boolean eligible(String entrant) {
        return paid.containsKey(entrant);
    }

    /// Every card in it, in the order paid.
    public List<Integer> cards() {
        var cards = new ArrayList<Integer>();
        paid.values().forEach(stake -> cards.addAll(stake.cards()));
        return List.copyOf(cards);
    }
}
