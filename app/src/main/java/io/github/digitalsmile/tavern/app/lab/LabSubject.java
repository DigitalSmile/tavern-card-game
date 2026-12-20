package io.github.digitalsmile.tavern.app.lab;

import io.github.digitalsmile.tavern.app.match.present.Flavors;
import io.github.digitalsmile.tavern.render.vfx.Effect;
import io.github.digitalsmile.tavern.render.vfx.EffectClass;
import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.render.vfx.VfxCue;
import io.github.digitalsmile.tavern.render.vfx.card.Budget;
import io.github.digitalsmile.tavern.render.vfx.card.CardEffects;
import io.github.digitalsmile.tavern.render.vfx.card.CardMoment;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;

import java.util.Objects;

/// What the VFX lab plays (ADR 0071): one moment of one card, as the game would cue it.
///
/// @param def    the card
/// @param name   its name
/// @param moment the moment
public record LabSubject(CardDef def, String name, CardMoment moment) {

    public LabSubject {
        Objects.requireNonNull(def, "def");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(moment, "moment");
    }

    /// The class the moment's cue names: a unit or an artifact lands, any other card resolves.
    public EffectClass kind() {
        return switch (moment) {
            case DEPLOY -> def.type().isBoardCard() ? EffectClass.DEPLOY : EffectClass.CAST;
            case ORDER -> EffectClass.ORDER;
            case DEATHWISH -> EffectClass.DEATHWISH;
            case TICK -> EffectClass.TICK;
            case LEADER -> EffectClass.LEADER;
        };
    }

    /// Its faction's flavor (design system 6.1).
    public Flavor flavor() {
        return Flavors.of(def.faction());
    }

    public boolean gold() {
        return def.color() != CardColor.BRONZE;
    }

    /// Its budget (design system 6.5): a leader's, a gold card's or a bronze one's.
    public Budget budget() {
        return def.type() == CardType.LEADER_ABILITY ? Budget.LEADER : gold() ? Budget.GOLD : Budget.BRONZE;
    }

    /// The cue the game plays for it on the scene card `key`.
    public VfxCue cue(int key) {
        return new VfxCue(kind(), flavor(), key).withCard(def.id());
    }

    /// The effect `effects` play for it on the scene card `key`.
    public Effect effect(CardEffects effects, int key) {
        return effects.effect(cue(key), gold(), false);
    }
}
