package io.github.digitalsmile.gwent.tournament.collection;

import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.tournament.bracket.Bracket;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/// The world a Modern Run holds (game-flow delta 4: "every Character's Collection, deck and Provision allowance
/// change during play"; ADR 0183): the allowance numbers, and what each entrant met so far holds, by its id.
/// A Character joins when it first enters a Cup of the Run, with its Collection and its Tier's allowance.
///
/// Within a Cup the Holdings stand as they were at its start, so the Characters' Lineups for it are fixed by
/// them; the allowance each entrant gained in the Cup joins at its end ([#afterCup]).
///
/// @param rules    the allowance numbers
/// @param entrants what each entrant holds, the player first
public record Holdings(AllowanceRules rules, Map<String, Holding> entrants) {

    public Holdings {
        Objects.requireNonNull(rules, "rules");
        entrants = Collections.unmodifiableMap(new LinkedHashMap<>(entrants));
        if (!entrants.containsKey(Entrant.PLAYER.id())) {
            throw new IllegalArgumentException("the player holds nothing");
        }
    }

    /// A Run's start: the player with `collection` at a person's starting allowance.
    public static Holdings start(AllowanceRules rules, CardCollection collection) {
        return new Holdings(rules, Map.of(Entrant.PLAYER.id(), new Holding(collection, rules.person())));
    }

    /// What the player holds.
    public Holding player() {
        return entrants.get(Entrant.PLAYER.id());
    }

    /// What `entrant` holds.
    ///
    /// @throws IllegalArgumentException when it has entered no Cup of the Run
    public Holding of(Entrant entrant) {
        var found = entrants.get(entrant.id());
        if (found == null) {
            throw new IllegalArgumentException(entrant.id() + " holds nothing in this Run");
        }
        return found;
    }

    /// The Holdings with `characters` entering a Cup: each that holds nothing yet joins with the Collection
    /// `collections` gives it and its Tier's starting allowance.
    public Holdings entered(List<CharacterProfile> characters, Function<CharacterProfile, CardCollection> collections) {
        var next = new LinkedHashMap<>(entrants);
        for (var character : characters) {
            next.computeIfAbsent(character.id(), _ -> new Holding(collections.apply(character),
                    rules.start(character.tier(), player().allowance())));
        }
        return new Holdings(rules, next);
    }

    /// `entrant`'s allowance with what it has gained in `bracket` so far.
    public int allowance(Entrant entrant, Bracket bracket) {
        return rules.grown(of(entrant).allowance(), won(entrant, bracket), cupWon(entrant, bracket));
    }

    /// The Holdings once the Cup of `bracket` is over: each of its entrants' allowance grown by its Series won,
    /// and the winner's by the Cup.
    ///
    /// @throws IllegalStateException when the Cup is not over
    public Holdings afterCup(Bracket bracket) {
        if (!bracket.over()) {
            throw new IllegalStateException("the Cup is not over");
        }
        var next = new LinkedHashMap<>(entrants);
        for (var entrant : bracket.seeded()) {
            var holding = of(entrant);
            next.put(entrant.id(), new Holding(holding.collection(), allowance(entrant, bracket)));
        }
        return new Holdings(rules, next);
    }

    private static int won(Entrant entrant, Bracket bracket) {
        return (int) bracket.played().stream()
                .filter(done -> done.fixture().entrant(done.outcome().winner()).equals(entrant)).count();
    }

    private static boolean cupWon(Entrant entrant, Bracket bracket) {
        return bracket.over() && bracket.standings().getFirst().equals(entrant);
    }
}
