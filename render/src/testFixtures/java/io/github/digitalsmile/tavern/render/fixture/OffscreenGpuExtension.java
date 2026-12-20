package io.github.digitalsmile.tavern.render.fixture;

import dev.goldberry.gpu.offscreen.OffscreenGpu;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import static org.junit.jupiter.api.Assumptions.abort;

/// The device of a [GpuTest] class: Goldberry's `OffscreenGpu`, opened before the class's first test and
/// closed after its last, handed to the constructor and methods that take an `OffscreenGpu`. Where none can
/// be opened (no driver, no device, no libgoldberry) the class's tests are skipped by an assumption.
public final class OffscreenGpuExtension implements BeforeAllCallback, AfterAllCallback, ParameterResolver {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(OffscreenGpuExtension.class);

    @Override
    public void beforeAll(ExtensionContext context) {
        try {
            context.getStore(NAMESPACE).put(OffscreenGpu.class, OffscreenGpu.open());
        } catch (IllegalStateException | UnsatisfiedLinkError e) {
            abort("no GPU device: " + e.getMessage());
        }
    }

    @Override
    public void afterAll(ExtensionContext context) {
        var gpu = context.getStore(NAMESPACE).remove(OffscreenGpu.class, OffscreenGpu.class);
        if (gpu != null) {
            gpu.close();
        }
    }

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return parameter.getParameter().getType() == OffscreenGpu.class;
    }

    @Override
    public OffscreenGpu resolveParameter(ParameterContext parameter, ExtensionContext context) {
        var gpu = context.getStore(NAMESPACE).get(OffscreenGpu.class, OffscreenGpu.class);
        if (gpu == null) {
            throw new ParameterResolutionException("no OffscreenGpu open for " + context.getDisplayName());
        }
        return gpu;
    }
}
