package io.github.digitalsmile.tavern.render.vfx.card;

import io.github.digitalsmile.tavern.json.JsonException;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.EffectClass;
import io.github.digitalsmile.tavern.render.vfx.EffectLibrary;
import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.render.vfx.Layer;
import io.github.digitalsmile.tavern.render.vfx.VfxCue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardEffectsTest {

    /// Where the bundled entries are edited.
    private static final Path SOURCES = Path.of("src/main/resources" + CardEffects.DIRECTORY);

    private static final MomentEntry LIT = new MomentEntry(Coverage.OWN, Optional.empty(), Optional.of(Flavor.FIRE),
            Set.of(LayerKind.SHAKE), List.of(new Layer.Light(new Vec3(2, 1, 0.5f), 2, 0.3f, 0, 0.4)), Optional.empty());

    @Test
    void theIndexListsEveryEntryFileAndTheyAllRead() throws IOException {
        var listed = new TreeSet<>(CardEffects.names(Files.readString(SOURCES.resolve(CardEffects.INDEX))));
        var files = new TreeSet<String>();
        try (var all = Files.list(SOURCES)) {
            all.map(path -> path.getFileName().toString()).filter(name -> name.endsWith(".json")).forEach(files::add);
        }
        assertEquals(files, listed, "index.txt and the directory agree");
        var bundled = CardEffects.bundled();
        assertEquals(files.size(), bundled.entries().size());
        assertEquals(bundled.entries(), CardEffects.read(SOURCES).entries(), "the same from the working tree");
    }

    @Test
    void anOwnMomentChangesItsClassEffectAndEverythingElsePlaysTheClass() {
        var effects = CardEffects.of(List.of(new CardEntry(42, "Answer", Map.of(CardMoment.DEPLOY, LIT,
                CardMoment.ORDER, MomentEntry.CLASS))));
        var landing = effects.effect(new VfxCue(EffectClass.DEPLOY, Flavor.PHYSICAL, 1).withCard(42), true, false);
        assertEquals(Flavor.FIRE, landing.flavor(), "its own flavor");
        assertTrue(landing.layers().stream().noneMatch(Layer.Shake.class::isInstance), "the shake dropped");
        assertTrue(landing.layers().stream().anyMatch(Layer.Light.class::isInstance), "a light added");
        var classDeploy = EffectLibrary.of(EffectClass.DEPLOY, Flavor.FIRE, true);
        assertEquals(classDeploy.layers().size(), landing.layers().size(), "one dropped, one added");
        var order = new VfxCue(EffectClass.ORDER, Flavor.ARCANE, 1).withCard(42);
        assertEquals(EffectLibrary.of(EffectClass.ORDER, Flavor.ARCANE, false), effects.effect(order, false, false));
        var cast = effects.effect(new VfxCue(EffectClass.CAST, Flavor.ARCANE, 1).withCard(42), false, false);
        assertEquals(EffectClass.CAST, cast.kind(), "a special's deploy extends the cast");
        assertEquals(EffectLibrary.of(EffectClass.DAMAGE, Flavor.ARCANE, false),
                effects.effect(new VfxCue(EffectClass.DAMAGE, Flavor.ARCANE, 1).withCard(42), false, false),
                "a hit is no moment of the card");
        assertEquals(EffectLibrary.of(EffectClass.DEPLOY, Flavor.PHYSICAL, false),
                effects.effect(new VfxCue(EffectClass.DEPLOY, Flavor.PHYSICAL, 1), false, false), "no card named");
        assertEquals(EffectLibrary.of(EffectClass.DEPLOY, Flavor.PHYSICAL, false),
                CardEffects.NONE.effect(new VfxCue(EffectClass.DEPLOY, Flavor.PHYSICAL, 1).withCard(42), false, false));
    }

    @Test
    void entriesAreReadFromADirectoryAndMustSitInTheirCardsFile(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("5.json"), "{\"card\": 5, \"moments\": {\"deploy\": {\"coverage\": \"class\"}}}");
        Files.writeString(dir.resolve("notes.txt"), "not an entry");
        assertEquals(1, CardEffects.read(dir).entries().size());
        Files.writeString(dir.resolve("6.json"), "{\"card\": 5, \"moments\": {\"deploy\": {\"coverage\": \"class\"}}}");
        assertThrows(JsonException.class, () -> CardEffects.read(dir));
        assertThrows(IllegalArgumentException.class, () -> CardEffects.of(List.of(
                new CardEntry(1, "", Map.of(CardMoment.DEPLOY, MomentEntry.CLASS)),
                new CardEntry(1, "", Map.of(CardMoment.ORDER, MomentEntry.CLASS)))));
    }

    @Test
    void theIndexSkipsBlankLinesAndCommentsAndAMissingFileIsAnError() {
        assertEquals(List.of("1.json", "2.json"), CardEffects.names("# entries\n1.json\n\n  2.json  \n"));
        assertThrows(RuntimeException.class, () -> CardEffects.load(name -> name.endsWith(CardEffects.INDEX)
                ? new ByteArrayInputStream("3.json\n".getBytes(StandardCharsets.UTF_8)) : null));
        assertFalse(CardEffects.load(name -> new ByteArrayInputStream("# none\n".getBytes(StandardCharsets.UTF_8)))
                .entry(3).isPresent());
    }
}
