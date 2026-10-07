package io.github.digitalsmile.gwent.ai.character.rule;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.action.Action.UseLeader;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.List;
import java.util.OptionalInt;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;

import static io.github.digitalsmile.gwent.rules.state.GameState.opponent;

/// What the rules ask of a position and its actions.
final class Plays {

    private static final List<Zone> PUBLIC = List.of(Zone.MELEE, Zone.RANGED, Zone.GRAVEYARD, Zone.BANISHED);

    private Plays() {
    }

    /// The hand card an action plays: a unit or a special card.
    static OptionalInt card(Action action) {
        return switch (action) {
            case PlayCard(int id, var _, int _) -> OptionalInt.of(id);
            case PlaySpecial(int id) -> OptionalInt.of(id);
            default -> OptionalInt.empty();
        };
    }

    /// `legal` without the card plays whose card `test` holds for; other actions stay.
    static List<Action> withoutCards(List<Action> legal, IntPredicate test) {
        return legal.stream().filter(action -> card(action).stream().noneMatch(test)).toList();
    }

    /// `legal` without the card plays whose card `test` holds for, unless that leaves no card play.
    static List<Action> withoutCardsIfAnyLeft(List<Action> legal, IntPredicate test) {
        var kept = withoutCards(legal, test);
        return kept.stream().anyMatch(action -> card(action).isPresent()) ? kept : legal;
    }

    /// `legal` without the actions `test` holds for.
    static List<Action> without(List<Action> legal, Predicate<Action> test) {
        return legal.stream().filter(test.negate()).toList();
    }

    /// [Pass] alone when it is legal, else `legal`.
    static List<Action> passOnly(List<Action> legal) {
        return legal.contains(new Pass()) ? List.of(new Pass()) : legal;
    }

    static boolean isPass(Action action) {
        return action instanceof Pass;
    }

    static boolean isLeader(Action action) {
        return action instanceof UseLeader;
    }

    /// The largest of `value` over the hand cards `legal` can play, if it plays any.
    static OptionalInt best(List<Action> legal, IntUnaryOperator value) {
        return legal.stream().map(Plays::card).filter(OptionalInt::isPresent).mapToInt(OptionalInt::getAsInt)
                .map(value).max();
    }

    /// A gold card a player chose for the deck: the stratagem, gold as it is, is not one.
    static boolean isGold(GameState state, int id) {
        var def = state.def(id);
        return def.color() == CardColor.GOLD && def.type() != CardType.STRATAGEM;
    }

    /// `me`'s score minus the opponent's.
    static int margin(GameState state, int me) {
        return state.score(me) - state.score(opponent(me));
    }

    static int hand(GameState state, int side) {
        return state.zoneSize(side, Zone.HAND);
    }

    /// Whether a gold card of `owner`'s is on the board, in a graveyard or banished, on either side.
    static boolean goldShown(GameState state, int owner) {
        for (int side = 0; side < 2; side++) {
            for (var zone : PUBLIC) {
                for (int id : state.cards(side, zone)) {
                    if (state.owner(id) == owner && isGold(state, id)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /// Whether a gold unit of `me`'s stands on `me`'s rows.
    static boolean goldOnBoard(GameState state, int me) {
        for (var zone : List.of(Zone.MELEE, Zone.RANGED)) {
            for (int id : state.cards(me, zone)) {
                if (state.owner(id) == me && isGold(state, id)) {
                    return true;
                }
            }
        }
        return false;
    }
}
