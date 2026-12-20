package io.github.digitalsmile.tavern.rules.resolution;

import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.List;
import java.util.Objects;

/// An effect waiting for player input (plan section 4.1). While a choice is pending, the only
/// legal actions are `Choose` by `player`, one per option. `kind` says what the options are:
/// instance ids, row ordinals or card ids.
///
/// The continuation is plain data: the engine hands the selection back to the card script of
/// instance `source` together with `step`, the script's own label for which question this
/// was. A state with a pending choice therefore stays copyable and hashable.
///
/// @param player  player who must choose
/// @param options selectable values, usually instance ids, in a deterministic order
/// @param source  instance whose script asked (a unit, special card, artifact or leader ability)
/// @param step    the script's label for the question, passed back with the answer
/// @param zone       where the source was when its ability started (the script's "this row")
/// @param turnPlayer whose turn it is; the active player again once the choice is answered and
///                   everything queued has resolved (a Deathwish may ask the other player)
/// @param remaining  picks left including this one ("damage 3 enemy units" starts at 3)
/// @param picked     options taken by earlier picks of the same question, excluded from `options`
/// @param kind       what the options are
/// @param memo       a value the script attached to the question (the first answer of a two-step
///                   choice, an amount), [#NO_MEMO] for none; its option list and answer see it
public record PendingChoice(int player, List<Integer> options, int source, int step, Zone zone, int turnPlayer,
                            int remaining, List<Integer> picked, ChoiceKind kind, int memo) {

    /// `memo` of a question without one.
    public static final int NO_MEMO = -1;

    /// The option of an optional target question that picks nothing and ends it ("you may").
    public static final int DECLINE = -1;

    /// Step of the engine's own placement question: `source` is a unit being played from the deck,
    /// the options are `Row` ordinals.
    public static final int PLACE_ROW = -1;

    /// Whether this is the engine's row question for a unit played from outside the hand (options
    /// are `Row` ordinals). A script's row question has kind `ROW` too, with [RowRef] codes.
    public boolean placement() {
        return kind == ChoiceKind.ROW && step == PLACE_ROW;
    }

    /// A single pick of a target.
    public PendingChoice(int player, List<Integer> options, int source, int step, Zone zone, int turnPlayer) {
        this(player, options, source, step, zone, turnPlayer, 1, List.of(), ChoiceKind.TARGET, NO_MEMO);
    }

    /// A target question with `remaining` picks.
    public PendingChoice(int player, List<Integer> options, int source, int step, Zone zone, int turnPlayer,
                         int remaining, List<Integer> picked) {
        this(player, options, source, step, zone, turnPlayer, remaining, picked, ChoiceKind.TARGET, NO_MEMO);
    }

    /// A question of `kind` without a memo.
    public PendingChoice(int player, List<Integer> options, int source, int step, Zone zone, int turnPlayer,
                         int remaining, List<Integer> picked, ChoiceKind kind) {
        this(player, options, source, step, zone, turnPlayer, remaining, picked, kind, NO_MEMO);
    }

    public PendingChoice {
        Objects.requireNonNull(zone, "zone");
        Objects.requireNonNull(kind, "kind");
        picked = List.copyOf(picked);
        options = List.copyOf(options);
        if (options.isEmpty()) {
            throw new IllegalArgumentException("a choice needs at least one option");
        }
    }
}
