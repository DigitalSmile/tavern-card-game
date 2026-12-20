package tavern.build.shaders

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.security.MessageDigest

class ShadersTest {

    @Test
    fun theProfileFollowsTheStage() {
        assertEquals("vs_6_0", ShaderProfile.of("board.vert"))
        assertEquals("ps_6_0", ShaderProfile.of("board.frag"))
        assertEquals("cs_6_0", ShaderProfile.of("blur.comp"))
        assertNull(ShaderProfile.of("common"))
    }

    @Test
    fun theHashCoversTheIncludesOnce(@TempDir dir: File) {
        val common = dir.resolve("common.hlsli").apply { writeText("float4 tint;\n") }
        val shader = dir.resolve("a.frag.hlsl").apply {
            writeText("#include \"common.hlsli\"\n  #include \"common.hlsli\"\nfloat4 main() : SV_Target { return tint; }\n")
        }

        val expected = MessageDigest.getInstance("SHA-256").digest(shader.readBytes() + common.readBytes())
            .joinToString("") { "%02x".format(it) }
        assertEquals(expected, ShaderHash.of(shader))

        common.writeText("float4 tint2;\n")
        assertNotEquals(expected, ShaderHash.of(shader))
    }

    @Test
    fun aToolOnThePathIsTheFirstExecutableOne(@TempDir dir: File) {
        val first = dir.resolve("first").apply { mkdirs() }
        val second = dir.resolve("second").apply { mkdirs() }
        first.resolve("dxc").writeText("not executable")
        val tool = second.resolve("dxc").apply { writeText("#!/bin/sh\n"); setExecutable(true) }
        val path = listOf("", first.path, second.path).joinToString(File.pathSeparator)

        assertEquals(tool.path, ShaderTool.onPath(path, "dxc"))
        assertEquals("", ShaderTool.onPath(path, "spirv-cross"))
    }
}
