package io.github.digitalsmile.gwent.render.gpu;

import dev.goldberry.gpu.ShaderFormat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/// The committed bytecode is the committed source's: `:render:compileShaders` records each source's
/// SHA-256, and a source edited without compiling again fails here (ADR 0038).
class ShaderManifestTest {

    /// Gradle runs a module's tests in the module's directory.
    private static final Path SOURCES = Path.of("src/main/shaders");

    @ParameterizedTest
    @EnumSource(Shaders.class)
    void everyShaderIsCompiledToEveryFormatFromItsCurrentSource(Shaders shader) throws Exception {
        var manifest = manifest();
        var source = SOURCES.resolve(shader.baseName() + ".hlsl");
        assertEquals(sha256(Files.readAllBytes(source)), manifest.getProperty(shader.baseName() + ".sha256"),
                source + " changed since the bytecode was compiled: run ./gradlew :render:compileShaders");
        assertEquals(EnumSet.of(ShaderFormat.SPIRV, ShaderFormat.DXIL, ShaderFormat.MSL), shader.load().formats());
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
        assertEquals(Arrays.stream(Shaders.values()).map(Shaders::baseName).collect(Collectors.toSet()), sources);
    }

    private static Properties manifest() throws IOException {
        var properties = new Properties();
        try (InputStream in = Shaders.class.getResourceAsStream(Shaders.DIRECTORY + "shaders.properties")) {
            assertNotNull(in, "shaders.properties");
            properties.load(in);
        }
        return properties;
    }

    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
