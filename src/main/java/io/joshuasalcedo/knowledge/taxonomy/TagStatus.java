package io.joshuasalcedo.knowledge.taxonomy;

/** Where a {@link StandardizedTag} is in its life. A tag leaves {@link #ACTIVE} once and never comes back. */
public enum TagStatus {
    /** In use. */
    ACTIVE,
    /** No longer in use. It can name the tag to use instead. */
    DEPRECATED,
    /** The same as another tag, which is used instead. */
    MERGED
}
