package io.github.digitalsmile.tavern.app.match.input;

import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.match.input.ClickMeaning.Clear;
import io.github.digitalsmile.tavern.app.match.input.ClickMeaning.Nothing;
import io.github.digitalsmile.tavern.app.match.input.ClickMeaning.Select;
import io.github.digitalsmile.tavern.app.match.input.ClickMeaning.Submit;
import io.github.digitalsmile.tavern.app.match.input.Target.Elsewhere;
import io.github.digitalsmile.tavern.app.match.input.Target.OnCard;
import io.github.digitalsmile.tavern.app.match.input.Target.OnLane;
import io.github.digitalsmile.tavern.app.match.view.MatchProjection;
import io.github.digitalsmile.tavern.host.view.Question;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/// Turns clicks on the board into the human's actions (ADR 0043). Pure: it reads the state and the
/// legal actions and answers with an [ClickMeaning]; it never applies anything.
///
/// - Mulligan: a hand card that may be swapped is swapped.
/// - A target question: an option on the table is chosen. Options off the table (cards in a deck
///   or graveyard, Create offers, yes/no) are answered on the card picker (ADR 0057, ADR 0125).
/// - A row question: a click on the row, its free surface or a card on it, chooses it ([#rows]
///   marks the rows that can be chosen; ADR 0125).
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
    public static ClickMeaning click(Snapshot state, int viewer, List<Action> legal, OptionalInt selected, Target target) {
        if (legal.isEmpty() || state.activePlayer() != viewer) {
            return new Nothing(MatchMsg.NOT_YOUR_MOVE);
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
    public static Set<Integer> marks(Snapshot state, int viewer, List<Action> legal, OptionalInt selected) {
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

    private static ClickMeaning mulligan(List<Action> legal, Target target) {
        if (target instanceof OnCard(int key) && legal.contains(new Mulligan(key))) {
            return new Submit(new Mulligan(key));
        }
        return new Nothing(MatchMsg.PICK_A_CARD_TO_SWAP);
    }

    private static ClickMeaning choose(Snapshot state, int viewer, List<Action> legal, Target target) {
        var choice = state.pendingChoice().orElseThrow();
        switch (target) {
            case OnCard(int key) when choice.kind() == ChoiceKind.TARGET && legal.contains(choice(key)) -> {
                return new Submit(choice(key));
            }
            default -> {
            }
        }
        if (choice.kind() == ChoiceKind.ROW) {
            var lane = switch (target) {
                case OnLane(var on, int _) -> Optional.of(on);
                case OnCard(int key) when state.has(key) && state.zoneOf(key).isRow() ->
                        MatchProjection.lane(state.zoneOf(key), state.sideOf(key), viewer);
                default -> Optional.<Lane>empty();
            };
            var answer = lane.map(found -> choice(rowOption(choice, found, viewer)));
            if (answer.isPresent() && legal.contains(answer.get())) {
                return new Submit(answer.get());
            }
        }
        return new Nothing(MatchMsg.CHOOSE_MARKED);
    }

    /// The rows whose click answers the pending row question now (ADR 0125); none without one.
    public static Set<Lane> rows(Snapshot state, int viewer, List<Action> legal) {
        var rows = EnumSet.noneOf(Lane.class);
        if (legal.isEmpty() || state.activePlayer() != viewer) {
            return rows;
        }
        var choice = state.pendingChoice().filter(found -> found.kind() == ChoiceKind.ROW);
        if (choice.isEmpty()) {
            return rows;
        }
        for (var lane : Lane.values()) {
            if (lane.isRow() && legal.contains(choice(rowOption(choice.get(), lane, viewer)))) {
                rows.add(lane);
            }
        }
        return rows;
    }

    /// The option of row question `choice` that `lane` stands for: the row's ordinal when the card
    /// itself is placed (the rules pick the side), else the side's row ([RowRef#code]).
    private static int rowOption(Question choice, Lane lane, int viewer) {
        var place = MatchProjection.place(lane, viewer);
        var row = place.zone().row().orElseThrow();
        return choice.placement() ? row.ordinal() : new RowRef(place.side(), row).code();
    }

    private static ClickMeaning turn(Snapshot state, int viewer, List<Action> legal, OptionalInt selected, Target target) {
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
            case OnCard _ -> new Nothing(MatchMsg.CARD_HAS_NOTHING_TO_DO);
            case OnLane _, Elsewhere _ -> new Nothing(MatchMsg.PICK_UP_FIRST);
        };
    }

    private static ClickMeaning pickUp(List<Action> legal, int key) {
        boolean playable = legal.stream().anyMatch(action -> switch (action) {
            case PlayCard(int id, Row _, int _) -> id == key;
            case PlaySpecial(int id) -> id == key;
            default -> false;
        });
        return playable ? new Select(key) : new Nothing(MatchMsg.CANNOT_PLAY_NOW);
    }

    /// The legal play of `card` onto the row of `zone` nearest to `index`.
    private static ClickMeaning play(List<Action> legal, int card, Zone zone, int index) {
        var row = zone.row();
        if (row.isEmpty()) {
            return new Nothing(MatchMsg.DROP_ON_A_ROW);
        }
        return legal.stream()
                .filter(action -> action instanceof PlayCard(int id, Row r, int _) && id == card && r == row.get())
                .map(PlayCard.class::cast)
                .min(Comparator.comparingInt(play -> Math.abs(play.index() - index)))
                .<ClickMeaning>map(Submit::new)
                .orElseGet(() -> new Nothing(MatchMsg.NOT_THAT_ROW));
    }

    private static Choose choice(int option) {
        return new Choose(List.of(option));
    }

    /// Whether an option is an instance the human can click: on a row, or in their own hand.
    private static boolean onTable(Snapshot state, int viewer, int option) {
        return state.has(option)
                && (state.zoneOf(option).isRow() || (state.zoneOf(option) == Zone.HAND && state.sideOf(option) == viewer));
    }
}
