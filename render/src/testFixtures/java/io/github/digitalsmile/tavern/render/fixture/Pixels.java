package io.github.digitalsmile.tavern.render.fixture;

/// The channels and brightness of a pixel of a rendered picture, packed as `0xAARRGGBB`, each from 0 to 255.
public final class Pixels {

    private Pixels() {
    }

    public static int red(int argb) {
        return argb >>> 16 & 0xFF;
    }

    public static int green(int argb) {
        return argb >>> 8 & 0xFF;
    }

    public static int blue(int argb) {
        return argb & 0xFF;
    }

    /// A rough luminance in whole numbers: three tenths red, six tenths green and a tenth blue, rounded down.
    public static int luminance(int argb) {
        return (red(argb) * 3 + green(argb) * 6 + blue(argb)) / 10;
    }

    /// The Rec. 709 luminance, rounded.
    public static int luminance709(int argb) {
        return (int) Math.round(0.2126 * red(argb) + 0.7152 * green(argb) + 0.0722 * blue(argb));
    }
}
