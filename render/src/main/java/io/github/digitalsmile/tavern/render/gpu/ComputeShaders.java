package io.github.digitalsmile.tavern.render.gpu;

import dev.goldberry.gpu.ComputeCode;

/// The compute shaders as committed by `:render:compileShaders` (ADR 0061), from
/// `src/main/shaders/<base name>.hlsl`, with what each declares and its workgroup size.
public enum ComputeShaders {

    PARTICLE_SIM("particle_sim.comp", 64, 1, 1);

    private final String baseName;
    private final int threads;
    private final int readWriteStorageBuffers;
    private final int uniformBuffers;

    ComputeShaders(String baseName, int threads, int readWriteStorageBuffers, int uniformBuffers) {
        this.baseName = baseName;
        this.threads = threads;
        this.readWriteStorageBuffers = readWriteStorageBuffers;
        this.uniformBuffers = uniformBuffers;
    }

    /// `particle_sim.comp`, …
    public String baseName() {
        return baseName;
    }

    /// Threads per workgroup, along x: the shader's `numthreads`.
    public int threads() {
        return threads;
    }

    /// The code in every format that was compiled.
    public ComputeCode load() {
        return ComputeCode.load(Shaders.DIRECTORY + baseName, ComputeCode.builder(threads, 1, 1)
                .readWriteStorageBuffers(readWriteStorageBuffers)
                .uniformBuffers(uniformBuffers), Shaders::resource);
    }
}
