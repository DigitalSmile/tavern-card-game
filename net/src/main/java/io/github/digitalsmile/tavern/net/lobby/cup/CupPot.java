package io.github.digitalsmile.tavern.net.lobby.cup;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/// A multiplayer `run`'s Pot as everyone sees it (game-flow 4.3, Pot per Cup; ADR 0231): the cards paid in, who paid,
/// and once the Cup is over what each place took. Entrants are indexes of [CupView#entrants].
///
/// @param cards  the cards paid in, in the order paid
/// @param payers the entrants that paid, who alone may win it
/// @param taken  the cards each entrant took when it was paid out; empty before
public record CupPot(List<Integer> cards, List<Integer> payers, Map<Integer, List<Integer>> taken) {

    public CupPot {
        cards = List.copyOf(cards);
        payers = List.copyOf(payers);
        var copy = new TreeMap<Integer, List<Integer>>();
        taken.forEach((entrant, those) -> copy.put(entrant, List.copyOf(those)));
        taken = Collections.unmodifiableMap(copy);
    }
}
