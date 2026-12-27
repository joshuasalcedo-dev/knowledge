package io.joshuasalcedo.knowledge.taxonomy;

import io.joshuasalcedo.knowledge.internal.Checks;

import java.util.UUID;

/**
 * Identifies a {@link FacetDefinition}. Any text will do, such as {@code hair-color} or a UUID.
 *
 * @param value the text
 */
public record FacetId(String value) {

    /**
     * Checks the text.
     *
     * @param value the text
     */
    public FacetId {
        value = Checks.text(value, "FacetId");
    }

    /**
     * Makes a new random id.
     *
     * @return the id
     */
    public static FacetId random() {
        return new FacetId(UUID.randomUUID().toString());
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
