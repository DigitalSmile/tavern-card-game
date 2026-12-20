package io.github.digitalsmile.tavern.render.light;

import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.math.Mat4;
import io.github.digitalsmile.tavern.render.math.Vec3;

import java.util.Objects;

/// What the key light's shadow map sees (ADR 0052): an orthographic view along the light that holds
/// a world-space box, the board with its hands, piles and frame and everything lifted over it.
///
/// @param view       world space to the light's view space
/// @param projection the light's view space to clip space (depth 0..1 across the box)
public record ShadowFrustum(Mat4 view, Mat4 projection) {

    /// How far across the shadows reach: past the right column's signs at 16:9.
    static final float SIGNS_X = 6.8f;

    /// The box the board's shadows fall in, from below the frame's slab to above a dragged card, and
    /// across to the signs' column at 16:9 (ADR 0056).
    public static final Vec3 BOARD_MIN = new Vec3(-SIGNS_X, -0.4f, BoardLayout.OPPONENT_HAND_Z - 0.9f);
    public static final Vec3 BOARD_MAX = new Vec3(SIGNS_X, 1.8f, BoardLayout.HAND_Z + 0.9f);

    public ShadowFrustum {
        Objects.requireNonNull(view, "view");
        Objects.requireNonNull(projection, "projection");
    }

    /// The board's frustum for a light towards `toLight`.
    public static ShadowFrustum board(Vec3 toLight) {
        return covering(toLight, BOARD_MIN, BOARD_MAX);
    }

    /// The tightest frustum along `toLight` that holds the box from `min` to `max`.
    public static ShadowFrustum covering(Vec3 toLight, Vec3 min, Vec3 max) {
        var centre = min.plus(max).times(0.5f);
        float radius = max.minus(min).length() / 2;
        var eye = centre.plus(toLight.normalized().times(2 * radius));
        var up = Math.abs(toLight.normalized().y()) > 0.99f ? Vec3.of(0, 0, -1) : Vec3.of(0, 1, 0);
        var view = Mat4.lookAt(eye, centre, up);
        float minX = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxZ = Float.NEGATIVE_INFINITY;
        for (int corner = 0; corner < 8; corner++) {
            var point = view.transformPoint(new Vec3((corner & 1) == 0 ? min.x() : max.x(),
                    (corner & 2) == 0 ? min.y() : max.y(), (corner & 4) == 0 ? min.z() : max.z()));
            minX = Math.min(minX, point.x());
            maxX = Math.max(maxX, point.x());
            minY = Math.min(minY, point.y());
            maxY = Math.max(maxY, point.y());
            minZ = Math.min(minZ, point.z());
            maxZ = Math.max(maxZ, point.z());
        }
        // The eye looks down its -z: the box lies between -maxZ and -minZ in front of it.
        return new ShadowFrustum(view, Mat4.orthographic(minX, maxX, minY, maxY, -maxZ, -minZ));
    }

    /// World space to the shadow map's clip space.
    public Mat4 viewProjection() {
        return projection.times(view);
    }
}
