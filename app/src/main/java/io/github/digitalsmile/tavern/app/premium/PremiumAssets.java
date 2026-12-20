package io.github.digitalsmile.tavern.app.premium;

import io.github.digitalsmile.tavern.faces.premium.PremiumCard;
import io.github.digitalsmile.tavern.faces.premium.PremiumCatalog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/// The premium bake the game plays (ADR 0072): `tavern-tools premium`'s output (ADR 0016), by
/// default `premium-baked/` in the asset dump, and its catalogue. A stream or poster the manifest
/// names but the directory lacks counts as missing.
///
/// @param directory the bake's directory
/// @param catalog   what it holds
public record PremiumAssets(Path directory, PremiumCatalog catalog) {

    private static final Logger LOG = LoggerFactory.getLogger(PremiumAssets.class);

    /// The bake's directory below the dump.
    public static final String DIRECTORY = "premium-baked";
    /// No bake: no card is premium.
    public static final PremiumAssets NONE = new PremiumAssets(Path.of(DIRECTORY), PremiumCatalog.EMPTY);

    public PremiumAssets {
        Objects.requireNonNull(directory, "directory");
        Objects.requireNonNull(catalog, "catalog");
    }

    /// The bake in `dump`, or [#NONE] when there is none or it cannot be read.
    public static PremiumAssets in(Path dump) {
        var directory = dump.resolve(DIRECTORY);
        try {
            var catalog = PremiumCatalog.read(directory.resolve(PremiumCatalog.MANIFEST));
            return catalog.size() == 0 ? NONE : new PremiumAssets(directory, catalog);
        } catch (IOException | RuntimeException e) {
            LOG.warn("cannot read the premium bake at {}: {}; no card plays", directory, e.getMessage());
            return NONE;
        }
    }

    /// Whether any card is baked.
    public boolean present() {
        return catalog.size() > 0;
    }

    /// The board stream of `cardId`, if it is baked and there.
    public Optional<Path> board(int cardId) {
        return catalog.card(cardId).flatMap(PremiumCard::board).map(stream -> directory.resolve(stream.file()))
                .filter(Files::isRegularFile);
    }

    /// The inspect stream of `cardId`, if it is baked and there.
    public Optional<Path> inspect(int cardId) {
        return catalog.card(cardId).flatMap(PremiumCard::inspect).map(stream -> directory.resolve(stream.file()))
                .filter(Files::isRegularFile);
    }

    /// The still of a card whose static art is a placeholder card back (ADR 0025): its inspect
    /// stream's poster, else its board stream's; empty for a card with real art.
    public Optional<Path> placeholderStill(int cardId) {
        return catalog.card(cardId).filter(PremiumCard::placeholderArt)
                .flatMap(card -> card.inspect().flatMap(stream -> stream.poster())
                        .or(() -> card.board().flatMap(stream -> stream.poster())))
                .map(directory::resolve)
                .filter(Files::isRegularFile);
    }
}
