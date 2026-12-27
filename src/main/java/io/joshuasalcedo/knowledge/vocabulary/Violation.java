package io.joshuasalcedo.knowledge.vocabulary;

import io.joshuasalcedo.knowledge.internal.Checks;
import io.joshuasalcedo.knowledge.taxonomy.Target;

/**
 * One reason why something can't be given to anything.
 *
 * @param rule    the rule that it breaks
 * @param target  what breaks it
 * @param message the reason in words
 */
public record Violation(Rule rule, Target target, String message) {

    /** The rules that {@link Vocabulary#check} knows. */
    public enum Rule {
        /** It is not in the vocabulary. */
        UNKNOWN,
        /** The category has others below it. */
        NOT_A_LEAF,
        /** The tag is out of use, and there is none to use instead. */
        RETIRED,
        /** The term is not approved. */
        NOT_APPROVED,
        /** The facet allows one tag only. */
        ONE_TAG_ONLY
    }

    /**
     * Checks the values.
     *
     * @param rule    the rule that it breaks
     * @param target  what breaks it
     * @param message the reason in words
     */
    public Violation {
        Checks.present(rule, "rule");
        Checks.present(target, "target");
        message = Checks.text(message, "message");
    }
}
