package io.joshuasalcedo.knowledge.ownership;

import io.joshuasalcedo.knowledge.internal.Checks;

import java.util.UUID;

/**
 * Identifies an owner, such as an organization or a tenant. Any text will do, such as {@code acme} or a UUID.
 *
 * @param value the text
 */
public record OwnerId(String value) {

    /**
     * Checks the text.
     *
     * @param value the text
     */
    public OwnerId {
        value = Checks.text(value, "OwnerId");
    }

    /**
     * Makes a new random id.
     *
     * @return the id
     */
    public static OwnerId random() {
        return new OwnerId(UUID.randomUUID().toString());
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
