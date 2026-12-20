package io.github.digitalsmile.tavern.cards.strings;

/// Localized texts of one card; shown in the info panel, never on the card itself
/// (design system section 1.2).
///
/// @param abilityHtml ability with `<span class="keyword …">` markup for keyword tooltips
/// @param keywordHtml keyword explanations for the tooltips
public record CardStrings(String name, String category, String ability, String abilityHtml, String keywordHtml,
                          String flavor) {

    public static final CardStrings EMPTY = new CardStrings("", "", "", "", "", "");
}
