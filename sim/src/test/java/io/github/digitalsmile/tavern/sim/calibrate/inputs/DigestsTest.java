package io.github.digitalsmile.tavern.sim.calibrate.inputs;

import io.github.digitalsmile.tavern.rules.engine.Engine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DigestsTest {

    @TempDir
    Path temp;

    @Test
    void aFilesDigestIsItsSha256() throws IOException {
        var file = Files.writeString(temp.resolve("data.json"), "abc");
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Digests.file(file));
    }

    @Test
    void movingBytesFromOnePartToTheNextChangesTheDigest() {
        var ab = Digests.parts(List.of(part("x", "ab"), part("y", "c")));
        var a = Digests.parts(List.of(part("x", "a"), part("y", "bc")));
        assertNotEquals(ab, a);
        assertEquals(ab, Digests.parts(List.of(part("x", "ab"), part("y", "c"))));
        assertNotEquals(ab, Digests.parts(List.of(part("z", "ab"), part("y", "c"))), "the names count");
    }

    @Test
    void aJarAndAClassDirectoryOfTheSameCodeHaveOneDigestAndResourcesDoNotCount() throws IOException {
        var directory = Files.createDirectories(temp.resolve("classes/main"));
        Files.createDirectories(directory.resolve("a/b"));
        Files.writeString(directory.resolve("a/b/One.class"), "one");
        Files.writeString(directory.resolve("a/Two.class"), "two");
        Files.writeString(directory.resolve("a/calibration.json"), "{}");
        var jar = temp.resolve("game.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(jar))) {
            entry(out, "a/b/One.class", "one");
            entry(out, "a/calibration.json", "{\"elo\": 1}");
            entry(out, "a/Two.class", "two");
        }
        assertEquals(Digests.places(List.of(directory)), Digests.places(List.of(jar)));

        Files.writeString(directory.resolve("a/Two.class"), "changed");
        assertNotEquals(Digests.places(List.of(directory)), Digests.places(List.of(jar)), "a class changed");
    }

    @Test
    void theGamesCodeHasADigestThatStaysTheSame() {
        var digest = Digests.code(List.of(Engine.class, DigestsTest.class));
        assertEquals(64, digest.length());
        assertEquals(digest, Digests.code(List.of(Engine.class, DigestsTest.class, Engine.class)), "each place once");
        assertTrue(digest.chars().allMatch(c -> Character.isDigit(c) || (c >= 'a' && c <= 'f')), digest);
    }

    private static Digests.Part part(String name, String content) {
        return new Digests.Part(name, content.getBytes(StandardCharsets.UTF_8));
    }

    private static void entry(JarOutputStream out, String name, String content) throws IOException {
        out.putNextEntry(new JarEntry(name));
        out.write(content.getBytes(StandardCharsets.UTF_8));
        out.closeEntry();
    }
}
