package io.github.digitalsmile.gwent.render.math;

import java.nio.ByteBuffer;
import java.util.Arrays;

/// A 4×4 float matrix, immutable, stored row-major: a point is a column multiplied on the right, and
/// the floats pushed to a shader are the rows in order, which HLSL reads as a `row_major float4x4`.
///
/// Clip space is SDL_GPU's: y up and depth from 0 at the near plane to 1 at the far plane
/// ([#perspective]).
public final class Mat4 {

    private static final Mat4 IDENTITY = new Mat4(new float[] {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1});

    private final float[] m;

    private Mat4(float[] m) {
        this.m = m;
    }

    /// A matrix of the 16 values, row by row.
    ///
    /// @throws IllegalArgumentException when there are not 16
    public static Mat4 ofRows(float... values) {
        if (values.length != 16) {
            throw new IllegalArgumentException("a 4x4 matrix has 16 values, not " + values.length);
        }
        return new Mat4(values.clone());
    }

    public static Mat4 identity() {
        return IDENTITY;
    }

    public static Mat4 translation(float x, float y, float z) {
        return new Mat4(new float[] {1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z, 0, 0, 0, 1});
    }

    public static Mat4 translation(Vec3 offset) {
        return translation(offset.x(), offset.y(), offset.z());
    }

    public static Mat4 scaling(float factor) {
        return new Mat4(new float[] {factor, 0, 0, 0, 0, factor, 0, 0, 0, 0, factor, 0, 0, 0, 0, 1});
    }

    /// A turn of `radians` about x, counter-clockwise looking down the axis towards the origin.
    public static Mat4 rotationX(double radians) {
        var c = (float) Math.cos(radians);
        var s = (float) Math.sin(radians);
        return new Mat4(new float[] {1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0, 0, 0, 0, 1});
    }

    public static Mat4 rotationY(double radians) {
        var c = (float) Math.cos(radians);
        var s = (float) Math.sin(radians);
        return new Mat4(new float[] {c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0, 0, 0, 0, 1});
    }

    public static Mat4 rotationZ(double radians) {
        var c = (float) Math.cos(radians);
        var s = (float) Math.sin(radians);
        return new Mat4(new float[] {c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1});
    }

    /// A right-handed perspective onto SDL_GPU's clip space: y up, depth 0 at `near` and 1 at `far`.
    ///
    /// @param fovY vertical field of view in radians
    public static Mat4 perspective(double fovY, double aspect, double near, double far) {
        if (!(near > 0 && far > near && aspect > 0 && fovY > 0 && fovY < Math.PI)) {
            throw new IllegalArgumentException(
                    "perspective(fovY=%s, aspect=%s, near=%s, far=%s)".formatted(fovY, aspect, near, far));
        }
        var f = (float) (1 / Math.tan(fovY / 2));
        var depth = (float) (far / (near - far));
        var offset = (float) (near * far / (near - far));
        return new Mat4(new float[] {f / (float) aspect, 0, 0, 0, 0, f, 0, 0, 0, 0, depth, offset, 0, 0, -1, 0});
    }

    /// A right-handed orthographic projection onto SDL_GPU's clip space: the view-space box from
    /// `left` to `right`, `bottom` to `top`, and `near` to `far` in front of the eye (down -z) maps to
    /// x and y in -1..1 and depth 0..1. A directional light's shadow map is seen through one.
    public static Mat4 orthographic(double left, double right, double bottom, double top, double near, double far) {
        if (!(right > left && top > bottom && far > near)) {
            throw new IllegalArgumentException("orthographic(%s, %s, %s, %s, %s, %s)"
                    .formatted(left, right, bottom, top, near, far));
        }
        return new Mat4(new float[] {
                (float) (2 / (right - left)), 0, 0, (float) (-(right + left) / (right - left)),
                0, (float) (2 / (top - bottom)), 0, (float) (-(top + bottom) / (top - bottom)),
                0, 0, (float) (-1 / (far - near)), (float) (-near / (far - near)),
                0, 0, 0, 1});
    }

    /// The view matrix of an eye at `eye` looking at `target`, right-handed: the eye looks down its
    /// own -z with `up` roughly its +y.
    ///
    /// @throws ArithmeticException when the eye is at the target or looks along `up`
    public static Mat4 lookAt(Vec3 eye, Vec3 target, Vec3 up) {
        var forward = target.minus(eye).normalized();
        var right = forward.cross(up).normalized();
        var trueUp = right.cross(forward);
        return new Mat4(new float[] {
                right.x(), right.y(), right.z(), -right.dot(eye),
                trueUp.x(), trueUp.y(), trueUp.z(), -trueUp.dot(eye),
                -forward.x(), -forward.y(), -forward.z(), forward.dot(eye),
                0, 0, 0, 1});
    }

    public float get(int row, int column) {
        return m[row * 4 + column];
    }

    /// `this × other`: `other` applies first.
    public Mat4 times(Mat4 other) {
        var out = new float[16];
        for (var row = 0; row < 4; row++) {
            for (var column = 0; column < 4; column++) {
                var sum = 0f;
                for (var k = 0; k < 4; k++) {
                    sum += m[row * 4 + k] * other.m[k * 4 + column];
                }
                out[row * 4 + column] = sum;
            }
        }
        return new Mat4(out);
    }

    /// The point `p` transformed, with w taken as 1 and the result's w ignored: for affine matrices.
    public Vec3 transformPoint(Vec3 p) {
        return new Vec3(
                m[0] * p.x() + m[1] * p.y() + m[2] * p.z() + m[3],
                m[4] * p.x() + m[5] * p.y() + m[6] * p.z() + m[7],
                m[8] * p.x() + m[9] * p.y() + m[10] * p.z() + m[11]);
    }

    /// The direction `d` transformed: w taken as 0, so translation does not apply.
    public Vec3 transformDirection(Vec3 d) {
        return new Vec3(
                m[0] * d.x() + m[1] * d.y() + m[2] * d.z(),
                m[4] * d.x() + m[5] * d.y() + m[6] * d.z(),
                m[8] * d.x() + m[9] * d.y() + m[10] * d.z());
    }

    /// The point `p` transformed and divided by w: a clip-space matrix gives normalized device
    /// coordinates.
    public Vec3 project(Vec3 p) {
        var w = m[12] * p.x() + m[13] * p.y() + m[14] * p.z() + m[15];
        return transformPoint(p).times(1 / w);
    }

    /// The inverse.
    ///
    /// @throws ArithmeticException when the matrix is singular
    public Mat4 inverse() {
        var inv = new float[16];
        inv[0] = m[5] * m[10] * m[15] - m[5] * m[11] * m[14] - m[9] * m[6] * m[15]
                + m[9] * m[7] * m[14] + m[13] * m[6] * m[11] - m[13] * m[7] * m[10];
        inv[4] = -m[4] * m[10] * m[15] + m[4] * m[11] * m[14] + m[8] * m[6] * m[15]
                - m[8] * m[7] * m[14] - m[12] * m[6] * m[11] + m[12] * m[7] * m[10];
        inv[8] = m[4] * m[9] * m[15] - m[4] * m[11] * m[13] - m[8] * m[5] * m[15]
                + m[8] * m[7] * m[13] + m[12] * m[5] * m[11] - m[12] * m[7] * m[9];
        inv[12] = -m[4] * m[9] * m[14] + m[4] * m[10] * m[13] + m[8] * m[5] * m[14]
                - m[8] * m[6] * m[13] - m[12] * m[5] * m[10] + m[12] * m[6] * m[9];
        inv[1] = -m[1] * m[10] * m[15] + m[1] * m[11] * m[14] + m[9] * m[2] * m[15]
                - m[9] * m[3] * m[14] - m[13] * m[2] * m[11] + m[13] * m[3] * m[10];
        inv[5] = m[0] * m[10] * m[15] - m[0] * m[11] * m[14] - m[8] * m[2] * m[15]
                + m[8] * m[3] * m[14] + m[12] * m[2] * m[11] - m[12] * m[3] * m[10];
        inv[9] = -m[0] * m[9] * m[15] + m[0] * m[11] * m[13] + m[8] * m[1] * m[15]
                - m[8] * m[3] * m[13] - m[12] * m[1] * m[11] + m[12] * m[3] * m[9];
        inv[13] = m[0] * m[9] * m[14] - m[0] * m[10] * m[13] - m[8] * m[1] * m[14]
                + m[8] * m[2] * m[13] + m[12] * m[1] * m[10] - m[12] * m[2] * m[9];
        inv[2] = m[1] * m[6] * m[15] - m[1] * m[7] * m[14] - m[5] * m[2] * m[15]
                + m[5] * m[3] * m[14] + m[13] * m[2] * m[7] - m[13] * m[3] * m[6];
        inv[6] = -m[0] * m[6] * m[15] + m[0] * m[7] * m[14] + m[4] * m[2] * m[15]
                - m[4] * m[3] * m[14] - m[12] * m[2] * m[7] + m[12] * m[3] * m[6];
        inv[10] = m[0] * m[5] * m[15] - m[0] * m[7] * m[13] - m[4] * m[1] * m[15]
                + m[4] * m[3] * m[13] + m[12] * m[1] * m[7] - m[12] * m[3] * m[5];
        inv[14] = -m[0] * m[5] * m[14] + m[0] * m[6] * m[13] + m[4] * m[1] * m[14]
                - m[4] * m[2] * m[13] - m[12] * m[1] * m[6] + m[12] * m[2] * m[5];
        inv[3] = -m[1] * m[6] * m[11] + m[1] * m[7] * m[10] + m[5] * m[2] * m[11]
                - m[5] * m[3] * m[10] - m[9] * m[2] * m[7] + m[9] * m[3] * m[6];
        inv[7] = m[0] * m[6] * m[11] - m[0] * m[7] * m[10] - m[4] * m[2] * m[11]
                + m[4] * m[3] * m[10] + m[8] * m[2] * m[7] - m[8] * m[3] * m[6];
        inv[11] = -m[0] * m[5] * m[11] + m[0] * m[7] * m[9] + m[4] * m[1] * m[11]
                - m[4] * m[3] * m[9] - m[8] * m[1] * m[7] + m[8] * m[3] * m[5];
        inv[15] = m[0] * m[5] * m[10] - m[0] * m[6] * m[9] - m[4] * m[1] * m[10]
                + m[4] * m[2] * m[9] + m[8] * m[1] * m[6] - m[8] * m[2] * m[5];
        var determinant = m[0] * inv[0] + m[1] * inv[4] + m[2] * inv[8] + m[3] * inv[12];
        if (determinant == 0 || !Float.isFinite(determinant)) {
            throw new ArithmeticException("singular matrix");
        }
        var scale = 1 / determinant;
        for (var i = 0; i < 16; i++) {
            inv[i] *= scale;
        }
        return new Mat4(inv);
    }

    /// The 16 values, row by row; a copy.
    public float[] rows() {
        return m.clone();
    }

    /// Writes the first `count` rows (4 floats each) into `out` at its position.
    public void putRows(ByteBuffer out, int count) {
        if (count < 1 || count > 4) {
            throw new IllegalArgumentException("rows: " + count);
        }
        for (var i = 0; i < count * 4; i++) {
            out.putFloat(m[i]);
        }
    }

    /// Whether every value is within `tolerance` of `other`'s.
    public boolean near(Mat4 other, float tolerance) {
        for (var i = 0; i < 16; i++) {
            if (Math.abs(m[i] - other.m[i]) > tolerance) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Mat4 matrix && Arrays.equals(m, matrix.m);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(m);
    }

    @Override
    public String toString() {
        return "Mat4" + Arrays.toString(m);
    }
}
