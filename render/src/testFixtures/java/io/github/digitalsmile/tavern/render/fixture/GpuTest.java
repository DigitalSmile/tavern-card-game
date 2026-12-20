package io.github.digitalsmile.tavern.render.fixture;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/// A test class that draws on a real device through Goldberry's `OffscreenGpu`: tagged `gpu`, it gets the
/// device from [OffscreenGpuExtension], opened once for the class and closed after it, as an `OffscreenGpu`
/// parameter of its constructor or of its methods. Its tests are skipped where no GPU device can be made.
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Tag("gpu")
@ExtendWith(OffscreenGpuExtension.class)
public @interface GpuTest {
}
