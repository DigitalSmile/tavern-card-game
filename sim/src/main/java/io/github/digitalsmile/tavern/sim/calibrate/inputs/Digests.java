package io.github.digitalsmile.tavern.sim.calibrate.inputs;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

/// SHA-256 digests of what a calibration played on (ADR 0175): a file, named parts, and the class
/// files of the game's code.
public final class Digests {

    private Digests() {
    }

    /// A new SHA-256 digest.
    static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("every Java has SHA-256", e);
        }
    }

    /// The digest as lower-case hex.
    static String hex(MessageDigest digest) {
        return HexFormat.of().formatHex(digest.digest());
    }

    /// The digest of `file`'s bytes.
    public static String file(Path file) {
        var digest = sha256();
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[1 << 16];
            for (int read = in.read(buffer); read >= 0; read = in.read(buffer)) {
                digest.update(buffer, 0, read);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return hex(digest);
    }

    /// The digest of named parts, in their order: each name and its content, so moving content from
    /// one part to the next changes it.
    public static String parts(List<Part> parts) {
        var digest = sha256();
        for (var part : parts) {
            add(digest, part.name().getBytes(StandardCharsets.UTF_8));
            add(digest, part.content());
        }
        return hex(digest);
    }

    /// One named part of a digest.
    ///
    /// @param name    what it is (a file name)
    /// @param content its bytes
    public record Part(String name, byte[] content) {
    }

    /// The digest of the class files where `anchors` were loaded from (their jars or class directories),
    /// in the anchors' order, each place once. Only class files count: the resources a jar also holds
    /// (the roster's Character files, `calibration.json`) change with every calibration installed. The
    /// place's own path does not count, so a bundle's jars and a build's class directories of the same
    /// code have the same digest.
    public static String code(List<Class<?>> anchors) {
        var places = new LinkedHashSet<Path>();
        for (var anchor : anchors) {
            places.add(place(anchor));
        }
        return places(places);
    }

    /// The digest of the class files in `places`, jars or class directories, in their order.
    static String places(Collection<Path> places) {
        var parts = new ArrayList<Part>();
        for (var place : places) {
            parts.addAll(Files.isDirectory(place) ? directoryClasses(place) : jarClasses(place));
        }
        return parts(parts);
    }

    private static Path place(Class<?> anchor) {
        var source = anchor.getProtectionDomain().getCodeSource();
        if (source == null) {
            throw new IllegalArgumentException("no code source for " + anchor.getName());
        }
        try {
            return Path.of(source.getLocation().toURI());
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("no path for the code of " + anchor.getName(), e);
        }
    }

    private static List<Part> directoryClasses(Path directory) {
        try (Stream<Path> files = Files.walk(directory)) {
            return files.filter(file -> file.toString().endsWith(".class"))
                    .map(file -> new Part(directory.relativize(file).toString().replace('\\', '/'), read(file)))
                    .sorted(Comparator.comparing(Part::name))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static List<Part> jarClasses(Path jar) {
        try (var file = new JarFile(jar.toFile())) {
            var parts = new ArrayList<Part>();
            for (var entry : file.stream().filter(entry -> entry.getName().endsWith(".class"))
                    .sorted(Comparator.comparing(JarEntry::getName)).toList()) {
                try (var in = file.getInputStream(entry)) {
                    parts.add(new Part(entry.getName(), in.readAllBytes()));
                }
            }
            return parts;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static byte[] read(Path file) {
        try {
            return Files.readAllBytes(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void add(MessageDigest digest, byte[] bytes) {
        int length = bytes.length;
        digest.update(new byte[]{(byte) (length >>> 24), (byte) (length >>> 16), (byte) (length >>> 8), (byte) length});
        digest.update(bytes);
    }
}
