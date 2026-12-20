package io.github.digitalsmile.tavern.app.match.present;

import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.render.vfx.VfxCue;

import java.util.Objects;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;

/// What the [Presenter] asks about a card instance while it picks the effects of an action's events
/// (ADR 0063, ADR 0064, ADR 0067, ADR 0068, ADR 0070).
///
/// @param flavor      the flavor its effects are drawn in
/// @param onBoard     whether it is on a row before or after the action: a damage it deals flies from
///                    it
/// @param leader      whether it is a leader: its Order is the leader's ability
/// @param poisonDeath whether a second Poison destroys it in the action: it dissolves in the poison
///                    flavor
/// @param deathwish   whether its Deathwish fires in the action: it plays as the card is destroyed,
///                    while the card can still be seen
/// @param card        the card it is, the dump's id, whose effect entries its moments play;
///                    [VfxCue#NO_CARD] when not known
record CardFacts(IntFunction<Flavor> flavor, IntPredicate onBoard, IntPredicate leader, IntPredicate poisonDeath,
                 IntPredicate deathwish, IntUnaryOperator card) {

    /// Every card physical, none on the board, none a leader.
    static final CardFacts NONE = new CardFacts(_ -> Flavor.PHYSICAL, _ -> false);

    CardFacts {
        Objects.requireNonNull(flavor, "flavor");
        Objects.requireNonNull(onBoard, "onBoard");
        Objects.requireNonNull(leader, "leader");
        Objects.requireNonNull(poisonDeath, "poisonDeath");
        Objects.requireNonNull(deathwish, "deathwish");
        Objects.requireNonNull(card, "card");
    }

    /// Cards in `flavor`, on the board as `onBoard` says, leaders and poison deaths as the
    /// predicates say; no Deathwish, no card's ids.
    CardFacts(IntFunction<Flavor> flavor, IntPredicate onBoard, IntPredicate leader, IntPredicate poisonDeath) {
        this(flavor, onBoard, leader, poisonDeath, _ -> false, _ -> VfxCue.NO_CARD);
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

    /// These facts with the cards' ids `value`.
    CardFacts withCard(IntUnaryOperator value) {
        return new CardFacts(flavor, onBoard, leader, poisonDeath, deathwish, value);
    }

    /// These facts with the Deathwishes `value` says fire.
    CardFacts withDeathwish(IntPredicate value) {
        return new CardFacts(flavor, onBoard, leader, poisonDeath, value, card);
    }
}
