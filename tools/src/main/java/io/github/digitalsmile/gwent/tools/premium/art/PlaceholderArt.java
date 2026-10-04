package io.github.digitalsmile.gwent.tools.premium.art;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/// Recognises a static art that is really a faction card back: gwent.one serves one for cards
/// it has no art for (36 of the 1,268 premium cards in the 14.4.0 dump). Such a card has nothing
/// to align its video with, and the game has to take its still from the video.
///
/// Both pictures are reduced to a small grey thumbnail (area average) and compared by their mean
/// absolute difference. Measured on the full premium set: card backs differ from the nearest
/// grabbed card back by at most 11.1 grey levels, real art by at least 19.8; the cut-off lies
/// between.
public final class PlaceholderArt {

    /// Thumbnail size; the art's aspect (992:1424).
    static final int WIDTH = 32;
    static final int HEIGHT = 46;
    /// Mean absolute grey difference below which an art counts as a card back.
    public static final double MAX_DIFFERENCE = 15.0;

    private final List<float[]> cardBacks;

    private PlaceholderArt(List<float[]> cardBacks) {
        this.cardBacks = List.copyOf(cardBacks);
    }

    /// Compares with `cardBacks`.
    public static PlaceholderArt of(List<BufferedImage> cardBacks) {
        return new PlaceholderArt(cardBacks.stream().map(PlaceholderArt::thumbnail).toList());
    }

    /// The card backs the grabber stored in `dir` (`cardbacks/<faction>.png`); none when the
    /// directory is missing, so nothing counts as a placeholder.
    public static PlaceholderArt load(Path dir) throws IOException {
        var backs = new ArrayList<BufferedImage>();
        if (Files.isDirectory(dir)) {
            try (var files = Files.list(dir)) {
                for (var file : files.filter(f -> f.getFileName().toString().endsWith(".png")).sorted().toList()) {
                    var image = ImageIO.read(file.toFile());
                    if (image == null) {
                        throw new IOException("not a picture: " + file);
                    }
                    backs.add(image);
                }
            }
        }
        return of(backs);
    }

    public int cardBacks() {
        return cardBacks.size();
    }

    /// Whether `art` is one of the card backs.
    public boolean matches(BufferedImage art) {
        return !cardBacks.isEmpty() && difference(art) < MAX_DIFFERENCE;
    }

    /// Mean absolute grey difference to the nearest card back; infinite without card backs.
    public double difference(BufferedImage art) {
        var picture = thumbnail(art);
        double best = Double.POSITIVE_INFINITY;
        for (var back : cardBacks) {
            double sum = 0;
            for (int i = 0; i < picture.length; i++) {
                sum += Math.abs(picture[i] - back[i]);
            }
            best = Math.min(best, sum / picture.length);
        }
        return best;
    }

    /// `image` averaged over a `WIDTH × HEIGHT` grid of boxes, as Rec. 601 grey.
    static float[] thumbnail(BufferedImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        var sums = new double[WIDTH * HEIGHT];
        var counts = new int[WIDTH * HEIGHT];
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            image.getRGB(0, y, w, 1, row, 0, w);
            int cellRow = y * HEIGHT / h * WIDTH;
            for (int x = 0; x < w; x++) {
                int p = row[x];
                int cell = cellRow + x * WIDTH / w;
                sums[cell] += 0.299 * ((p >> 16) & 0xff) + 0.587 * ((p >> 8) & 0xff) + 0.114 * (p & 0xff);
                counts[cell]++;
            }
        }
        var grey = new float[sums.length];
        for (int i = 0; i < grey.length; i++) {
            grey[i] = counts[i] == 0 ? 0 : (float) (sums[i] / counts[i]);
        }
        return grey;
    }
}
