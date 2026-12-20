package io.github.digitalsmile.tavern.tools.premium.coverage;

import io.github.digitalsmile.tavern.faces.premium.PremiumCard;
import io.github.digitalsmile.tavern.faces.premium.PremiumCatalog;
import io.github.digitalsmile.tavern.faces.premium.PremiumStream;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

/// How a premium bake covers a pool of cards (ADR 0146): each card's [PremiumState], read from the
/// grabber's index, the bake's manifest as the game reads it ([PremiumCatalog]) and the files on disk.
///
/// @param rows the pool's cards, in its order
public record PremiumCoverage(List<CardPremium> rows) {

    public PremiumCoverage {
        rows = List.copyOf(rows);
    }

    /// The coverage of `cards`.
    ///
    /// @param names   each card's English name
    /// @param index   the grabber's index
    /// @param catalog the bake as the game reads it
    /// @param bake    the bake's directory, which the catalog's file names are relative to
    public static PremiumCoverage of(List<CardDef> cards, IntFunction<String> names, PremiumIndex index,
                                     PremiumCatalog catalog, Path bake) {
        var rows = new ArrayList<CardPremium>(cards.size());
        for (var card : cards) {
            int id = card.id();
            var name = names.apply(id);
            var baked = catalog.card(id);
            rows.add(baked.map(found -> baked(card, name, found, bake)).orElseGet(() -> new CardPremium(id,
                    card.faction(), name, !index.cards().contains(id) ? PremiumState.NOT_GRABBED
                    : index.videos().contains(id) ? PremiumState.NOT_BAKED : PremiumState.NO_VIDEO,
                    false, List.of())));
        }
        return new PremiumCoverage(rows);
    }

    /// A card the bake holds: [PremiumState#BAKED] when every file it names is on disk.
    private static CardPremium baked(CardDef card, String name, PremiumCard found, Path bake) {
        var missing = new ArrayList<String>();
        missing.addAll(missing(found.board(), PremiumCatalog.BOARD, bake));
        missing.addAll(missing(found.inspect(), PremiumCatalog.INSPECT, bake));
        return new CardPremium(card.id(), card.faction(), name,
                missing.isEmpty() ? PremiumState.BAKED : PremiumState.INCOMPLETE, found.placeholderArt(), missing);
    }

    /// The files of a stream that are not on disk: the stream, its poster; the profile's name for a
    /// stream the manifest lacks, `<profile> poster` for a poster it lacks.
    private static List<String> missing(Optional<PremiumStream> stream, String profile, Path bake) {
        if (stream.isEmpty()) {
            return List.of(profile + " stream");
        }
        var missing = new ArrayList<String>();
        var found = stream.get();
        if (!Files.isRegularFile(bake.resolve(found.file()))) {
            missing.add(found.file());
        }
        found.poster().ifPresentOrElse(poster -> {
            if (!Files.isRegularFile(bake.resolve(poster))) {
                missing.add(poster);
            }
        }, () -> missing.add(profile + " poster"));
        return missing;
    }

    /// The cards in `state`.
    public List<CardPremium> of(PremiumState state) {
        return rows.stream().filter(row -> row.state() == state).toList();
    }

    /// The cards that still need the grabber or the baker.
    public List<CardPremium> todo() {
        return rows.stream().filter(row -> row.state().todo()).toList();
    }

    /// The baked cards whose still comes from the video, their static art being a card back.
    public List<CardPremium> placeholders() {
        return rows.stream().filter(CardPremium::placeholder).toList();
    }

    /// How many cards of each faction are in `state`.
    public Map<Faction, Long> count(PremiumState state) {
        return rows.stream().filter(row -> row.state() == state)
                .collect(Collectors.groupingBy(CardPremium::faction, () -> new EnumMap<>(Faction.class),
                        Collectors.counting()));
    }

    /// How many cards of each faction the pool has.
    public Map<Faction, Long> count() {
        return rows.stream().collect(Collectors.groupingBy(CardPremium::faction, () -> new EnumMap<>(Faction.class),
                Collectors.counting()));
    }
}
