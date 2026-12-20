import tavern.build.shaders.CompileShaders
import tavern.build.shaders.ShaderTool

// The shaders (ADR 0038, as Goldberry's ADR-0476): HLSL in src/main/shaders, compiled on purpose, not as part of
// `build`, into the module's resources, where they are committed (`compileShaders`'s `output`):
//
//   ./gradlew :render:compileShaders -Ptavern.dxc=<dxc> -Ptavern.spirvCross=<spirv-cross>
//
// Without the properties the task takes $DXC and $SPIRV_CROSS, then `dxc` and `spirv-cross` on the PATH. DXC ships
// with the Vulkan SDK and as release archives of microsoft/DirectXShaderCompiler; SPIRV-Cross with the Vulkan SDK or
// built from KhronosGroup/SPIRV-Cross. ShaderManifestTest fails when a source and its bytecode disagree, so a machine
// without the tools still builds and tests.
tasks.register<CompileShaders>("compileShaders") {
    group = "build"
    description = "Compiles src/main/shaders to SPIR-V, DXIL and MSL and records the sources' hashes."
    sources = layout.projectDirectory.dir("src/main/shaders")
    dxc = ShaderTool.find(providers, "tavern.dxc", "DXC", "dxc")
    spirvCross = ShaderTool.find(providers, "tavern.spirvCross", "SPIRV_CROSS", "spirv-cross")
}
