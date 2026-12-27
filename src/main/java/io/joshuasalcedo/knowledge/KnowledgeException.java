package io.joshuasalcedo.knowledge;

import java.util.List;
import java.util.Objects;

/** Thrown when a rule of the library is broken. It is unchecked; {@link #reason()} says which kind of rule. */
public class KnowledgeException extends RuntimeException {

    /** The kind of rule that was broken. */
    public enum Reason {
        /** A value is missing or malformed. */
        INVALID,
        /** The change is not possible in the state that the object is in. */
        WRONG_STATE,
        /** Somebody tried to change what belongs to somebody else, or to everybody. */
        NOT_OWNER,
        /** The parts of a vocabulary do not fit together. */
        BROKEN_VOCABULARY
    }

    /** The kind of rule that was broken. */
    private final Reason reason;
    /** Everything that was wrong. */
    private final List<String> problems;

    /**
     * Creates the exception for one problem.
     *
     * @param reason  the kind of rule that was broken
     * @param problem what was wrong
     */
    public KnowledgeException(Reason reason, String problem) {
        this(reason, List.of(problem));
    }

    /**
     * Creates the exception for everything that was wrong at once.
     *
     * @param reason   the kind of rule that was broken
     * @param problems what was wrong, one entry for each problem
     */
    public KnowledgeException(Reason reason, List<String> problems) {
        super(String.join("; ", problems));
        this.reason = Objects.requireNonNull(reason, "reason");
        this.problems = List.copyOf(problems);
    }

    /**
     * Returns the kind of rule that was broken.
     *
     * @return the reason
     */
    public Reason reason() {
        return reason;
    }

    /**
     * Returns everything that was wrong.
     *
     * @return the problems, never empty
     */
    public List<String> problems() {
        return problems;
    }
}
