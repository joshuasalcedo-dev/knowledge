package io.joshuasalcedo.knowledge.internal;

import io.joshuasalcedo.knowledge.KnowledgeException;
import io.joshuasalcedo.knowledge.KnowledgeException.Reason;

import org.jspecify.annotations.Nullable;

/** The checks that the records of this library make when they are created. */
public final class Checks {

    private Checks() {
    }

    /**
     * Refuses a missing value.
     *
     * @param <T>   the type of the value
     * @param value the value
     * @param name  what the value is called, for the message
     * @return the value
     * @throws KnowledgeException if the value is {@code null}
     */
    public static <T> T present(@Nullable T value, String name) {
        if (value == null) {
            throw new KnowledgeException(Reason.INVALID, name + " must not be null");
        }
        return value;
    }

    /**
     * Refuses a missing or blank text.
     *
     * @param value the text
     * @param name  what the text is called, for the message
     * @return the text without spaces around it
     * @throws KnowledgeException if the text is {@code null} or blank
     */
    public static String text(@Nullable String value, String name) {
        String text = present(value, name).strip();
        that(!text.isEmpty(), name + " must not be blank");
        return text;
    }

    /**
     * Refuses a condition that does not hold.
     *
     * @param holds whether the rule holds
     * @param rule  the rule, for the message
     * @throws KnowledgeException if the rule does not hold
     */
    public static void that(boolean holds, String rule) {
        if (!holds) {
            throw new KnowledgeException(Reason.INVALID, rule);
        }
    }
}
