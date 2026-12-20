package io.github.digitalsmile.tavern.app.premium;

import dev.goldberry.media.MediaPlayer;
import dev.goldberry.media.audio.SilentAudioSink;
import dev.goldberry.media.io.Source;
import dev.goldberry.media.picture.Picture;
import dev.goldberry.media.picture.PictureForm;

import java.nio.file.Path;
import java.util.Optional;

/// A [VideoDecoder] over Goldberry's [MediaPlayer] (ADR 0072): looping (GB-003), a silent sink (the
/// board streams have no sound), and pictures prepared as planes for the GPU's conversion.
public final class PlayerDecoder implements VideoDecoder {

    private final MediaPlayer player;
    private final MediaPlayer.Attachment view;

    public PlayerDecoder() {
        player = MediaPlayer.builder().sink(SilentAudioSink::new).looping(true).build();
        view = player.attachView(PictureForm.PLANES);
    }

    @Override
    public void open(Path stream) {
        player.open(Source.of(stream));
    }

    @Override
    public void pause() {
        player.pause();
    }

    @Override
    public Optional<Picture> shown() {
        return player.shownPicture();
    }

    @Override
    public void close() {
        view.close();
        player.close();
    }
}
