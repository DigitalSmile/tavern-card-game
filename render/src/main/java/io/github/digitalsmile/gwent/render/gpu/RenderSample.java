package io.github.digitalsmile.gwent.render.gpu;

import dev.goldberry.render.model.PhysicalSize;

/// What one frame of the board cost the renderer: the CPU time spent recording it (not the GPU's
/// time, which the toolkit does not report), the cards drawn, and the canvas size.
///
/// @param driver the device's driver: `vulkan`, `metal` or `direct3d12`
public record RenderSample(long frame, int cards, long cpuNanos, PhysicalSize size, String driver) {
}
