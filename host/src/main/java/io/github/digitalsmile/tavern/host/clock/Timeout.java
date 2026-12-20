package io.github.digitalsmile.tavern.host.clock;

import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.random.Pcg32;

import java.util.List;

/// What the host plays for a player whose time ran out (ADR 0198), from their legal actions:
///
/// 1. in the mulligan, they keep their hand;
/// 2. asked a choice, a random option;
/// 3. after their card, the turn ends;
/// 4. otherwise a random card is played, as tavern plays one; with none to play, they pass.
///
/// A choice or an order that the card brings is asked again, and its time has run out too, so a
/// timed-out turn plays through to its end.
public final class Timeout {

    private Timeout() {
    }

    /// The action to play, drawn with `random` where it is random.
    ///
    /// @throws IllegalArgumentException when `legal` is empty
    public static Action action(List<Action> legal, Pcg32 random) {
        if (legal.isEmpty()) {
            throw new IllegalArgumentException("no legal action");
        }
        if (legal.stream().anyMatch(action -> action instanceof EndMulligan)) {
            return new EndMulligan();
        }
        var choices = legal.stream().filter(action -> action instanceof Choose).toList();
        if (!choices.isEmpty()) {
            return choices.get(random.nextInt(choices.size()));
        }
        if (legal.stream().anyMatch(action -> action instanceof EndTurn)) {
            return new EndTurn();
        }
        var cards = legal.stream().filter(action -> action instanceof PlayCard || action instanceof PlaySpecial).toList();
        if (!cards.isEmpty()) {
            return cards.get(random.nextInt(cards.size()));
        }
        return legal.stream().filter(action -> action instanceof Pass).findFirst().orElse(legal.getFirst());
    }
}
