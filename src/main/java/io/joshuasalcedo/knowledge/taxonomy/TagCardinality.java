package io.joshuasalcedo.knowledge.taxonomy;

/** How many tags of one facet something can have. */
public enum TagCardinality {
    /** At most one, such as a hair color. */
    SINGLE,
    /** Any number, such as hobbies. */
    MULTIPLE
}
