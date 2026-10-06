package io.github.digitalsmile.gwent.app.card.face;

import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.Objects;

/// What the [FaceComposer] draws (ADR 0049): a [FaceKey] with the card's data looked up.
public sealed interface FaceRequest {

    CardStyle style();

    /// A card's front: its frame sprites come from `def`, the ribbon says `name`.
    record Front(CardDef def, String name, CardStyle style) implements FaceRequest {

        public Front {
            Objects.requireNonNull(def, "def");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(style, "style");
        }
    }

    /// A faction's card back.
    record Back(Faction faction, CardStyle style) implements FaceRequest {

        public Back {
            Objects.requireNonNull(faction, "faction");
            Objects.requireNonNull(style, "style");
        }
    }
}
