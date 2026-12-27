package io.joshuasalcedo.knowledge.assignment;

/** Who or what said something in a {@link TagAssignment}. */
public enum AssignmentSource {
    /** A person. */
    MANUAL,
    /** A fixed rule, such as a word that was found in a text. */
    RULE,
    /** An AI model. */
    LLM,
    /** An AI agent. */
    AGENT
}
