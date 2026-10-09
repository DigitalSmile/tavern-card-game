package io.github.digitalsmile.gwent.tools.vfx.draft;

import java.util.List;
import java.util.regex.Pattern;

/// Picks the [Motif] of an ability clause (ADR 0140): a hazard it names first, then the verb that
/// comes first in it. Words that only describe a unit ("takes damage", "damaged", "boosted",
/// "destroyed") are not verbs, nor is the play a trigger waits for ("Whenever you play a Dwarf, …"),
/// so they do not count; a Move to or from a deck, a hand or a graveyard
/// moves a card, not a unit on the board, so it is a draw.
public final class MotifReader {

    private record Cue(Pattern pattern, Motif motif) {
        static Cue of(String regex, Motif motif) {
            return new Cue(Pattern.compile("(?i)" + regex), motif);
        }
    }

    /// The hazards and the Boon, by name: they win over any verb ("Spawn Fog …" is fog).
    private static final List<Cue> HAZARDS = List.of(
            Cue.of("\\bblood moon\\b", Motif.BLOOD_MOON),
            Cue.of("\\bdragon's dream\\b|\\bcataclysm\\b", Motif.DREAM),
            Cue.of("\\bfrost\\b", Motif.FROST),
            Cue.of("\\bfog\\b", Motif.FOG),
            Cue.of("\\brain\\b", Motif.RAIN),
            Cue.of("\\bstorm\\b", Motif.STORM),
            Cue.of("\\bclear skies\\b|\\bclear (all )?hazards?\\b|\\bboon\\b", Motif.CLEAR));

    /// The verbs; at one place in the clause the earlier cue here wins.
    private static final List<Cue> VERBS = List.of(
            Cue.of("\\block\\b", Motif.LOCK),
            Cue.of("\\bpoison\\b", Motif.POISON),
            Cue.of("\\bbleeding\\b|\\bdrain\\b", Motif.BLEED),
            Cue.of("\\bseize\\b|\\bcharm\\b|\\bspying\\b", Motif.SEIZE),
            Cue.of("\\bbanish\\b|\\bgive\\b[^.]*\\bdoomed\\b", Motif.BANISH),
            Cue.of("\\bconsume\\b", Motif.CONSUME),
            Cue.of("\\bduel\\b|\\bclash\\b", Motif.DUEL),
            Cue.of("\\bdestroys?\\b", Motif.DESTROY),
            Cue.of("\\bpurify\\b|\\breset\\b", Motif.PURIFY),
            Cue.of("\\bshield\\b|\\barmor\\b|\\bresilience\\b", Motif.SHIELD),
            Cue.of("\\bheal\\b|\\bvitality\\b", Motif.HEAL),
            Cue.of("\\bdamages?\\b", Motif.STRIKE),
            Cue.of("\\bboost\\b|\\bstrengthen\\b", Motif.BOOST),
            Cue.of("\\bspawn\\b|\\bsummon\\b", Motif.SPAWN),
            Cue.of("\\btransform\\b|\\bset\\b[^.]*\\bpower\\b", Motif.TRANSFORM),
            Cue.of("\\btrigger\\b", Motif.RITUAL),
            Cue.of("\\bmove\\b(?![^.]*\\b(deck|graveyard|hand)\\b)", Motif.MOVE),
            Cue.of("\\bcreate\\b|\\bdraws?\\b|\\bplay\\b|\\breturn\\b|\\bswap\\b|\\bshuffle\\b|\\bdiscards?\\b"
                    + "|\\bmove\\b(?=[^.]*\\b(deck|graveyard|hand)\\b)", Motif.DRAW));

    /// Phrases where a verb's word only describes a unit.
    private static final Pattern DESCRIPTIONS = Pattern.compile(
            "(?i)\\b(takes?|took|dealt|deals?|taking) damage\\b|\\bdamage (it|they) (takes?|took)\\b|\\bby damage\\b"
                    + "|\\b(whenever|when|after|each time|if)\\b[^,.]*?\\bplays?\\b");
    /// What makes a damage hit many, said between "damage" and its amount: all, each, a row, split,
    /// random, several units or enemies.
    private static final Pattern MANY = Pattern.compile(
            "(?i)\\ball\\b|\\beach\\b|\\brows?\\b|\\bsplit\\b|\\brandom\\b|\\bunits\\b|\\benemies\\b|\\ballies\\b");
    /// How far after "damage" its targets are named.
    private static final int TARGETS = 48;

    private MotifReader() {
    }

    /// The motif of `clause`.
    public static Motif read(String clause) {
        for (var hazard : HAZARDS) {
            if (hazard.pattern().matcher(clause).find()) {
                return hazard.motif();
            }
        }
        var text = DESCRIPTIONS.matcher(clause).replaceAll(" ");
        int first = Integer.MAX_VALUE;
        var motif = Motif.PRESENCE;
        for (var verb : VERBS) {
            var matcher = verb.pattern().matcher(text);
            if (matcher.find() && matcher.start() < first) {
                first = matcher.start();
                motif = verb.motif();
            }
        }
        return motif == Motif.STRIKE && MANY.matcher(targets(text, first)).find() ? Motif.VOLLEY : motif;
    }

    /// The words naming a damage's targets: from "damage" to its amount (" by ") or the end of the
    /// phrase (a comma, a full stop), at most [#TARGETS] characters.
    static String targets(String text, int damage) {
        var window = text.substring(damage, Math.min(text.length(), damage + TARGETS));
        for (var end : new String[]{" by ", ",", "."}) {
            int at = window.indexOf(end);
            if (at >= 0) {
                window = window.substring(0, at);
            }
        }
        return window;
    }
}
