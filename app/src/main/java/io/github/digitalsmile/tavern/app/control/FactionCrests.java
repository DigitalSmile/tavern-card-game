package io.github.digitalsmile.tavern.app.control;

import io.github.digitalsmile.tavern.app.art.MenuArt;
import io.github.digitalsmile.tavern.app.control.CrestPicker.Crest;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/// The factions as [CrestPicker] crests (ADR 0189), their emblems from [MenuArt].
public final class FactionCrests {

    private FactionCrests() {
    }

    /// A crest for each of `factions`: its id by `id`, its name by `names`.
    public static List<Crest<Faction>> of(List<Faction> factions, Function<Faction, String> id,
                                          Function<Faction, String> names, MenuArt art) {
        return factions.stream().map(faction -> new Crest<>(faction, id.apply(faction), names.apply(faction),
                art.crest(faction))).toList();
    }

    /// "Any" first, under the neutral emblem, then a crest for each of `factions`: a filter that may let every
    /// faction through.
    public static List<Crest<Optional<Faction>>> withAny(String any, List<Faction> factions,
                                                         Function<Optional<Faction>, String> id,
                                                         Function<Faction, String> names, MenuArt art) {
        var crests = new ArrayList<Crest<Optional<Faction>>>();
        crests.add(new Crest<>(Optional.empty(), id.apply(Optional.empty()), any, art.crest(Faction.NEUTRAL)));
        for (var faction : factions) {
            crests.add(new Crest<>(Optional.of(faction), id.apply(Optional.of(faction)), names.apply(faction),
                    art.crest(faction)));
        }
        return crests;
    }
}
