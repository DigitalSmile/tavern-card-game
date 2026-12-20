package io.github.digitalsmile.tavern.render.menu;

import java.nio.file.Path;
import java.util.Objects;

/// One painted backdrop of the menus (ADR 0129): its picture and the mask that says what moves in it.
///
/// The mask is a quarter of the picture's size: red is how much of a pixel is flame (it sways and
/// glows), green how much of its light is the fire's (it flickers, and embers rise where it is
/// strong). Blue and alpha are unused.
///
/// @param key     `tavern-at-night`
/// @param name    `Tavern at night`
/// @param picture the painted picture
/// @param mask    its mask
public record Backdrop(String key, String name, Path picture, Path mask) {

    public Backdrop {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(picture, "picture");
        Objects.requireNonNull(mask, "mask");
    }
}
