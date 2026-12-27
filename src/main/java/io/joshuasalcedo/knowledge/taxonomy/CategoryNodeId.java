package io.joshuasalcedo.knowledge.taxonomy;

import io.joshuasalcedo.knowledge.internal.Checks;

import java.util.UUID;

/**
 * Identifies a {@link CategoryNode}. Any text will do, such as {@code electronics} or a UUID.
 *
 * @param value the text
 */
public record CategoryNodeId(String value) {

    /**
     * Checks the text.
     *
     * @param value the text
     */
    public CategoryNodeId {
        value = Checks.text(value, "CategoryNodeId");
    }

    /**
     * Makes a new random id.
     *
     * @return the id
     */
    public static CategoryNodeId random() {
        return new CategoryNodeId(UUID.randomUUID().toString());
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
