package io.github.digitalsmile.tavern.app.premium;

import dev.goldberry.media.picture.Picture;
import dev.goldberry.media.picture.VideoPicture;

import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// A [VideoDecoder] for the tests: what it was told, and a picture of its own once it is opened and
/// [#decode]d.
final class FakeDecoder implements VideoDecoder {

    final List<Path> opened = new ArrayList<>();
    boolean paused;
    boolean closed;
    private Optional<Picture> shown = Optional.empty();

    @Override
    public void open(Path stream) {
        opened.add(stream);
        paused = false;
        shown = Optional.empty();
    }

    /// A new picture arrives.
    void decode() {
        shown = Optional.of(new VideoPicture(2, 2, 8, ByteBuffer.allocateDirect(16), opened.size()));
    }

    @Override
    public void pause() {
        paused = true;
    }

    @Override
    public Optional<Picture> shown() {
        return shown;
    }

    @Override
    public void close() {
        closed = true;
    }
}
