package io.github.digitalsmile.tavern.rules.invariant;

import io.github.digitalsmile.tavern.rules.invariant.InvariantViolation.Kind;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Phase;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.ArrayList;
import java.util.List;

/// Checks the state invariants (plan section 10) at an action boundary, i.e. on a state
/// returned by `Engine.newMatch` or after `Engine.apply`. Used by the tests, the replay runner
/// and the `:sim` batch runner.
///
/// Invariants:
/// - every row holds at most `rowLimit` cards, every hand at most `handLimit`;
/// - every instance is in exactly one zone of one side, and its recorded location matches;
/// - cards off the board (and outside the command zone, where the leader keeps its charges)
///   carry no board data (statuses, order charges, cooldown, entered turn, timer, Vitality/Bleeding);
/// - a turn is only left half-ended (`endingTurn`) while a choice is pending;
/// - the resolution queue is empty unless a choice is pending;
/// - flow: a pending choice belongs to the active player; otherwise, during turns the active
///   player has not passed and holds cards (or has already played a card this turn); during the
///   mulligan the active player has not finished; a match result exists exactly when the match is over.
public final class InvariantChecker {

    private InvariantChecker() {
    }

    /// All violations, empty if the state is consistent.
    public static List<InvariantViolation> check(GameState state) {
        var violations = new ArrayList<InvariantViolation>();
        var rules = state.rules();
        int[] seen = new int[state.instanceCount()];
        for (int side = 0; side < GameState.PLAYERS; side++) {
            for (var zone : Zone.values()) {
                int size = state.zoneSize(side, zone);
                if (zone.isRow() && size > rules.rowLimit()) {
                    violations.add(new InvariantViolation(Kind.ROW_LIMIT,
                            "side " + side + " " + zone + " holds " + size + " > " + rules.rowLimit()));
                }
                if (zone == Zone.HAND && size > rules.handLimit()) {
                    violations.add(new InvariantViolation(Kind.HAND_LIMIT,
                            "side " + side + " hand holds " + size + " > " + rules.handLimit()));
                }
                for (int id : state.cards(side, zone)) {
                    if (id < 0 || id >= seen.length) {
                        violations.add(new InvariantViolation(Kind.ZONE_MEMBERSHIP,
                                "side " + side + " " + zone + " holds unknown instance " + id));
                        continue;
                    }
                    seen[id]++;
                    if (state.sideOf(id) != side || state.zoneOf(id) != zone) {
                        violations.add(new InvariantViolation(Kind.LOCATION_INDEX,
                                "instance " + id + " found in side " + side + " " + zone + " but recorded at side "
                                        + state.sideOf(id) + " " + state.zoneOf(id)));
                    }
                }
            }
        }
        for (int id = 0; id < seen.length; id++) {
            if (seen[id] != 1) {
                violations.add(new InvariantViolation(Kind.ZONE_MEMBERSHIP,
                        "instance " + id + " is in " + seen[id] + " zones"));
            }
            if (!state.zoneOf(id).isRow() && state.zoneOf(id) != Zone.COMMAND && state.hasBoardData(id)) {
                violations.add(new InvariantViolation(Kind.BOARD_DATA,
                        "instance " + id + " in " + state.zoneOf(id) + " carries board data"));
            }
        }
        if (!state.queue().isEmpty() && state.pendingChoice().isEmpty()) {
            violations.add(new InvariantViolation(Kind.QUEUE_NOT_EMPTY,
                    state.queue().size() + " effects queued at an action boundary"));
        }
        if (state.endingTurn() && state.pendingChoice().isEmpty()) {
            violations.add(new InvariantViolation(Kind.FLOW, "a turn is half-ended without a pending choice"));
        }
        checkFlow(state, violations);
        return List.copyOf(violations);
    }

    /// Throws if [#check] finds anything.
    ///
    /// @throws InvariantViolationException listing all violations
    public static void requireValid(GameState state) {
        var violations = check(state);
        if (!violations.isEmpty()) {
            throw new InvariantViolationException(violations);
        }
    }

    private static void checkFlow(GameState state, List<InvariantViolation> violations) {
        int active = state.activePlayer();
        var choice = state.pendingChoice();
        if (choice.isPresent()) {
            if (choice.get().player() != active || state.phase() != Phase.PLAYING) {
                violations.add(new InvariantViolation(Kind.FLOW, "choice of player " + choice.get().player()
                        + " pending while player " + active + " is active in phase " + state.phase()));
            }
            return;
        }
        switch (state.phase()) {
            case PLAYING -> {
                if (state.hasPassed(active)) {
                    violations.add(new InvariantViolation(Kind.FLOW, "active player " + active + " has passed"));
                }
                if (state.zoneSize(active, Zone.HAND) == 0 && !state.cardPlayed()) {
                    violations.add(new InvariantViolation(Kind.FLOW,
                            "active player " + active + " has an empty hand but was not auto-passed"));
                }
            }
            case MULLIGAN -> {
                if (state.mulliganDone(active)) {
                    violations.add(new InvariantViolation(Kind.FLOW,
                            "active player " + active + " already finished the mulligan"));
                }
            }
            case SETUP, MATCH_OVER -> {
            }
        }
        if ((state.phase() == Phase.MATCH_OVER) != state.result().isPresent()) {
            violations.add(new InvariantViolation(Kind.FLOW,
                    "phase " + state.phase() + " but result " + state.result()));
        }
    }
}
