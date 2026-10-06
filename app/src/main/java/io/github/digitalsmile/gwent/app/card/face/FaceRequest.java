package io.github.digitalsmile.gwent.app.card.face;

import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.Objects;

/// What the [FaceComposer] draws (ADR 0049, ADR 0053): a [FaceKey] with the card's data looked up.
public sealed interface FaceRequest {

    /// A card's front: the art and the frame sprites `def` calls for.
    record Front(CardDef def, CardStyle style) implements FaceRequest {

        public Front {
            Objects.requireNonNull(def, "def");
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

    /// The power layer of the number sheet.
    record PowerDigits() implements FaceRequest {
    }

    /// The armor layer of the number sheet.
    record ArmorDigits() implements FaceRequest {
    }

    /// The icon layer of the number sheet.
    record ArmorIcon() implements FaceRequest {
    }
}
