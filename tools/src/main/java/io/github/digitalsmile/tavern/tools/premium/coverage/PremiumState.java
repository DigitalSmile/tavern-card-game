package io.github.digitalsmile.tavern.tools.premium.coverage;

/// Where a card of a pool stands with its premium video (ADR 0146).
public enum PremiumState {

    /// Both streams and both posters baked and on disk: the card plays on the table and in the
    /// inspect view.
    BAKED("baked"),
    /// the card database has no premium video for it: the card shows its static art, nothing to do.
    NO_VIDEO("no video"),
    /// The grabber's index does not hold the card: grab it.
    NOT_GRABBED("not grabbed"),
    /// The video is grabbed, the bake has no entry without an error: bake it.
    NOT_BAKED("not baked"),
    /// The bake's entry names a stream or poster that is not on disk: bake it again.
    INCOMPLETE("incomplete");

    private final String words;

    PremiumState(String words) {
        this.words = words;
    }

    /// Whether the card still needs the grabber or the baker.
    public boolean todo() {
        return switch (this) {
            case BAKED, NO_VIDEO -> false;
            case NOT_GRABBED, NOT_BAKED, INCOMPLETE -> true;
        };
    }

    /// The state as the report writes it.
    public String words() {
        return words;
    }
}
