package io.github.digitalsmile.tavern.tools.grabber.page;

import java.net.URI;

/// One voice line as listed on a card page.
///
/// @param lineId  file stem shared by every locale, e.g. `CIRI_Q111_00536478`
/// @param locale  locale segment of the audio URL, e.g. `en`, `ru`
/// @param url     absolute MP3 URL
/// @param caption subtitle text in the page locale
public record VoiceLine(String lineId, String locale, URI url, String caption) {
}
