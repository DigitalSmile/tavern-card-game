package io.github.digitalsmile.tavern.app.card.face;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;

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

    /// A premium card's front without its art (ADR 0072): the frame sprites its video plays under.
    record Overlay(CardDef def) implements FaceRequest {

        public Overlay {
            Objects.requireNonNull(def, "def");
        }
    }

    /// A card's front for the inspect view (ADR 0055): the artwork with `marks`, its numbers now.
    record Portrait(CardDef def, PortraitMarks marks) implements FaceRequest {

        public Portrait {
            Objects.requireNonNull(def, "def");
            Objects.requireNonNull(marks, "marks");
        }
    }

    /// A premium card's portrait without its art (ADR 0073): the frame and `marks` over the inspect
    /// stream.
    record PortraitOverlay(CardDef def, PortraitMarks marks) implements FaceRequest {

        public PortraitOverlay {
            Objects.requireNonNull(def, "def");
            Objects.requireNonNull(marks, "marks");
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

    /// The digit sheet of the board's signs (ADR 0056).
    record ScoreDigits() implements FaceRequest {
    }
}
