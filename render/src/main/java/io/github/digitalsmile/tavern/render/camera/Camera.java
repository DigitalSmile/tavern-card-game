package io.github.digitalsmile.tavern.render.camera;

import io.github.digitalsmile.tavern.render.math.Mat4;
import io.github.digitalsmile.tavern.render.math.Ray;
import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.Objects;

/// A perspective camera: where the eye is, what it looks at, and its lens.
///
/// Screen positions are fractions of the view, `(0, 0)` at the top left and `(1, 1)` at the bottom
/// right, as Goldberry's `PointerEvent.Local` reports them; the aspect is the view's width over its
/// height.
///
/// @param fovY      vertical field of view in radians, at `fitAspect` and wider
/// @param fitAspect the narrowest aspect `fovY` holds at (ADR 0065): a narrower view widens its
///                  vertical field so that it keeps this aspect's horizontal one, and shows more
///                  above and below instead of losing the sides; 0 to keep `fovY` at every aspect
public record Camera(Vec3 eye, Vec3 target, Vec3 up, double fovY, double near, double far, double fitAspect) {

    public Camera {
        Objects.requireNonNull(eye, "eye");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(up, "up");
        if (!(near > 0 && far > near && fovY > 0 && fovY < Math.PI) || fitAspect < 0) {
            throw new IllegalArgumentException("lens fovY=%s near=%s far=%s fit=%s".formatted(fovY, near, far, fitAspect));
        }
    }

    /// A camera that keeps its vertical field of view at every aspect.
    public Camera(Vec3 eye, Vec3 target, Vec3 up, double fovY, double near, double far) {
        this(eye, target, up, fovY, near, far, 0);
    }

    /// A camera `distance` from `target`, raised `pitch` radians above the horizontal on the +z side
    /// (the player's), looking at it.
    public static Camera pitched(Vec3 target, double pitch, double distance, double fovY, double near, double far) {
        return pitched(target, pitch, distance, fovY, near, far, 0);
    }

    /// [#pitched(Vec3, double, double, double, double, double)], fitting views narrower than
    /// `fitAspect` to its width.
    public static Camera pitched(Vec3 target, double pitch, double distance, double fovY, double near, double far,
                                 double fitAspect) {
        var eye = target.plus(Vec3.of(0, Math.sin(pitch) * distance, Math.cos(pitch) * distance));
        return new Camera(eye, target, Vec3.UP, fovY, near, far, fitAspect);
    }

    /// This camera moved by `offset`, eye and target: a shake.
    public Camera moved(Vec3 offset) {
        return new Camera(eye.plus(offset), target.plus(offset), up, fovY, near, far, fitAspect);
    }

    /// The vertical field of view at `aspect`: [#fovY], or wider below [#fitAspect].
    public double fovY(double aspect) {
        if (fitAspect == 0 || aspect >= fitAspect) {
            return fovY;
        }
        return 2 * Math.atan(Math.tan(fovY / 2) * fitAspect / aspect);
    }

    public Mat4 view() {
        return Mat4.lookAt(eye, target, up);
    }

    public Mat4 projection(double aspect) {
        return Mat4.perspective(fovY(aspect), aspect, near, far);
    }

    /// World space to clip space.
    public Mat4 viewProjection(double aspect) {
        return projection(aspect).times(view());
    }

    /// The ray from the eye through the screen position `(fx, fy)`.
    public Ray ray(double fx, double fy, double aspect) {
        var inverse = viewProjection(aspect).inverse();
        var ndcX = (float) (2 * fx - 1);
        var ndcY = (float) (1 - 2 * fy);
        var nearPoint = inverse.project(new Vec3(ndcX, ndcY, 0));
        var farPoint = inverse.project(new Vec3(ndcX, ndcY, 1));
        return new Ray(nearPoint, farPoint.minus(nearPoint));
    }

    /// Where `point` lands on the screen, as fractions; outside 0..1 when it is off screen. The z is
    /// its depth, 0 at the near plane and 1 at the far.
    public Vec3 screen(Vec3 point, double aspect) {
        var ndc = viewProjection(aspect).project(point);
        return new Vec3((ndc.x() + 1) / 2, (1 - ndc.y()) / 2, ndc.z());
    }
}
