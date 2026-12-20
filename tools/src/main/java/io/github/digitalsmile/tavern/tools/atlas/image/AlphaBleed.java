package io.github.digitalsmile.tavern.tools.atlas.image;

/// Gives fully transparent pixels the colour of their visible neighbours, keeping their alpha at
/// zero. The atlases store straight (non-premultiplied) alpha; a linear filter that mixes a
/// visible pixel with a transparent black one would darken the edge, a bled one does not.
///
/// Each pass colours the transparent pixels next to a coloured one with the mean of those
/// neighbours (8-neighbourhood), so `passes` is how far the colour reaches.
public final class AlphaBleed {

    private AlphaBleed() {
    }

    public static void apply(Pixels pixels, int passes) {
        int w = pixels.width();
        int h = pixels.height();
        var argb = pixels.argb();
        var coloured = new boolean[argb.length];
        for (int i = 0; i < argb.length; i++) {
            coloured[i] = Pixels.alpha(argb[i]) != 0;
        }
        var next = new boolean[argb.length];
        for (int pass = 0; pass < passes; pass++) {
            System.arraycopy(coloured, 0, next, 0, coloured.length);
            boolean changed = false;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int i = y * w + x;
                    if (coloured[i]) {
                        continue;
                    }
                    int r = 0;
                    int g = 0;
                    int b = 0;
                    int n = 0;
                    for (int dy = -1; dy <= 1; dy++) {
                        int ny = y + dy;
                        if (ny < 0 || ny >= h) {
                            continue;
                        }
                        for (int dx = -1; dx <= 1; dx++) {
                            int nx = x + dx;
                            if (nx < 0 || nx >= w || !coloured[ny * w + nx]) {
                                continue;
                            }
                            int c = argb[ny * w + nx];
                            r += (c >>> 16) & 0xff;
                            g += (c >>> 8) & 0xff;
                            b += c & 0xff;
                            n++;
                        }
                    }
                    if (n > 0) {
                        argb[i] = (r / n) << 16 | (g / n) << 8 | (b / n);
                        next[i] = true;
                        changed = true;
                    }
                }
            }
            System.arraycopy(next, 0, coloured, 0, coloured.length);
            if (!changed) {
                return;
            }
        }
    }
}
