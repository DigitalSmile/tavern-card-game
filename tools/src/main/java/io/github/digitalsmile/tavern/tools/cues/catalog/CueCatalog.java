package io.github.digitalsmile.tavern.tools.cues.catalog;

import io.github.digitalsmile.tavern.audio.cue.Bus;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/// Every cue id the game plays apart from voice lines (design system 8.2, ADR 0041), expanded
/// from the rules' enums, so a new status, row effect or faction shows up as a cue the map lacks.
///
/// Expansions: `hit.<flavor>` over the VFX flavors (design system 6.1, physical split into steel,
/// arrow and siege); `status.<status>` over [Status] plus Bleeding and Vitality (counters in the
/// rules, statuses on screen); `row.<effect>.start` and `.loop` over [RowEffect];
/// `leader.<faction>`, `music.<faction>` and `amb.<faction>` over the factions with boards and
/// leaders (all but Neutral); `reward.<rarity>` over [Rarity].
public final class CueCatalog {

    /// VFX flavors, each with its own hit sound set (design system 6.1).
    public static final List<String> FLAVORS = List.of(
            "steel", "arrow", "siege", "fire", "frost", "lightning", "arcane", "poison", "blood", "nature");
    /// Counters the board shows as statuses.
    public static final List<String> COUNTER_STATUSES = List.of("bleeding", "vitality");

    private CueCatalog() {
    }

    public static List<ExpectedCue> expected() {
        var cues = new ArrayList<ExpectedCue>();
        add(cues, Bus.UI, "card.hover", "card.pickup");
        add(cues, Bus.SFX, "card.draw", "card.land.bronze", "card.land.gold", "card.flip");
        FLAVORS.forEach(flavor -> add(cues, Bus.SFX, "hit." + flavor));
        add(cues, Bus.SFX, "boost", "heal", "armor.up", "armor.break", "destroy", "banish", "spawn", "summon");
        for (var status : Status.values()) {
            add(cues, Bus.SFX, "status." + key(status));
        }
        COUNTER_STATUSES.forEach(status -> add(cues, Bus.SFX, "status." + status));
        for (var effect : RowEffect.values()) {
            add(cues, Bus.SFX, "row." + key(effect) + ".start", "row." + key(effect) + ".loop");
        }
        add(cues, Bus.SFX, "order");
        boardFactions().forEach(faction -> add(cues, Bus.SFX, "leader." + key(faction)));
        add(cues, Bus.SFX, "coin.toss", "turn.yours", "turn.theirs", "pass",
                "round.win", "round.lose", "round.draw", "match.win", "match.lose");
        for (var rarity : Rarity.values()) {
            add(cues, Bus.SFX, "reward." + key(rarity));
        }
        add(cues, Bus.UI, "ui.click", "ui.back", "ui.tab", "ui.error", "deck.add", "deck.remove");
        add(cues, Bus.MUSIC, "music.menu");
        boardFactions().forEach(faction -> add(cues, Bus.MUSIC, "music." + key(faction)));
        add(cues, Bus.MUSIC, "music.final-round");
        boardFactions().forEach(faction -> add(cues, Bus.AMBIENCE, "amb." + key(faction)));
        return List.copyOf(cues);
    }

    /// The factions with a board, a battle theme and leaders: all but Neutral.
    public static List<Faction> boardFactions() {
        return Arrays.stream(Faction.values()).filter(f -> f != Faction.NEUTRAL).toList();
    }

    private static void add(List<ExpectedCue> cues, Bus bus, String... ids) {
        for (var id : ids) {
            cues.add(new ExpectedCue(id, bus));
        }
    }

    private static String key(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
