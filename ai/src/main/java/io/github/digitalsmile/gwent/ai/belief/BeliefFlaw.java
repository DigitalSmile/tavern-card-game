package io.github.digitalsmile.gwent.ai.belief;

import java.util.Arrays;
import java.util.Locale;

/// A Flaw in what a Character believes (game-flow 2.1: "a belief the Character ignores", ADR 0104).
public enum BeliefFlaw {
    /// "Does not count cards": the cards already seen stay in the belief (Stjepan).
    NO_COUNTING,
    /// "Overweights cards the player does not hold": a third of the unknown cards are the faction's
    /// golds outside the list believed in (Shakeslock).
    PARANOID,
    /// "Assumes a consistent list": a card seen off the list never makes room for others like it
    /// (Raymond Maarloeve).
    CONSISTENT,
    /// "Trusts his first read: the belief freezes after Round 1": from Round 2 on, the cards seen no
    /// longer leave the belief (Cedric, ADR 0116). The cards seen keep no time, so what Round 1 showed
    /// stops counting too.
    FROZEN;

    /// The word in a Character file: `no-counting`.
    public String word() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static BeliefFlaw parse(String word) {
        return Arrays.stream(values()).filter(flaw -> flaw.word().equals(word)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no belief flaw " + word));
    }
}
