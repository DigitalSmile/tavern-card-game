package io.github.digitalsmile.gwent.app.match.input;

import io.github.digitalsmile.gwent.app.match.view.MatchProjection;
import io.github.digitalsmile.gwent.app.match.input.Intent.Clear;
import io.github.digitalsmile.gwent.app.match.input.Intent.Nothing;
import io.github.digitalsmile.gwent.app.match.input.Intent.Select;
import io.github.digitalsmile.gwent.app.match.input.Intent.Submit;
import io.github.digitalsmile.gwent.app.match.input.Target.Elsewhere;
import io.github.digitalsmile.gwent.app.match.input.Target.OnCard;
import io.github.digitalsmile.gwent.app.match.input.Target.OnLane;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.Mulligan;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.action.Action.UseLeader;
import io.github.digitalsmile.gwent.rules.action.Action.UseOrder;
import io.github.digitalsmile.gwent.rules.resolution.ChoiceKind;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

/// Turns clicks on the board into the human's actions (ADR 0043). Pure: it reads the state and the
/// legal actions and answers with an [Intent]; it never applies anything.
///
/// - Mulligan: a hand card that may be swapped is swapped.
/// - A target question: an option on the table is chosen. Options off the table (cards in a deck
///   or graveyard, rows, Create offers, yes/no) are answered from the HUD's choice panel.
/// - A turn: a playable hand card is picked up; a click on a row (its free surface or a card on
///   it) plays a picked-up unit there, at the nearest legal slot; a picked-up special is played by
///   clicking it again or the board; a card whose Order can be used is used, and so is the leader
///   ability when the human's leader card is clicked (ADR 0046). A click elsewhere puts the card
///   back.
///
/// The side a unit lands on is the rules' (a Spying unit goes to the opponent); a click on either
/// side's row of the same kind plays it there.
public final class BoardInput {

    private BoardInput() {
    }

    /// What a click on `target` means, with `selected` picked up.
    public static Intent click(GameState state, int viewer, List<Action> legal, OptionalInt selected, Target target) {
        if (legal.isEmpty() || state.activePlayer() != viewer) {
            return new Nothing("it is not your move");
        }
        if (state.phase() == Phase.MULLIGAN) {
            return mulligan(legal, target);
        }
        if (state.pendingChoice().isPresent()) {
            return choose(state, viewer, legal, target);
        }
        return turn(state, viewer, legal, selected, target);
    }

    /// The cards to mark: what a click on the table can act on now.
    public static Set<Integer> marks(GameState state, int viewer, List<Action> legal, OptionalInt selected) {
        var marks = new HashSet<Integer>();
        if (legal.isEmpty() || state.activePlayer() != viewer) {
            return marks;
        }
        if (state.pendingChoice().isPresent()) {
            if (state.pendingChoice().get().kind() == ChoiceKind.TARGET) {
                for (var action : legal) {
                    if (action instanceof Choose(var selection) && onTable(state, viewer, selection.getFirst())) {
                        marks.add(selection.getFirst());
                    }
                }
            }
            return marks;
        }
        for (var action : legal) {
            switch (action) {
                case Mulligan(int id) -> marks.add(id);
                case PlayCard(int id, Row _, int _) when selected.isEmpty() -> marks.add(id);
                case PlaySpecial(int id) when selected.isEmpty() -> marks.add(id);
                case UseOrder(int id) when selected.isEmpty() -> marks.add(id);
                case UseLeader() when selected.isEmpty() && state.leaderInstance(viewer) >= 0 ->
                        marks.add(state.leaderInstance(viewer));
                default -> {
                }
            }
        }
        return marks;
    }

    private static Intent mulligan(List<Action> legal, Target target) {
        if (target instanceof OnCard(int key) && legal.contains(new Mulligan(key))) {
            return new Submit(new Mulligan(key));
        }
        return new Nothing("pick a hand card to swap, or press Done");
    }

    private static Intent choose(GameState state, int viewer, List<Action> legal, Target target) {
        var choice = state.pendingChoice().orElseThrow();
        switch (target) {
            case OnCard(int key) when choice.kind() == ChoiceKind.TARGET && legal.contains(choice(key)) -> {
                return new Submit(choice(key));
            }
            case OnLane(var lane, int _) when choice.placement() -> {
                var row = MatchProjection.place(lane, viewer).zone().row().orElseThrow();
                if (legal.contains(choice(row.ordinal()))) {
                    return new Submit(choice(row.ordinal()));
                }
            }
            default -> {
            }
        }
        return new Nothing("choose one of the marked cards or from the panel");
    }

    private static Intent turn(GameState state, int viewer, List<Action> legal, OptionalInt selected, Target target) {
        if (selected.isPresent()) {
            int card = selected.getAsInt();
            if (legal.contains(new PlaySpecial(card))) {
                return switch (target) {
                    case OnCard(int key) when key != card && state.zoneOf(key) == Zone.HAND -> pickUp(legal, key);
                    default -> new Submit(new PlaySpecial(card));
                };
            }
            switch (target) {
                case OnLane(var lane, int index) -> {
                    return play(legal, card, MatchProjection.place(lane, viewer).zone(), index);
                }
                case OnCard(int key) when key == card -> {
                    return new Clear();
                }
                case OnCard(int key) when state.zoneOf(key).isRow() -> {
                    return play(legal, card, state.zoneOf(key), state.indexOf(key));
                }
                case OnCard(int key) when state.zoneOf(key) == Zone.HAND && state.sideOf(key) == viewer -> {
                    return pickUp(legal, key);
                }
                default -> {
                    return new Clear();
                }
            }
        }
        return switch (target) {
            case OnCard(int key) when legal.contains(new UseOrder(key)) -> new Submit(new UseOrder(key));
            case OnCard(int key) when key == state.leaderInstance(viewer) && legal.contains(new UseLeader()) ->
                    new Submit(new UseLeader());
            case OnCard(int key) when state.zoneOf(key) == Zone.HAND && state.sideOf(key) == viewer ->
                    pickUp(legal, key);
            case OnCard _ -> new Nothing("that card has nothing to do now");
            case OnLane _, Elsewhere _ -> new Nothing("pick up a card from your hand first");
        };
    }

    private static Intent pickUp(List<Action> legal, int key) {
        boolean playable = legal.stream().anyMatch(action -> switch (action) {
            case PlayCard(int id, Row _, int _) -> id == key;
            case PlaySpecial(int id) -> id == key;
            default -> false;
        });
        return playable ? new Select(key) : new Nothing("that card cannot be played now");
    }

    /// The legal play of `card` onto the row of `zone` nearest to `index`.
    private static Intent play(List<Action> legal, int card, Zone zone, int index) {
        var row = zone.row();
        if (row.isEmpty()) {
            return new Nothing("drop it on a row");
        }
        return legal.stream()
                .filter(action -> action instanceof PlayCard(int id, Row r, int _) && id == card && r == row.get())
                .map(PlayCard.class::cast)
                .min(Comparator.comparingInt(play -> Math.abs(play.index() - index)))
                .<Intent>map(Submit::new)
                .orElseGet(() -> new Nothing("it cannot go on that row"));
    }

    private static Choose choice(int option) {
        return new Choose(List.of(option));
    }

    /// Whether an option is an instance the human can click: on a row, or in their own hand.
    private static boolean onTable(GameState state, int viewer, int option) {
        return option >= 0 && option < state.instanceCount()
                && (state.zoneOf(option).isRow() || (state.zoneOf(option) == Zone.HAND && state.sideOf(option) == viewer));
    }
}
