package io.github.digitalsmile.tavern.tournament.collection;

import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.tournament.bracket.Bracket;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.stake.Transfer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Function;

/// The world a Modern Run holds (game-flow delta 4: "every Character's Collection, deck and Provision allowance
/// change during play"; ADR 0183): the allowance numbers, what each entrant met so far holds, by its id, and
/// every card that moved between them (ADR 0185). A Character joins when it first enters a Cup of the Run,
/// with its Collection and its Tier's allowance. A single-player Run's Holdings hold the player; a multiplayer
/// `run`'s hold its people by their places (ADR 0231).
///
/// Each Series won adds to its winner's allowance when it ends ([#afterSeries]), and a Cup won when the Cup is
/// over ([#afterCup]). Stakes and the Pot move Unbound cards ([#move]).
///
/// @param rules    the allowance numbers
/// @param entrants what each entrant holds, the people first
/// @param ledger   every card moved, the first first
public record Holdings(AllowanceRules rules, Map<String, Holding> entrants, List<Transfer> ledger) {

    public Holdings {
        Objects.requireNonNull(rules, "rules");
        entrants = Collections.unmodifiableMap(new LinkedHashMap<>(entrants));
        ledger = List.copyOf(ledger);
    }

    /// Holdings before any card moved.
    public Holdings(AllowanceRules rules, Map<String, Holding> entrants) {
        this(rules, entrants, List.of());
    }

    /// A Run's start: the player with `collection` at a person's starting allowance.
    public static Holdings start(AllowanceRules rules, CardCollection collection) {
        return new Holdings(rules, Map.of(Entrant.PLAYER.id(), new Holding(collection, rules.person())));
    }

    /// A multiplayer `run`'s start (ADR 0231): each person with their Collection, by their entrant id, at a
    /// person's starting allowance.
    public static Holdings people(AllowanceRules rules, Map<String, CardCollection> collections) {
        var entrants = new LinkedHashMap<String, Holding>();
        collections.forEach((id, collection) -> entrants.put(id, new Holding(collection, rules.person())));
        return new Holdings(rules, entrants);
    }

    /// What the player holds.
    ///
    /// @throws IllegalArgumentException in a multiplayer `run`, which has no player
    public Holding player() {
        return of(Entrant.PLAYER);
    }

    /// What `entrant` holds.
    ///
    /// @throws IllegalArgumentException when it has entered no Cup of the Run
    public Holding of(Entrant entrant) {
        return of(entrant.id());
    }

    /// What the entrant `id` holds.
    ///
    /// @throws IllegalArgumentException when it has entered no Cup of the Run
    public Holding of(String id) {
        var found = entrants.get(id);
        if (found == null) {
            throw new IllegalArgumentException(id + " holds nothing in this Run");
        }
        return found;
    }

    /// The Holdings with `characters` entering a Cup: each that holds nothing yet joins with the Collection
    /// `collections` gives it and its Tier's starting allowance, a T5 the player's.
    public Holdings entered(List<CharacterProfile> characters, Function<CharacterProfile, CardCollection> collections) {
        return entered(characters, collections, player().allowance());
    }

    /// Like [#entered(List, Function)], a T5 starting at `t5` (ADR 0231: a multiplayer `run` has no player, so
    /// its T5s start at a person's starting allowance).
    public Holdings entered(List<CharacterProfile> characters, Function<CharacterProfile, CardCollection> collections,
                            int t5) {
        var next = new LinkedHashMap<>(entrants);
        for (var character : characters) {
            next.computeIfAbsent(character.id(), _ -> new Holding(collections.apply(character),
                    rules.start(character.tier(), t5)));
        }
        return new Holdings(rules, next, ledger);
    }

    /// The Holdings with `entrant` holding `collection` instead: Conscripts taken (ADR 0185).
    public Holdings with(Entrant entrant, CardCollection collection) {
        var next = new LinkedHashMap<>(entrants);
        next.put(entrant.id(), new Holding(collection, of(entrant).allowance()));
        return new Holdings(rules, next, ledger);
    }

    /// The Holdings with `transfers` made: each card leaves its giver's Unbound cards and joins its taker's,
    /// the Pot holding none of them here.
    ///
    /// @throws IllegalArgumentException when a giver lacks an Unbound copy
    public Holdings move(List<Transfer> transfers) {
        var next = new LinkedHashMap<>(entrants);
        for (var transfer : transfers) {
            if (!transfer.from().equals(Transfer.POT)) {
                var giver = holding(next, transfer.from());
                var unbound = giver.collection().unbound();
                if (unbound.of(transfer.card()) == 0) {
                    throw new IllegalArgumentException(transfer.from() + " holds no Unbound " + transfer.card());
                }
                var copies = new TreeMap<>(unbound.copies());
                copies.merge(transfer.card(), -1, Integer::sum);
                copies.values().removeIf(count -> count == 0);
                next.put(transfer.from(), new Holding(new CardCollection(giver.collection().bound(),
                        new CardStock(copies)), giver.allowance()));
            }
            if (!transfer.to().equals(Transfer.POT)) {
                var taker = holding(next, transfer.to());
                next.put(transfer.to(), new Holding(new CardCollection(taker.collection().bound(),
                        taker.collection().unbound().plus(List.of(transfer.card()))), taker.allowance()));
            }
        }
        var moved = new ArrayList<>(ledger);
        moved.addAll(transfers);
        return new Holdings(rules, next, moved);
    }

    /// The Unbound cards `taker` holds that it won from `giver` (game-flow 4.3: a Character stakes "a card it
    /// earlier won from this opponent" first), by card id: as many copies as it took and still holds.
    public Map<Integer, Integer> wonFrom(String taker, String giver) {
        var won = new TreeMap<Integer, Integer>();
        for (var transfer : ledger) {
            if (transfer.from().equals(giver) && transfer.to().equals(taker)) {
                won.merge(transfer.card(), 1, Integer::sum);
            }
        }
        var unbound = of(taker).collection().unbound();
        won.replaceAll((card, count) -> Math.min(count, unbound.of(card)));
        won.values().removeIf(count -> count == 0);
        return won;
    }

    /// The Holdings once `winner` has won a Series: its allowance grows by a Series.
    public Holdings afterSeries(Entrant winner) {
        return grown(winner, 1, false);
    }

    /// The Holdings once the Cup of `bracket` is over: its winner's allowance grows by the Cup.
    ///
    /// @throws IllegalStateException when the Cup is not over
    public Holdings afterCup(Bracket bracket) {
        if (!bracket.over()) {
            throw new IllegalStateException("the Cup is not over");
        }
        return grown(bracket.standings().getFirst(), 0, true);
    }

    private Holdings grown(Entrant entrant, int series, boolean cup) {
        var holding = of(entrant);
        var next = new LinkedHashMap<>(entrants);
        next.put(entrant.id(), new Holding(holding.collection(), rules.grown(holding.allowance(), series, cup)));
        return new Holdings(rules, next, ledger);
    }

    private static Holding holding(Map<String, Holding> entrants, String id) {
        var found = entrants.get(id);
        if (found == null) {
            throw new IllegalArgumentException(id + " holds nothing in this Run");
        }
        return found;
    }
}
