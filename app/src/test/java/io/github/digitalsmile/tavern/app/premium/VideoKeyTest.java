package io.github.digitalsmile.tavern.app.premium;

import io.github.digitalsmile.tavern.app.card.face.FaceKey;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VideoKeyTest {

    @Test
    void aCardsVideoKeyIsNeverZeroNorAFaceKey() {
        long key = VideoKey.board(202148);
        assertNotEquals(0, key);
        assertEquals(202148, VideoKey.cardId(key));
        assertThrows(IllegalArgumentException.class, () -> FaceKey.of(key));
        assertThrows(IllegalArgumentException.class, () -> VideoKey.cardId(FaceKey.overlay(202148).code()));
        assertThrows(IllegalArgumentException.class, () -> VideoKey.board(-1));
    }
}
