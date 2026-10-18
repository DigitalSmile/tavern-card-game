package io.github.digitalsmile.gwent.app.demo;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.render.anim.CardPose;
import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.card.CardMesh;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.scene.Placement;
import io.github.digitalsmile.gwent.render.scene.SceneCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;

/// The demo board of `SpikeA` (ADR 0038), mid-match: the player's deck on the near rows and in hand,
/// the opponent's on the far rows, its hand face down. No match is played: the demo is about drawing
/// and input, and the cards are real so the overlay has real names to show.
///
/// @param cards  the scene's cards, in draw order
/// @param labels what the overlay says about each, by key
public record DemoBoard(List<SceneCard> cards, Map<Integer, CardLabel> labels) {

    /// Units on the player's melee and ranged rows, cards in hand; units on the opponent's rows, and
    /// cards in its hand.
    static final int PLAYER_MELEE = 4;
    static final int PLAYER_RANGED = 3;
    static final int PLAYER_HAND = 8;
    static final int OPPONENT_MELEE = 5;
    static final int OPPONENT_RANGED = 2;
    static final int OPPONENT_HAND = 7;

    public DemoBoard {
        cards = List.copyOf(cards);
        labels = Map.copyOf(labels);
    }

    public Optional<CardLabel> label(int key) {
        return Optional.ofNullable(labels.get(key));
    }

    /// The two starter decks (ADR 0013): Northern Realms for the player, Nilfgaard for the opponent.
    public static DemoBoard starter(CardData data) {
        var player = StarterDecks.NORTHERN_REALMS.deck(data.pool()).cards();
        var opponent = StarterDecks.NILFGAARD.deck(data.pool()).cards();
        return of(player, opponent, data::name);
    }

    /// The board from the two decks' cards in list order, `names` naming each card id.
    ///
    /// @throws IllegalArgumentException when a deck has too few units or cards for its lanes
    public static DemoBoard of(List<CardDef> player, List<CardDef> opponent, IntFunction<String> names) {
        var builder = new Builder(names);
        var playerUnits = units(player, PLAYER_MELEE + PLAYER_RANGED);
        builder.add(playerUnits.subList(0, PLAYER_MELEE), Lane.PLAYER_MELEE);
        builder.add(playerUnits.subList(PLAYER_MELEE, playerUnits.size()), Lane.PLAYER_RANGED);
        builder.add(rest(player, playerUnits, PLAYER_HAND), Lane.PLAYER_HAND);
        var opponentUnits = units(opponent, OPPONENT_MELEE + OPPONENT_RANGED);
        builder.add(opponentUnits.subList(0, OPPONENT_MELEE), Lane.OPPONENT_MELEE);
        builder.add(opponentUnits.subList(OPPONENT_MELEE, opponentUnits.size()), Lane.OPPONENT_RANGED);
        builder.add(rest(opponent, opponentUnits, OPPONENT_HAND), Lane.OPPONENT_HAND);
        return builder.build();
    }

    /// This board with `count` more of the player's cards floating in a grid over the surface, for
    /// measuring how the instanced draw scales (`--stress`). They take part in hover and picking like
    /// any other card.
    public DemoBoard withStress(int count) {
        if (count <= 0) {
            return this;
        }
        var all = new ArrayList<>(cards);
        var allLabels = new LinkedHashMap<>(labels);
        var sources = cards.stream().map(card -> labels.get(card.key())).toList();
        var columns = (int) Math.ceil(Math.sqrt(count * 1.6));
        var rows = (int) Math.ceil(count / (double) columns);
        var scale = Math.min(2 * BoardLayout.HALF_WIDTH / (columns * CardMesh.WIDTH * 1.1f),
                2 * BoardLayout.HALF_DEPTH / (rows * CardMesh.HEIGHT * 1.1f));
        for (var i = 0; i < count; i++) {
            var key = cards.size() + i;
            var source = sources.get(i % sources.size());
            var x = (i % columns - (columns - 1) / 2f) * CardMesh.WIDTH * 1.1f * scale;
            var z = (i / columns - (rows - 1) / 2f) * CardMesh.HEIGHT * 1.1f * scale;
            var pose = new CardPose(new Vec3(x, 0.6f, z), -Math.PI / 2, scale);
            all.add(new SceneCard(key, Placement.at(pose), FactionTints.look(source.def(), key)));
            allLabels.put(key, new CardLabel(key, source.name(), source.def()));
        }
        return new DemoBoard(all, allLabels);
    }

    private static List<CardDef> units(List<CardDef> deck, int count) {
        var units = deck.stream().filter(def -> def.type() == CardType.UNIT).limit(count).toList();
        if (units.size() < count) {
            throw new IllegalArgumentException("the deck has " + units.size() + " units, the board needs " + count);
        }
        return units;
    }

    /// The last `count` cards of `deck` not already on a row, in list order; a card taken twice
    /// counts twice. A deck list ends with its singles, the gold cards, so the hand shows both frames.
    private static List<CardDef> rest(List<CardDef> deck, List<CardDef> placed, int count) {
        var remaining = new ArrayList<>(deck);
        placed.forEach(remaining::remove);
        if (remaining.size() < count) {
            throw new IllegalArgumentException("the deck has " + remaining.size() + " cards left, the hand needs " + count);
        }
        return remaining.subList(remaining.size() - count, remaining.size());
    }

    private static final class Builder {

        private final IntFunction<String> names;
        private final List<SceneCard> cards = new ArrayList<>();
        private final Map<Integer, CardLabel> labels = new LinkedHashMap<>();

        Builder(IntFunction<String> names) {
            this.names = names;
        }

        void add(List<CardDef> defs, Lane lane) {
            for (var def : defs) {
                var key = cards.size();
                cards.add(new SceneCard(key, Placement.in(lane), FactionTints.look(def, def.id() + key)));
                labels.put(key, new CardLabel(key, names.apply(def.id()), def));
            }
        }

        DemoBoard build() {
            return new DemoBoard(cards, labels);
        }
    }
}
