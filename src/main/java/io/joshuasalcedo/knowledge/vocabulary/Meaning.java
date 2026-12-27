package io.joshuasalcedo.knowledge.vocabulary;

import io.joshuasalcedo.knowledge.internal.Checks;
import io.joshuasalcedo.knowledge.taxonomy.Target;

import java.util.List;

/**
 * What a word means in a {@link Vocabulary}.
 *
 * @param clarity how clear it is
 * @param targets what it means; empty if it is unknown or means nothing
 */
public record Meaning(Clarity clarity, List<Target> targets) {

    /** How clear the meaning of a word is. */
    public enum Clarity {
        /** Nobody said what it means yet. */
        UNKNOWN,
        /** Somebody decided that it means nothing. */
        NOTHING,
        /** It means one thing, or at most one of each kind: a category, a tag and a term. */
        CLEAR,
        /** It could mean several things of the same kind, so a person has to choose. */
        UNCLEAR
    }

    /**
     * Checks the values.
     *
     * @param clarity how clear it is
     * @param targets what it means
     */
    public Meaning {
        Checks.present(clarity, "clarity");
        targets = List.copyOf(targets);
        Checks.that(targets.isEmpty() == (clarity == Clarity.UNKNOWN || clarity == Clarity.NOTHING),
                "only a word that is clear or unclear has targets");
    }

    /**
     * Returns whether somebody already said something about the word, even if it means nothing.
     *
     * @return whether it is known
     */
    public boolean isKnown() {
        return clarity != Clarity.UNKNOWN;
    }
}
