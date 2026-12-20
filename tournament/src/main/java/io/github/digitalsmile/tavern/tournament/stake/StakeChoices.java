package io.github.digitalsmile.tavern.tournament.stake;

import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.build.CharacterDecks;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.series.Lineup;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.ToDoubleFunction;

/// Who may stake what (game-flow 4.3, ADR 0185).
///
/// - An entrant stakes "one Unbound card of that band from its Lineup": the cards it may stake are its Unbound
///   cards that one of its Lineup's decks holds ([#offered]).
/// - It covers a band with one such card of it, or two of the band below (trade up). The Stake band is the
///   highest both cover ([#bands]).
/// - A Character stakes "a card it earlier won from this opponent, then its highest-rated card of the band", and
///   trades up with its two highest-rated of the band below when it has no card of the band ([#character]).
/// - It pays into a Pot the card of the band it values least, or the two it values least of the band below
///   ([#pot]), out of all its Unbound cards: the Pot is paid at registration, before any Lineup.
///
/// A card's band is its printed provisions'. Ties go to the lower card id.
///
/// @param decks how Characters value cards
public record StakeChoices(CharacterDecks decks) {

    public StakeChoices {
        Objects.requireNonNull(decks, "decks");
    }

    /// The cards `collection`'s owner may stake with `lineup`: its Unbound cards a deck of the Lineup holds, by
    /// card id, as many copies as it holds Unbound and a deck holds.
    public CardStock offered(CardCollection collection, Lineup lineup) {
        var copies = new TreeMap<Integer, Integer>();
        for (var deck : lineup.decks()) {
            CardStock.of(deck.list()).copies().forEach((card, count) -> {
                int unbound = collection.unbound().of(card);
                if (unbound > 0) {
                    copies.merge(card, Math.min(unbound, count), Math::max);
                }
            });
        }
        return new CardStock(copies);
    }

    /// Whether `offered` covers `band`: a card of it, or two of the band below.
    public boolean covers(CardStock offered, Band band) {
        return count(offered, band) >= 1 || band.below().map(below -> count(offered, below) >= 2).orElse(false);
    }

    /// The bands both `a` and `b` cover, the highest first; empty when they share none.
    public List<Band> bands(CardStock a, CardStock b) {
        var bands = new ArrayList<>(Arrays.stream(Band.values()).filter(band -> covers(a, band) && covers(b, band))
                .toList());
        bands.sort(Comparator.reverseOrder());
        return List.copyOf(bands);
    }

    /// Whether `stake` is a Stake of `band` out of `offered`: one card of it, or two of the band below.
    public boolean valid(Stake stake, Band band, CardStock offered) {
        var wanted = CardStock.EMPTY.plus(stake.cards());
        for (var entry : wanted.copies().entrySet()) {
            if (entry.getValue() > offered.of(entry.getKey())) {
                return false;
            }
        }
        var expected = stake.tradedUp() ? band.below() : Optional.of(band);
        return expected.isPresent() && stake.cards().stream().allMatch(card -> bandOf(card).equals(expected));
    }

    /// The Stake `character` puts on a Series of `band` out of `offered`: a card of the band it won from this
    /// opponent (`won`, by card id), its highest-rated, else its two highest-rated of the band below; empty when
    /// it covers no such Stake.
    public Optional<Stake> character(CharacterProfile character, Band band, CardStock offered,
                                     Map<Integer, Integer> won) {
        var value = decks.value(character);
        var best = byValue(value).reversed().thenComparingInt(CardDef::id);
        var ofBand = cards(offered, band).stream().sorted(best).toList();
        var revenge = ofBand.stream().filter(card -> won.getOrDefault(card.id(), 0) > 0).findFirst();
        if (revenge.isPresent()) {
            return Optional.of(Stake.of(revenge.get().id()));
        }
        if (!ofBand.isEmpty()) {
            return Optional.of(Stake.of(ofBand.getFirst().id()));
        }
        return two(offered, band, best);
    }

    /// The cards `character` pays into a Pot of `band` out of its Unbound cards `unbound`: the card of the band
    /// it values least, else the two it values least of the band below; empty when it cannot pay.
    public Optional<Stake> pot(CharacterProfile character, Band band, CardStock unbound) {
        var least = byValue(decks.value(character)).thenComparingInt(CardDef::id);
        return cards(unbound, band).stream().min(least).map(card -> Stake.of(card.id()))
                .or(() -> two(unbound, band, least));
    }

    /// The Stake a person is offered first out of `offered` for `band`: the cheapest card of the band, else the
    /// two cheapest of the band below; empty when there is none.
    public Optional<Stake> cheapest(Band band, CardStock offered) {
        var cheap = Comparator.comparingInt(CardDef::provision).thenComparingInt(CardDef::id);
        return cards(offered, band).stream().min(cheap).map(card -> Stake.of(card.id()))
                .or(() -> two(offered, band, cheap));
    }

    /// The Stakes a person may choose among for `band` out of `offered` (ADR 0186): each card of the band, the
    /// cheapest first; when there is none, the two cheapest of the band below.
    public List<Stake> options(Band band, CardStock offered) {
        var cheap = Comparator.comparingInt(CardDef::provision).thenComparingInt(CardDef::id);
        var single = cards(offered, band).stream().sorted(cheap).map(card -> Stake.of(card.id())).toList();
        return single.isEmpty() ? two(offered, band, cheap).map(List::of).orElse(List.of()) : single;
    }

    /// The band of the card `id`.
    public Optional<Band> bandOf(int id) {
        return decks.catalog().find(id).flatMap(card -> Band.of(card.provision()));
    }

    private Optional<Stake> two(CardStock offered, Band band, Comparator<CardDef> order) {
        var below = band.below();
        if (below.isEmpty()) {
            return Optional.empty();
        }
        var copies = new ArrayList<CardDef>();
        for (var card : cards(offered, below.get())) {
            for (int copy = 0; copy < offered.of(card.id()); copy++) {
                copies.add(card);
            }
        }
        copies.sort(order);
        return copies.size() < 2 ? Optional.empty() : Optional.of(Stake.tradeUp(copies.get(0).id(), copies.get(1).id()));
    }

    private List<CardDef> cards(CardStock offered, Band band) {
        return offered.copies().keySet().stream().map(id -> decks.catalog().find(id)).flatMap(Optional::stream)
                .filter(card -> Band.of(card.provision()).equals(Optional.of(band))).toList();
    }

    private int count(CardStock offered, Band band) {
        return cards(offered, band).stream().mapToInt(card -> offered.of(card.id())).sum();
    }

    private static Comparator<CardDef> byValue(ToDoubleFunction<CardDef> value) {
        return Comparator.comparingDouble(value);
    }
}
