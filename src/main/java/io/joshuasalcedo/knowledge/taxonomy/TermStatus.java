package io.joshuasalcedo.knowledge.taxonomy;

/** Where a {@link DomainTerm} is in its life. */
public enum TermStatus {
    /** Somebody suggested it. */
    PROPOSED,
    /** In use. */
    APPROVED,
    /** No longer in use. */
    RETIRED
}
