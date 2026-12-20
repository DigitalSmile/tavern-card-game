package io.github.digitalsmile.tavern.tools.vfx.coverage;

import io.github.digitalsmile.tavern.render.vfx.EffectClass;
import io.github.digitalsmile.tavern.render.vfx.card.Budget;
import io.github.digitalsmile.tavern.render.vfx.card.CardMoment;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.script.CardScript;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/// The ability moments a card has (ADR 0070; design system 6.5): a leader's ability; for every other
/// card its deploy (being played), and its Order, Deathwish and passive ticks (a turn's end or start,
/// a Timer) when its script has them.
public final class CardMoments {

    private CardMoments() {
    }

    /// The moments of `def`, scripted by `script` (empty for an unscripted card).
    public static Set<CardMoment> of(CardDef def, Optional<CardScript> script) {
        if (def.type() == CardType.LEADER_ABILITY) {
            return EnumSet.of(CardMoment.LEADER);
        }
        var out = EnumSet.of(CardMoment.DEPLOY);
        script.ifPresent(s -> {
            if (s.has(Trigger.ORDER)) {
                out.add(CardMoment.ORDER);
            }
            if (s.has(Trigger.DEATHWISH)) {
                out.add(CardMoment.DEATHWISH);
            }
            if (s.has(Trigger.TURN_END) || s.has(Trigger.TURN_START) || s.has(Trigger.TIMER)) {
                out.add(CardMoment.TICK);
            }
        });
        return out;
    }

    /// The class `moment` plays for `def`: a unit or an artifact lands ([EffectClass#DEPLOY]), any
    /// other card resolves ([EffectClass#CAST]).
    public static EffectClass base(CardMoment moment, CardDef def) {
        return switch (moment) {
            case DEPLOY -> def.type().isBoardCard() ? EffectClass.DEPLOY : EffectClass.CAST;
            case ORDER -> EffectClass.ORDER;
            case DEATHWISH -> EffectClass.DEATHWISH;
            case TICK -> EffectClass.TICK;
            case LEADER -> EffectClass.LEADER;
        };
    }

    /// The budget of `def`'s effects (design system 6.5): a leader's, a gold card's or a bronze one's.
    public static Budget budget(CardDef def) {
        return def.type() == CardType.LEADER_ABILITY ? Budget.LEADER
                : def.color() == CardColor.BRONZE ? Budget.BRONZE : Budget.GOLD;
    }
}
