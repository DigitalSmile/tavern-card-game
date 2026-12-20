package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.deck.Deck;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.CUTTHROAT;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralThronebreakerCards.BOMB_HEAVER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralThronebreakerCards.COUNT_CALDWELL;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralThronebreakerCards.ELF_AND_ONION_SOUP;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralThronebreakerCards.EYCK_OF_DENESLE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralThronebreakerCards.GASCON;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralThronebreakerCards.GIMPY_GERWIN;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralThronebreakerCards.IVO_OF_BELHAVEN;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralThronebreakerCards.PRINCE_VILLEM;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralThronebreakerCards.STRAYS_OF_SPALLA;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralThronebreakerCards.XAVIER_LEMMENS;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.INFILTRATOR;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.NILFGAARDIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.FANGS_OF_THE_EMPIRE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardLeaderCards.ENSLAVE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.THIRSTY_DAME;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardStarterCards.ALBA_PIKEMAN;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardThronebreakerCards.ISBEL_OF_HAGGE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardThronebreakerCards.TRAHEAERN_VAR_VDYFFIR;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.BALLISTA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.FIELD_MEDIC;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.KAEDWENI_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.TRIDAM_INFANTRY;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsIronJudgmentCards.REDANIAN_KNIGHT;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsLeaderCards.ROYAL_INSPIRATION;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsThronebreakerCards.BLACK_RAYLA;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsThronebreakerCards.REYNARD_ODO;

/// Two legal decks built around the Thronebreaker set (ADR 0032), so that the
/// fuzzing batch exercises them. Both lead with the set's leader abilities and carry all six Neutral
/// cards of `NeutralThronebreakerCards` (Gimpy Gerwin, Elf and Onion Soup, Ivo of Belhaven, Gascon, Count Caldwell and
/// a pair of Strays of Spalla), the set's older Neutral cards (Eyck of Denesle, Prince Villem, Xavier
/// Lemmens, Bomb Heavers) and Cutthroats, so that Bonded copies feed Gascon.
///
/// Northern Realms "Lyria's Rebels" (Royal Inspiration): Reynard Odo, Black Rayla, and pairs of
/// Kaedweni Knights, Tridam Infantry, Redanian Knights, Field Medics and Ballistas; 26 cards (137 of
/// 166 provisions). Nilfgaard "Hagge's Spies" (Enslave): Isbel of Hagge, Traheaern var Vdyffir, and
/// pairs of Alba Pikemen, Nilfgaardian Knights, Infiltrators, Fangs of the Empire and Thirsty Dames;
/// 26 cards (145 of 165). Both with Tactical Advantage.
public final class ThronebreakerDecks {

    private static final List<Integer> NEUTRAL_PAIRS = List.of(STRAYS_OF_SPALLA, CUTTHROAT, BOMB_HEAVER);
    private static final List<Integer> NEUTRAL_GOLDS = List.of(GIMPY_GERWIN, ELF_AND_ONION_SOUP, IVO_OF_BELHAVEN, GASCON,
            COUNT_CALDWELL, EYCK_OF_DENESLE, PRINCE_VILLEM, XAVIER_LEMMENS);

    private static final Deck NORTHERN_REALMS = ScriptedDecks.deck(ROYAL_INSPIRATION, TACTICAL_ADVANTAGE,
            concat(NEUTRAL_PAIRS, List.of(KAEDWENI_KNIGHT, TRIDAM_INFANTRY, REDANIAN_KNIGHT, FIELD_MEDIC, BALLISTA)),
            concat(NEUTRAL_GOLDS, List.of(REYNARD_ODO, BLACK_RAYLA)));
    private static final Deck NILFGAARD = ScriptedDecks.deck(ENSLAVE, TACTICAL_ADVANTAGE,
            concat(NEUTRAL_PAIRS, List.of(ALBA_PIKEMAN, NILFGAARDIAN_KNIGHT, INFILTRATOR, FANGS_OF_THE_EMPIRE, THIRSTY_DAME)),
            concat(NEUTRAL_GOLDS, List.of(ISBEL_OF_HAGGE, TRAHEAERN_VAR_VDYFFIR)));

    private ThronebreakerDecks() {
    }

    public static Deck northernRealms() {
        return NORTHERN_REALMS;
    }

    public static Deck nilfgaard() {
        return NILFGAARD;
    }

    private static List<Integer> concat(List<Integer> first, List<Integer> second) {
        return Stream.concat(first.stream(), second.stream()).toList();
    }
}
