package io.github.digitalsmile.tavern.cards.dump;

/// Card strings in one locale.
///
/// @param category    comma-separated categories, e.g. `Witcher` or `Soldier, Cintra`
/// @param ability     plain ability text, lines separated by `\n`
/// @param abilityHtml ability text with `<span class="keyword …">` markup kept for tooltips
/// @param keywordHtml explanations of the keywords used in the ability
public record LocalizedText(
        String name,
        String category,
        String ability,
        String abilityHtml,
        String keywordHtml,
        String flavor) {
}
