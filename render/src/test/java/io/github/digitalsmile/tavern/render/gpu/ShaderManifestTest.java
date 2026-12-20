package io.github.digitalsmile.tavern.render.gpu;

import dev.goldberry.gpu.ShaderFormat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The committed bytecode is the committed source's: `:render:compileShaders` records each source's
/// SHA-256 over the source followed by the files it includes (ADR 0052), and a source or include
/// edited without compiling again fails here (ADR 0038).
class ShaderManifestTest {

    /// Gradle runs a module's tests in the module's directory.
    private static final Path SOURCES = Path.of("src/main/shaders");
    private static final Pattern INCLUDE = Pattern.compile("^\\s*#include\\s+\"([^\"]+)\"", Pattern.MULTILINE);

    @ParameterizedTest
    @EnumSource(Shaders.class)
    void everyShaderIsCompiledToEveryFormatFromItsCurrentSource(Shaders shader) throws Exception {
        var manifest = manifest();
        var source = SOURCES.resolve(shader.baseName() + ".hlsl");
        assertEquals(sha256(withIncludes(source, new HashSet<>())), manifest.getProperty(shader.baseName() + ".sha256"),
                source + " changed since the bytecode was compiled: run ./gradlew :render:compileShaders");
        assertEquals(EnumSet.of(ShaderFormat.SPIRV, ShaderFormat.DXIL, ShaderFormat.MSL), shader.load().formats());
    }

    @ParameterizedTest
    @EnumSource(ComputeShaders.class)
    void everyComputeShaderIsCompiledToEveryFormatFromItsCurrentSource(ComputeShaders shader) throws Exception {
        var source = SOURCES.resolve(shader.baseName() + ".hlsl");
        assertEquals(sha256(withIncludes(source, new HashSet<>())), manifest().getProperty(shader.baseName() + ".sha256"),
                source + " changed since the bytecode was compiled: run ./gradlew :render:compileShaders");
        assertEquals(EnumSet.of(ShaderFormat.SPIRV, ShaderFormat.DXIL, ShaderFormat.MSL), shader.load().formats());
    }

    @Test
    void metalBindsParticleStorageAfterTheUniformsInBothStages() throws IOException {
        var draw = metal("particle.vert");
        assertTrue(draw.contains("View [[buffer(0)]]"));
        assertTrue(draw.contains("particles [[buffer(1)]]"));
        var simulate = metal("particle_sim.comp");
        assertTrue(simulate.contains("Step [[buffer(0)]]"));
        assertTrue(simulate.contains("particles [[buffer(1)]]"));
    }

    @ParameterizedTest
    @CsvSource({"card.frag, faces, 0", "card.frag, shadowMap, 1", "card.frag, videos, 2",
            "sign.frag, shadowMap, 0", "sign.frag, pictures, 1"})
    void metalSamplesCardsAndSignsFromTheSlotsBoundByTheRenderer(String shader, String texture, int slot)
            throws IOException {
        var source = metal(shader);
        assertTrue(source.contains(texture + " [[texture(" + slot + ")]]"));
        assertTrue(source.contains(texture + "Smplr [[sampler(" + slot + ")]]"));
    }

    private static String metal(String shader) throws IOException {
        try (var in = Shaders.resource(Shaders.DIRECTORY + shader + ".msl")) {
            assertNotNull(in);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void everySourceIsAShader() throws IOException {
        Set<String> sources;
        try (var files = Files.list(SOURCES)) {
            sources = files.map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".hlsl"))
                    .map(name -> name.substring(0, name.length() - ".hlsl".length()))
                    .collect(Collectors.toSet());
        }
        var shaders = Arrays.stream(Shaders.values()).map(Shaders::baseName).collect(Collectors.toCollection(HashSet::new));
        Arrays.stream(ComputeShaders.values()).map(ComputeShaders::baseName).forEach(shaders::add);
        assertEquals(shaders, sources);
    }

    private static Properties manifest() throws IOException {
        var properties = new Properties();
        try (InputStream in = Shaders.class.getResourceAsStream(Shaders.DIRECTORY + "shaders.properties")) {
            assertNotNull(in, "shaders.properties");
            properties.load(in);
        }
        return properties;
    }

    /// The file's bytes followed by those of each file it includes, depth first, each file once: what
    /// the compile task hashes.
    static byte[] withIncludes(Path file, Set<Path> seen) throws IOException {
        if (!seen.add(file.toRealPath())) {
            return new byte[0];
        }
        var out = new ByteArrayOutputStream();
        var bytes = Files.readAllBytes(file);
        out.write(bytes);
        var matcher = INCLUDE.matcher(new String(bytes, StandardCharsets.UTF_8));
        while (matcher.find()) {
            out.write(withIncludes(file.resolveSibling(matcher.group(1)), seen));
        }
        return out.toByteArray();
    }

    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
