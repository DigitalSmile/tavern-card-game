package io.github.digitalsmile.tavern.render.gpu;

import dev.goldberry.gpu.GpuResource;

/// The GPU resources a pass or a renderer made: [#own] keeps each as it is made, [#close] closes
/// them in the reverse of that order, each once, skipping those already closed (with their device,
/// say). A resource replaced before the end, a grown buffer, is let go by [#release]. Once closed it
/// may own again, for an owner whose device comes back (`init` after `dispose`).
public final class GpuOwner implements AutoCloseable {

    private final Ownership<GpuResource> resources = new Ownership<>(GpuResource::isClosed, GpuResource::close);

    /// Owns `resource`, after everything owned so far, and returns it.
    ///
    /// @throws NullPointerException for `null`
    public <T extends GpuResource> T own(T resource) {
        return resources.own(resource);
    }

    /// Closes `resource` now and stops owning it; nothing for `null`.
    public void release(GpuResource resource) {
        resources.release(resource);
    }

    /// Closes every resource it owns, the last owned first.
    @Override
    public void close() {
        resources.close();
    }
}
