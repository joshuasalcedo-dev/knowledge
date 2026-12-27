package io.joshuasalcedo.knowledge.assignment;

/** Whether a {@link TagAssignment} counts. */
public enum ReviewStatus {
    /** Only a suggestion until a person decides. */
    NEEDS_REVIEW,
    /** It counts. */
    APPROVED,
    /** A person said no, which is final. */
    REJECTED
}
