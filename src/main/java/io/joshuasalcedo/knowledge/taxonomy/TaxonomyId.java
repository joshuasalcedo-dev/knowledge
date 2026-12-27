package io.joshuasalcedo.knowledge.taxonomy;

import io.joshuasalcedo.knowledge.internal.Checks;

import java.util.UUID;

/**
 * Identifies a {@link Taxonomy}. Any text will do, such as {@code products} or a UUID.
 *
 * @param value the text
 */
public record TaxonomyId(String value) {

    /**
     * Checks the text.
     *
     * @param value the text
     */
    public TaxonomyId {
        value = Checks.text(value, "TaxonomyId");
    }

    /**
     * Makes a new random id.
     *
     * @return the id
     */
    public static TaxonomyId random() {
        return new TaxonomyId(UUID.randomUUID().toString());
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
