package io.github.digitalsmile.tavern.app.i18n;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/// A text the game shows, by key (ADR 0048): one enum per area of the game implements it. Each
/// language's bundle (`texts_<code>.properties`) has a pattern for every key of every area, under the
/// constant's name, with the same `%n$s` arguments, which `TextsTest` checks. The names are unique
/// across the areas, so a bundle's key names one text.
public sealed interface Msg permits LogMsg, TermMsg, MatchMsg, MenuMsg, SettingsMsg, HomeMsg, RecordsMsg,
        DecksMsg, BuilderMsg, FreePlayMsg, RandomMsg, TournamentMsg, HubMsg, SeriesMsg {

    /// The key's name in the bundles: the constant's name.
    String name();

    /// Every key of every area, area by area in the order [Msg] permits them.
    static List<Msg> all() {
        return Arrays.stream(Msg.class.getPermittedSubclasses())
                .flatMap(area -> Stream.of(area.getEnumConstants()))
                .map(Msg.class::cast)
                .toList();
    }
}
