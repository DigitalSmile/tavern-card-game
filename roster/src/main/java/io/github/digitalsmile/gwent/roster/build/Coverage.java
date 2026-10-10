package io.github.digitalsmile.gwent.roster.build;

import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

/// Game-flow 4.3's coverage rule (ADR 0183): "every scripted, ownable card is in the Starter pool or in the
/// starting pool of at least one Character. The T5 Character holds every card as a backstop." A Predefined
/// deck's cards are Bound, so they do not count: nobody can win them.
public final class Coverage {

    private Coverage() {
    }

    /// The scripted, ownable cards of `collectible` that neither `starter` nor any of `characters`' Unbound pools
    /// holds, by id.
    public static List<CardDef> uncovered(Collection<CardDef> collectible, StarterPool starter,
                                          Collection<CharacterProfile> characters, CharacterDecks decks) {
        var covered = new HashSet<Integer>();
        starter.cards().forEach(card -> covered.add(card.id()));
        for (var character : characters) {
            decks.pool(character, collectible).forEach(card -> covered.add(card.id()));
        }
        return collectible.stream().filter(card -> card.implemented() && card.type() != CardType.LEADER_ABILITY
                        && card.type() != CardType.STRATAGEM && !covered.contains(card.id()))
                .sorted(Comparator.comparingInt(CardDef::id)).toList();
    }
}
