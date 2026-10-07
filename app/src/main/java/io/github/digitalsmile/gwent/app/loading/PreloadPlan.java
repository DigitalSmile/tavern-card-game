package io.github.digitalsmile.gwent.app.loading;

import io.github.digitalsmile.gwent.app.card.CardLooks;
import io.github.digitalsmile.gwent.app.card.face.FaceKey;
import io.github.digitalsmile.gwent.app.card.face.PortraitMarks;
import io.github.digitalsmile.gwent.app.home.HomeController;
import io.github.digitalsmile.gwent.cards.starter.StarterDeck;
import io.github.digitalsmile.gwent.render.card.CardLook;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.replay.DeckList;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.stream.Stream;

/// What the game makes before the main menu shows (ADR 0092): the faces a match of the decks on the
/// menu draws, and the portraits of the cards the menus show first, so that neither appears card by
/// card later.
///
/// @param faces     the face keys, the soonest needed first: the number sheets, the backs, the cards
/// @param portraits the portraits, by card and with its printed numbers, as the menus ask for them
public record PreloadPlan(List<Long> faces, List<Portrait> portraits) {

    /// Nothing to make: the simple card style, or no art.
    public static final PreloadPlan NOTHING = new PreloadPlan(List.of(), List.of());
    /// How many portraits are made ahead: within the face cache's keeping (`FaceCache.PORTRAITS`).
    static final int MAX_PORTRAITS = 96;

    /// One portrait made ahead.
    public record Portrait(int cardId, PortraitMarks marks) {
        public Portrait {
            Objects.requireNonNull(marks, "marks");
        }
    }

    public PreloadPlan {
        faces = List.copyOf(faces);
        portraits = List.copyOf(portraits);
    }

    /// How many things it makes.
    public int size() {
        return faces.size() + portraits.size();
    }

    /// The plan for `decks` and the cards `owned`.
    ///
    /// @param decks the decks a match from the menu plays: the selected one and its opponent, or the
    ///              starters to choose from
    /// @param owned the collection's cards, whose portraits the deck builder and the collection show
    /// @param defs  the cards by id
    /// @param looks how a match draws them (the card style, the premium cards)
    /// @param marks a card's printed numbers on its portrait
    public static PreloadPlan of(List<DeckList> decks, Collection<Integer> owned, IntFunction<Optional<CardDef>> defs,
                                 CardLooks looks, Function<CardDef, PortraitMarks> marks) {
        var faces = new LinkedHashSet<Long>();
        Stream.of(FaceKey.powerDigits(), FaceKey.armorDigits(), FaceKey.armorIcon(), FaceKey.scoreDigits())
                .forEach(key -> faces.add(key.code()));
        var cards = new LinkedHashSet<CardDef>();
        for (var deck : decks) {
            defs.apply(deck.leaderId()).ifPresent(leader -> faces.add(looks.back(leader.faction()).back()));
            Stream.concat(Stream.of(deck.leaderId(), deck.stratagemId()), deck.cardIds().stream())
                    .map(defs::apply).flatMap(Optional::stream).forEach(cards::add);
        }
        cards.forEach(def -> faces.add(looks.look(def, 0).face()));
        faces.remove(CardLook.NO_FACE);
        var portraits = new ArrayList<Portrait>();
        var portrayed = new LinkedHashSet<Integer>();
        Stream.concat(cards.stream().map(CardDef::id), owned.stream()).forEach(portrayed::add);
        for (int id : portrayed) {
            if (portraits.size() == MAX_PORTRAITS) {
                break;
            }
            defs.apply(id).ifPresent(def -> portraits.add(new Portrait(id, marks.apply(def))));
        }
        return new PreloadPlan(List.copyOf(faces), portraits);
    }

    /// The plan for the main menu `home` opens on: the decks its Play would start (both starters on a
    /// first run), and the profile's collection.
    public static PreloadPlan forMenu(HomeController home, IntFunction<Optional<CardDef>> defs, CardLooks looks,
                                      Function<CardDef, PortraitMarks> marks) {
        home.open();
        // No profile yet (a first run, or one that cannot be read): the starters to choose from.
        var decks = home.profile().flatMap(_ -> home.play())
                .map(play -> List.of(DeckList.of(play.human()), DeckList.of(play.opponent())))
                .orElseGet(() -> home.starters().stream().map(StarterDeck::list).toList());
        Set<Integer> owned = home.profile().map(profile -> profile.collection().copies().keySet()).orElse(Set.of());
        return of(decks, owned, defs, looks, marks);
    }
}
