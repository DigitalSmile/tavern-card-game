package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.anim.CardPose;
import io.github.digitalsmile.tavern.render.card.CardInstance;
import io.github.digitalsmile.tavern.render.math.Ray;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.pick.Picker;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Predicate;

/// Which of a scene's cards a ray picks, from one reading of the scene (ADR 0079, ADR 0083, ADR 0084).
///
/// The cards resting in the player's hand are picked by their slots at rest, as if nothing were
/// hovered: a card is hovered when the pointer comes onto its slot. The `kept` card, the hovered one,
/// keeps the hover while the ray meets it as drawn or on its own slot. Everything else is picked
/// where it is drawn.
///
/// @param cards  the scene's cards
/// @param live   their instances where they are drawn, in `cards` order
/// @param rest   where each card belongs with nothing hovered, by key
/// @param inSlot whether a card rests in the player's hand, picked by its slot
record ScenePicker(List<SceneCard> cards, List<CardInstance> live, Map<Integer, CardPose> rest,
                   Predicate<SceneCard> inSlot) {

    /// The card `ray` picks, keeping `kept` as the hovered card is kept; empty for none.
    Optional<SceneCard> pick(Ray ray, OptionalInt kept) {
        for (int i = 0; i < cards.size(); i++) {
            var card = cards.get(i);
            if (kept.equals(OptionalInt.of(card.key())) && inSlot.test(card)) {
                var own = List.of(live.get(i), new CardInstance(rest.get(card.key()).matrix(), card.look(), 0, 0));
                if (Picker.pick(ray, own).isPresent()) {
                    return Optional.of(card);
                }
            }
        }
        var slots = new ArrayList<CardInstance>();
        var slotCards = new ArrayList<Integer>();
        var drawn = new ArrayList<CardInstance>();
        var drawnCards = new ArrayList<Integer>();
        for (int i = 0; i < cards.size(); i++) {
            var card = cards.get(i);
            int key = card.key();
            if (inSlot.test(card)) {
                slots.add(new CardInstance(rest.get(key).matrix(), card.look(), 0, 0));
                slotCards.add(i);
                if (!kept.equals(OptionalInt.of(key))) {
                    continue;
                }
            }
            drawn.add(live.get(i));
            drawnCards.add(i);
        }
        var slot = Picker.pick(ray, slots);
        if (slot.isPresent()) {
            return Optional.of(cards.get(slotCards.get(slot.get().index())));
        }
        return Picker.pick(ray, drawn).map(hit -> cards.get(drawnCards.get(hit.index())));
    }

    /// Where `ray` meets the play surface (y = 0), or empty when it looks above the horizon.
    static Optional<Vec3> surface(Ray ray) {
        if (ray.direction().y() >= 0) {
            return Optional.empty();
        }
        return Optional.of(ray.at(-ray.origin().y() / ray.direction().y()));
    }
}
