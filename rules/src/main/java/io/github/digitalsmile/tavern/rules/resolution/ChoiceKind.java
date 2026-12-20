package io.github.digitalsmile.tavern.rules.resolution;

/// What the options of a [PendingChoice] are. The ordinal is hashed; append only.
public enum ChoiceKind {
    /// Instance ids: a script's target question ("damage an enemy unit").
    TARGET,
    /// Rows: `Row` ordinals for the engine's placement question (step `PLACE_ROW`), `RowRef`
    /// codes for a script's row question.
    ROW,
    /// Card ids: a Create effect's offers, one of which becomes a new card.
    CARD,
    /// A script's yes/no question (`ctx.ask`): 1 = yes, 0 = no (ADR 0034).
    OPTION
}
