package io.github.digitalsmile.gwent.render.vfx.card;

import io.github.digitalsmile.gwent.json.JsonException;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.render.vfx.Effect;
import io.github.digitalsmile.gwent.render.vfx.EffectLibrary;
import io.github.digitalsmile.gwent.render.vfx.VfxCue;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/// The cards' effect entries (ADR 0070; design system 6.5): one JSON file per card, `<cardId>.json`,
/// in [#DIRECTORY] of this module's resources, listed in its [#INDEX]. [#effect] plays a cue as the
/// entry of its card's moment says, else as its class.
public final class CardEffects {

    /// The resource directory of the entries the game ships.
    public static final String DIRECTORY = "/io/github/digitalsmile/gwent/render/vfx/cards/";
    /// The file there listing the entries' files, one a line: resources cannot be listed.
    public static final String INDEX = "index.txt";
    /// No entries: every cue plays its class effect.
    public static final CardEffects NONE = new CardEffects(Map.of());

    private final Map<Integer, CardEntry> entries;

    private CardEffects(Map<Integer, CardEntry> entries) {
        this.entries = Map.copyOf(entries);
    }

    /// The entries `entries`, by card.
    ///
    /// @throws IllegalArgumentException when two are for one card
    public static CardEffects of(Collection<CardEntry> entries) {
        var byCard = new TreeMap<Integer, CardEntry>();
        for (var entry : entries) {
            if (byCard.put(entry.card(), entry) != null) {
                throw new IllegalArgumentException("two entries for card " + entry.card());
            }
        }
        return new CardEffects(byCard);
    }

    /// The entries the game ships.
    ///
    /// @throws UncheckedIOException  when the index names a file that is not there
    /// @throws JsonException         when an entry is not valid
    public static CardEffects bundled() {
        return Bundled.EFFECTS;
    }

    private static final class Bundled {
        static final CardEffects EFFECTS = load(CardEffects.class::getResourceAsStream);
    }

    /// The entries listed in [#INDEX] of [#DIRECTORY], read through `resources` (a resource name to
    /// its stream, `null` when it is not there).
    static CardEffects load(Function<String, InputStream> resources) {
        var entries = new ArrayList<CardEntry>();
        for (var file : names(text(resources, DIRECTORY + INDEX))) {
            entries.add(parse(text(resources, DIRECTORY + file), file));
        }
        return of(entries);
    }

    /// Every `*.json` file of `directory`: the entries as they are being edited (the VFX lab's hot
    /// reload, the coverage report on a working tree).
    public static CardEffects read(Path directory) throws IOException {
        var entries = new ArrayList<CardEntry>();
        try (var files = Files.list(directory)) {
            for (var file : files.filter(path -> path.getFileName().toString().endsWith(".json")).sorted().toList()) {
                entries.add(parse(Files.readString(file), file.getFileName().toString()));
            }
        }
        return of(entries);
    }

    /// The file names `index` lists: one a line, blank lines and `#` comments left out.
    static List<String> names(String index) {
        return index.lines().map(String::strip).filter(line -> !line.isEmpty() && !line.startsWith("#")).toList();
    }

    private static CardEntry parse(String text, String file) {
        try {
            var entry = EntryCodec.read(JsonReader.parse(text).asObject());
            if (!file.equals(entry.card() + ".json")) {
                throw new JsonException("an entry for card " + entry.card() + " is in " + file);
            }
            return entry;
        } catch (JsonException e) {
            throw new JsonException(file + ": " + e.getMessage());
        }
    }

    private static String text(Function<String, InputStream> resources, String name) {
        try (var in = resources.apply(name)) {
            if (in == null) {
                throw new UncheckedIOException(new IOException("no resource " + name));
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /// The entry of `card`, if it has one.
    public Optional<CardEntry> entry(int card) {
        return Optional.ofNullable(entries.get(card));
    }

    /// Every entry, by card id.
    public Collection<CardEntry> entries() {
        return entries.values().stream().sorted((a, b) -> Integer.compare(a.card(), b.card()))
                .collect(Collectors.toUnmodifiableList());
    }

    /// The effect `cue` plays on a gold card or a bronze one, `sourced` when its source is on the
    /// board: its card's entry for its moment when the cue names a card that has one, else its class.
    public Effect effect(VfxCue cue, boolean gold, boolean sourced) {
        if (cue.card() != VfxCue.NO_CARD) {
            var moment = CardMoment.of(cue.effect())
                    .flatMap(of -> entry(cue.card()).flatMap(entry -> entry.moment(of)));
            if (moment.isPresent()) {
                return moment.get().effect(cue.effect(), cue.flavor(), gold, sourced);
            }
        }
        return EffectLibrary.of(cue.effect(), cue.flavor(), gold, sourced);
    }
}
