# ADR 0155 — Accents in the hovered card's ability

Status: Accepted (2026-10-10). Amends [ADR 0152](0152-the-hovered-cards-ability-in-larger-type.md). The owner asked: "Add accents in card description text on hover so it is more readable".

## Context

The hovered card's ability box (ADR 0124, ADR 0152) set the plain ability text in one colour. The inspect view already sets the same ability from the dump's markup, every keyword a gold run inside its sentence (ADR 0108). The box is painted on a canvas (`CardTags`), not built from widgets, so it could not reuse the inspect view's rich text.

## Decision

1. **The box reads the markup.** `CardLabels.AbilityTag` carries the card id. `CardTags` takes a card id's markup (the lexicon's `abilityHtml`, in the current language) and parses it with `AbilityMarkup`, as the inspect view does. A card without markup is set from its plain text.
2. **`AbilityBox` wraps words with their accents**: `Line`s of `Run`s, each `PLAIN`, `KEYWORD` (a keyword span's letters) or `NUMBER` (a digit outside a keyword). A word may hold several runs, so a keyword and the colon after it (`Deploy:`) wrap together. Each paragraph of the markup starts a line. A pause between paragraphs takes no line, as before.
3. **The inks**: the words cream (`#E8DCC0`), the keywords the inspect view's bright gold (`#F7D761`), and the numbers white. The numbers are what changes between cards of a kind ("by 3", "for 2 turns"). There is no bold: a canvas painter has only the canvas's face, and loading the bold Spectral files for it is not worth it for a tooltip.

## Consequences

- Tests: `AbilityBoxTest.keywordsFromTheMarkupAndNumbersAreAccentedWithinTheirWords` (a paragraph a line; `Deploy` a keyword, `12` a number; the colon wraps with its keyword; no keyword without markup), `CardTagsTest` (the markup when the card has one, else the plain text; an ink for each accent). The other `AbilityBoxTest` and `CardLabelsTest` cases read `Line.text()`.
