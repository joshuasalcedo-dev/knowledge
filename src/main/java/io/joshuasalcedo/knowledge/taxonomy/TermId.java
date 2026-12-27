package io.joshuasalcedo.knowledge.taxonomy;

import io.joshuasalcedo.knowledge.internal.Checks;

import java.util.UUID;

/**
 * Identifies a {@link DomainTerm}. Any text will do, such as {@code rag} or a UUID.
 *
 * @param value the text
 */
public record TermId(String value) {

    /**
     * Checks the text.
     *
     * @param value the text
     */
    public TermId {
        value = Checks.text(value, "TermId");
    }

    /**
     * Makes a new random id.
     *
     * @return the id
     */
    public static TermId random() {
        return new TermId(UUID.randomUUID().toString());
    }

    /**
     * Returns the text alone.
     *
     * @return the text
     */
    @Override
    public String toString() {
        return value;
    }
}
