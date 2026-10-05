package io.github.digitalsmile.gwent.render.camera;

import io.github.digitalsmile.gwent.render.math.Mat4;
import io.github.digitalsmile.gwent.render.math.Ray;
import io.github.digitalsmile.gwent.render.math.Vec3;

import java.util.Objects;

/// A perspective camera: where the eye is, what it looks at, and its lens.
///
/// Screen positions are fractions of the view, `(0, 0)` at the top left and `(1, 1)` at the bottom
/// right, as Goldberry's `PointerEvent.Local` reports them; the aspect is the view's width over its
/// height.
///
/// @param fovY vertical field of view in radians
public record Camera(Vec3 eye, Vec3 target, Vec3 up, double fovY, double near, double far) {

    public Camera {
        Objects.requireNonNull(eye, "eye");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(up, "up");
        if (!(near > 0 && far > near && fovY > 0 && fovY < Math.PI)) {
            throw new IllegalArgumentException("lens fovY=%s near=%s far=%s".formatted(fovY, near, far));
        }
    }

    /// A camera `distance` from `target`, raised `pitch` radians above the horizontal on the +z side
    /// (the player's), looking at it.
    public static Camera pitched(Vec3 target, double pitch, double distance, double fovY, double near, double far) {
        var eye = target.plus(Vec3.of(0, Math.sin(pitch) * distance, Math.cos(pitch) * distance));
        return new Camera(eye, target, Vec3.UP, fovY, near, far);
    }

    public Mat4 view() {
        return Mat4.lookAt(eye, target, up);
    }

    public Mat4 projection(double aspect) {
        return Mat4.perspective(fovY, aspect, near, far);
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
