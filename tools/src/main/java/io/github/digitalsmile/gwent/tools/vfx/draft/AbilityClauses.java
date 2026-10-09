package io.github.digitalsmile.gwent.tools.vfx.draft;

import io.github.digitalsmile.gwent.render.vfx.card.CardMoment;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/// A card's English ability text cut into the sentences of each moment (ADR 0140): "Deploy …" to
/// deploy, "Order …" to its Order, "Deathwish …" to its Deathwish, a turn's end or start or a Timer
/// to its tick. A sentence without a marker goes on with the one before it ("Bonded: Also …");
/// sentences before any marker ("Thrive.", "Zeal.") belong to none. A Scenario's deploy is its
/// Prologue alone.
public final class AbilityClauses {

    private static final Pattern SENTENCES = Pattern.compile("(?<=[.!])\\s+|\\R+");
    private static final Pattern TICK = Pattern.compile(
            "(?i)\\b(end|start) of (your|each|the) turn\\b|\\btimer\\b|\\bat the (end|start)\\b|\\bevery turn\\b");
    private static final Pattern DEATHWISH = Pattern.compile("\\bDeathwish\\b");
    private static final Pattern ORDER = Pattern.compile("\\bOrder\\b");
    private static final Pattern DEPLOY = Pattern.compile("\\bDeploy\\b");

    /// A Scenario's first chapter: what playing it does (its later chapters come with progress).
    private static final String PROLOGUE = "Prologue:";

    private final List<Sentence> sentences;

    private record Sentence(Optional<CardMoment> moment, String text) {
    }

    private AbilityClauses(List<Sentence> sentences) {
        this.sentences = List.copyOf(sentences);
    }

    /// The clauses of `text`.
    public static AbilityClauses of(String text) {
        var out = new ArrayList<Sentence>();
        Optional<CardMoment> current = Optional.empty();
        for (var sentence : SENTENCES.split(text.strip())) {
            if (sentence.isBlank()) {
                continue;
            }
            var marked = marker(sentence);
            if (marked.isPresent()) {
                current = marked;
            }
            out.add(new Sentence(current, sentence.strip()));
        }
        return new AbilityClauses(out);
    }

    /// The moment `sentence` names, if it names one; a Deathwish or an Order before a tick, a tick
    /// before a Deploy ("Deploy: … At the end of your turn" is a tick's set-up only when it says so).
    static Optional<CardMoment> marker(String sentence) {
        if (DEATHWISH.matcher(sentence).find()) {
            return Optional.of(CardMoment.DEATHWISH);
        }
        if (ORDER.matcher(sentence).find()) {
            return Optional.of(CardMoment.ORDER);
        }
        if (TICK.matcher(sentence).find()) {
            return Optional.of(CardMoment.TICK);
        }
        if (DEPLOY.matcher(sentence).find()) {
            return Optional.of(CardMoment.DEPLOY);
        }
        return Optional.empty();
    }

    /// Whether some sentence belongs to `moment`.
    public boolean has(CardMoment moment) {
        return sentences.stream().anyMatch(sentence -> sentence.moment().equals(Optional.of(moment)));
    }

    /// The sentences of `moment`, or the whole text when none is marked for it (a special's cast, a
    /// leader's ability, a passive gold unit).
    public String clause(CardMoment moment) {
        if (moment == CardMoment.DEPLOY) {
            var prologue = sentences.stream().map(Sentence::text).filter(text -> text.startsWith(PROLOGUE)).findFirst();
            if (prologue.isPresent()) {
                return prologue.get();
            }
        }
        var marked = sentences.stream().filter(sentence -> sentence.moment().equals(Optional.of(moment)))
                .map(Sentence::text).toList();
        return String.join(" ", marked.isEmpty() ? sentences.stream().map(Sentence::text).toList() : marked);
    }
}
