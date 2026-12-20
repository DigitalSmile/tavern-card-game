package io.github.digitalsmile.tavern.render.video;

import io.github.digitalsmile.tavern.render.card.CardInstance;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.vfx.CardSurface;

import java.util.LinkedHashMap;
import java.util.List;

/// The table's [VideoWish]es (ADR 0072): one per video of the drawn cards that carry moving art (a
/// face-down card's look carries none), focused when the card is hovered or an effect plays on its
/// surface (frost aside, which a whole row wears), as near as its nearest copy.
public final class VideoWishes {

    /// Hover above which a card counts as looked at.
    static final float HOVERED = 0.5f;

    private VideoWishes() {
    }

    /// The wishes of `instances` seen from `eye`, in the instances' order.
    public static List<VideoWish> of(List<CardInstance> instances, Vec3 eye) {
        var wishes = new LinkedHashMap<Long, VideoWish>();
        for (var instance : instances) {
            var premium = instance.look().premium();
            if (!premium.present()) {
                continue;
            }
            boolean hovered = instance.hover() > HOVERED;
            boolean effect = !instance.surface().withFrost(0).equals(CardSurface.NONE);
            float distance = instance.model().transformPoint(Vec3.ZERO).minus(eye).length();
            wishes.merge(premium.video(), new VideoWish(premium.video(), hovered, effect, distance), VideoWish::merge);
        }
        return List.copyOf(wishes.values());
    }
}
