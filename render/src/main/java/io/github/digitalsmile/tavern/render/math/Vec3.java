package io.github.digitalsmile.tavern.render.math;

/// A point or a direction in 3D, in floats as the GPU reads them (plan section 2: own math, no JOML).
///
/// The board's world space is right-handed with y up: the board lies in the xz plane, the player sits
/// at +z and the opponent at -z.
public record Vec3(float x, float y, float z) {

    public static final Vec3 ZERO = new Vec3(0, 0, 0);
    public static final Vec3 UP = new Vec3(0, 1, 0);

    public static Vec3 of(double x, double y, double z) {
        return new Vec3((float) x, (float) y, (float) z);
    }

    public Vec3 plus(Vec3 other) {
        return new Vec3(x + other.x, y + other.y, z + other.z);
    }

    public Vec3 minus(Vec3 other) {
        return new Vec3(x - other.x, y - other.y, z - other.z);
    }

    public Vec3 times(float factor) {
        return new Vec3(x * factor, y * factor, z * factor);
    }

    public float dot(Vec3 other) {
        return x * other.x + y * other.y + z * other.z;
    }

    public Vec3 cross(Vec3 other) {
        return new Vec3(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x);
    }

    public float length() {
        return (float) Math.sqrt(dot(this));
    }

    /// The same direction at length 1.
    ///
    /// @throws ArithmeticException for the zero vector, which has no direction
    public Vec3 normalized() {
        var length = length();
        if (length == 0) {
            throw new ArithmeticException("the zero vector has no direction");
        }
        return times(1 / length);
    }

    /// Whether every component is within `tolerance` of `other`'s.
    public boolean near(Vec3 other, float tolerance) {
        return Math.abs(x - other.x) <= tolerance && Math.abs(y - other.y) <= tolerance
                && Math.abs(z - other.z) <= tolerance;
    }
}
