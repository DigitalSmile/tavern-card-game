package io.github.digitalsmile.tavern.ai.character;

import io.github.digitalsmile.tavern.ai.eval.Weights;
import io.github.digitalsmile.tavern.ai.policy.PassPolicy;

import java.util.Set;

/// A Character's Values (game-flow 2.2): the weights of its evaluation, each relative to a neutral
/// player. `1` is neutral for the first five, `0` for `risk`.
///
/// On tier 1 (ADR 0099) they scale the lookahead's [Weights] and [PassPolicy]:
///
/// | Value | Tier 1 |
/// |---|---|
/// | `tempo` | the score difference on the board |
/// | `cards` | a card in hand |
/// | `engine` | armor, Shield, Vitality and charges |
/// | `answers` | a removal card kept in hand, [#ANSWER] points per point away from neutral ([Weights#answer]; ADR 0105's card classes tell removal apart) |
/// | `finisher` | above neutral, provisions kept in hand for a later round ([Weights#hold]) |
/// | `risk` | the pass rules: a risky player passes on a smaller lead, chases and holds on longer |
///
/// @param tempo    points on the board now
/// @param cards    card advantage
/// @param engine   expected future points of engines on the board
/// @param answers  removal kept in hand
/// @param finisher value held for the last round
/// @param risk     appetite for variance, `-1` to `1`; negative avoids it
public record Values(double tempo, double cards, double engine, double answers, double finisher, double risk) {

    /// A neutral player: tier 1 as it is.
    public static final Values NEUTRAL = new Values(1, 1, 1, 1, 1, 0);
    /// The largest weight a Value may have.
    public static final double MAX = 3;
    /// [Weights#hold] per point of `finisher` above neutral.
    static final double HOLD = 1;
    /// [Weights#answer] per point of `answers` away from neutral: half a card.
    static final double ANSWER = 4;

    public Values {
        for (double value : new double[]{tempo, cards, engine, answers, finisher}) {
            if (!(value >= 0 && value <= MAX)) {
                throw new IllegalArgumentException("a Value must be in [0, " + MAX + "]: " + value);
            }
        }
        if (!(risk >= -1 && risk <= 1)) {
            throw new IllegalArgumentException("risk must be in [-1, 1]: " + risk);
        }
    }

    /// `base` scaled by these Values, with `masked` terms at zero (or halved).
    public Weights weights(Weights base, Set<Mask> masked) {
        double engineScale = masked.contains(Mask.ENGINE) ? 0 : engine;
        double card = masked.contains(Mask.CARDS) ? 0 : base.card() * cards;
        return new Weights(
                card,
                base.roundWin(),
                base.armor() * engineScale,
                base.shield() * engineScale,
                base.vitality() * engineScale,
                base.charge() * engineScale,
                masked.contains(Mask.TEMPO) ? 0 : base.tempo() * tempo,
                masked.contains(Mask.HAZARD) ? 0
                        : masked.contains(Mask.HAZARD_HALVED) ? base.hazard() / 2 : base.hazard(),
                masked.contains(Mask.FINISHER) ? 0 : base.hold() + HOLD * Math.max(0, finisher - 1),
                Math.max(-card, base.answer() + ANSWER * (answers - 1)));
    }

    /// `base` moved by `risk`: the lead to pass on shrinks by up to 30 %, the deficit worth chasing and
    /// the one at which a round is given up grow by up to 50 % (and shrink for a careful player).
    public PassPolicy pass(PassPolicy base) {
        return new PassPolicy(
                Math.max(1, (int) Math.round(base.lead() * (1 - 0.3 * risk))),
                Math.max(0, (int) Math.round(base.concede() * (1 + 0.5 * risk))),
                Math.max(0, (int) Math.round(base.catchUp() * (1 + 0.5 * risk))));
    }
}
