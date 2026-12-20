package io.github.digitalsmile.tavern.tools.grabber.page;

import java.net.URI;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;

/// What a the card database card page (`/{locale}/card/{id}`) adds on top of the dump: the current
/// game version's attributes and texts, and the voice lines, whose file names exist nowhere else.
///
/// @param attributes  `data-*` attributes of the card element without the prefix (`power`, `artid`, …)
/// @param abilityHtml ability with keyword markup
/// @param keywords    keyword explanations as plain text
/// @param stylesheets absolute stylesheet URLs; the CSS references the card frame assets
public record CardPage(
        String locale,
        String gameVersion,
        SequencedMap<String, String> attributes,
        String name,
        String category,
        String ability,
        String abilityHtml,
        List<String> keywords,
        String flavor,
        List<VoiceLine> voiceLines,
        List<URI> stylesheets) {

    public CardPage {
        attributes = Collections.unmodifiableSequencedMap(new LinkedHashMap<>(attributes));
        keywords = List.copyOf(keywords);
        voiceLines = List.copyOf(voiceLines);
        stylesheets = List.copyOf(stylesheets);
    }
}
