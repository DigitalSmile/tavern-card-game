package io.github.digitalsmile.tavern.tools.palette.color;

/// Colour difference CIEDE2000 (Sharma, Wu and Dalal, 2005). About 1 is the smallest difference
/// most viewers notice side by side; the sampler flags tokens off by more than a threshold.
public final class DeltaE {

    private DeltaE() {
    }

    public static double ciede2000(Lab first, Lab second) {
        double c1 = Math.hypot(first.a(), first.b());
        double c2 = Math.hypot(second.a(), second.b());
        double cMean = (c1 + c2) / 2;
        double c7 = Math.pow(cMean, 7);
        double g = 0.5 * (1 - Math.sqrt(c7 / (c7 + Math.pow(25, 7))));
        double a1 = (1 + g) * first.a();
        double a2 = (1 + g) * second.a();
        double c1p = Math.hypot(a1, first.b());
        double c2p = Math.hypot(a2, second.b());
        double h1p = hue(first.b(), a1);
        double h2p = hue(second.b(), a2);

        double dL = second.l() - first.l();
        double dC = c2p - c1p;
        double dh = 0;
        if (c1p * c2p != 0) {
            dh = h2p - h1p;
            if (dh > 180) {
                dh -= 360;
            } else if (dh < -180) {
                dh += 360;
            }
        }
        double dH = 2 * Math.sqrt(c1p * c2p) * Math.sin(Math.toRadians(dh / 2));

        double lMean = (first.l() + second.l()) / 2;
        double cMeanP = (c1p + c2p) / 2;
        double hMean = h1p + h2p;
        if (c1p * c2p != 0) {
            if (Math.abs(h1p - h2p) <= 180) {
                hMean /= 2;
            } else if (h1p + h2p < 360) {
                hMean = (h1p + h2p + 360) / 2;
            } else {
                hMean = (h1p + h2p - 360) / 2;
            }
        }
        double t = 1 - 0.17 * Math.cos(Math.toRadians(hMean - 30)) + 0.24 * Math.cos(Math.toRadians(2 * hMean))
                + 0.32 * Math.cos(Math.toRadians(3 * hMean + 6)) - 0.20 * Math.cos(Math.toRadians(4 * hMean - 63));
        double dTheta = 30 * Math.exp(-Math.pow((hMean - 275) / 25, 2));
        double cMeanP7 = Math.pow(cMeanP, 7);
        double rC = 2 * Math.sqrt(cMeanP7 / (cMeanP7 + Math.pow(25, 7)));
        double lOffset = (lMean - 50) * (lMean - 50);
        double sL = 1 + 0.015 * lOffset / Math.sqrt(20 + lOffset);
        double sC = 1 + 0.045 * cMeanP;
        double sH = 1 + 0.015 * cMeanP * t;
        double rT = -Math.sin(Math.toRadians(2 * dTheta)) * rC;
        double l = dL / sL;
        double c = dC / sC;
        double h = dH / sH;
        return Math.sqrt(l * l + c * c + h * h + rT * c * h);
    }

    /// Between two sRGB values `0xRRGGBB`.
    public static double ciede2000(int rgb1, int rgb2) {
        return ciede2000(Lab.of(rgb1), Lab.of(rgb2));
    }

    private static double hue(double b, double a) {
        if (a == 0 && b == 0) {
            return 0;
        }
        double h = Math.toDegrees(Math.atan2(b, a));
        return h < 0 ? h + 360 : h;
    }
}
