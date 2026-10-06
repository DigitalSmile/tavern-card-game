package io.github.digitalsmile.gwent.app.match.present;

import io.github.digitalsmile.gwent.render.vfx.Flavor;

import java.util.Objects;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;

/// What the [Presenter] asks about a card instance while it picks the effects of an action's events
/// (ADR 0063, ADR 0064, ADR 0067).
///
/// @param flavor  the flavor its effects are drawn in
/// @param onBoard whether it is on a row before or after the action: a damage it deals flies from it
/// @param leader  whether it is a leader: its Order is the leader's ability
/// @param poisonDeath whether a second Poison destroys it in the action (ADR 0068): it dissolves in
///                    the poison flavor
record CardFacts(IntFunction<Flavor> flavor, IntPredicate onBoard, IntPredicate leader, IntPredicate poisonDeath) {

    /// Every card physical, none on the board, none a leader.
    static final CardFacts NONE = new CardFacts(_ -> Flavor.PHYSICAL, _ -> false);

    CardFacts {
        Objects.requireNonNull(flavor, "flavor");
        Objects.requireNonNull(onBoard, "onBoard");
        Objects.requireNonNull(leader, "leader");
        Objects.requireNonNull(poisonDeath, "poisonDeath");
    }

    /// Cards in `flavor`, on the board as `onBoard` says, leaders as `leader` says, none poisoned to
    /// death.
    CardFacts(IntFunction<Flavor> flavor, IntPredicate onBoard, IntPredicate leader) {
        this(flavor, onBoard, leader, _ -> false);
    }

    /// Cards in `flavor`, on the board as `onBoard` says, none a leader.
    CardFacts(IntFunction<Flavor> flavor, IntPredicate onBoard) {
        this(flavor, onBoard, _ -> false);
    }
}
