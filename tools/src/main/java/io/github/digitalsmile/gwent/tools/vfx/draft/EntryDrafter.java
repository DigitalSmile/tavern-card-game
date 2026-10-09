package io.github.digitalsmile.gwent.tools.vfx.draft;

import io.github.digitalsmile.gwent.render.vfx.card.CardMoment;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.tools.vfx.coverage.CardMoments;

import java.util.EnumMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/// Drafts a card's effect entry (ADR 0140) by ADR 0070's rule:
///
/// - a leader's ability is `own`;
/// - a gold card's signature moment is `own` and its others are `class`: a special's or a
///   stratagem's cast, a unit's or an artifact's deploy when its text has a Deploy or it has no other
///   moment, else the first of its Order, Deathwish and tick;
/// - a bronze special's cast is `own`;
/// - a bronze unit's or artifact's moments are `class`.
///
/// An own moment's motif is read from the moment's clause of the card's English ability text.
public final class EntryDrafter {

    private static final List<CardMoment> SIGNATURES = List.of(CardMoment.ORDER, CardMoment.DEATHWISH, CardMoment.TICK);

    private EntryDrafter() {
    }

    /// The draft of `def`, named `name`, with ability text `ability` and moments `moments`.
    public static EntryDraft draft(CardDef def, String name, String ability, Set<CardMoment> moments) {
        var clauses = AbilityClauses.of(ability);
        var own = signature(def, clauses, moments);
        var out = new EnumMap<CardMoment, Optional<Motif>>(CardMoment.class);
        for (var moment : moments) {
            out.put(moment, own.filter(moment::equals).map(found -> MotifReader.read(clauses.clause(found))));
        }
        return new EntryDraft(def.id(), name, out, Scale.of(CardMoments.budget(def)), Palette.of(def.faction()));
    }

    /// The moment of `def` that plays an effect of its own, if one does.
    static Optional<CardMoment> signature(CardDef def, AbilityClauses clauses, Set<CardMoment> moments) {
        if (def.type() == CardType.LEADER_ABILITY) {
            return Optional.of(CardMoment.LEADER);
        }
        boolean cast = !def.type().isBoardCard();
        if (def.color() == CardColor.BRONZE) {
            return cast && def.type() == CardType.SPECIAL ? Optional.of(CardMoment.DEPLOY) : Optional.empty();
        }
        if (cast || clauses.has(CardMoment.DEPLOY) || moments.equals(Set.of(CardMoment.DEPLOY))) {
            return Optional.of(CardMoment.DEPLOY);
        }
        return SIGNATURES.stream().filter(moments::contains).findFirst();
    }
}
