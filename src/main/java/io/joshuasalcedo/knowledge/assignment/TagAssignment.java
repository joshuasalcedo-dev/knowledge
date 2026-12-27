package io.joshuasalcedo.knowledge.assignment;

import io.joshuasalcedo.knowledge.internal.Checks;
import io.joshuasalcedo.knowledge.KnowledgeException;
import io.joshuasalcedo.knowledge.KnowledgeException.Reason;
import io.joshuasalcedo.knowledge.taxonomy.Target;

import java.time.Instant;

import org.jspecify.annotations.Nullable;

/**
 * That a category, tag or term was given to something: by whom, how sure they were, and whether a person agreed.
 *
 * <p>What it was given to is not in here. The application keeps that beside it, so it can be anything.
 *
 * @param target     what was given
 * @param source     who or what said it
 * @param confidence how sure they were, from 0 to 1
 * @param review     whether it counts
 * @param assignedAt when it was said
 * @param reviewedBy the person who decided, or {@code null} if nobody did
 * @param reviewedAt when they decided, or {@code null} if nobody did
 * @param reviewNote why they said no, or {@code null} if they did not
 */
public record TagAssignment(
        Target target,
        AssignmentSource source,
        double confidence,
        ReviewStatus review,
        Instant assignedAt,
        @Nullable String reviewedBy,
        @Nullable Instant reviewedAt,
        @Nullable String reviewNote) {

    /**
     * Checks the values.
     *
     * @param target     what was given
     * @param source     who or what said it
     * @param confidence how sure they were, from 0 to 1
     * @param review     whether it counts
     * @param assignedAt when it was said
     * @param reviewedBy the person who decided; always there once rejected
     * @param reviewedAt when they decided; there exactly if somebody did
     * @param reviewNote why they said no; there exactly if rejected
     */
    public TagAssignment {
        Checks.present(target, "target");
        Checks.present(source, "source");
        // Written so that NaN is refused too.
        Checks.that(confidence >= 0 && confidence <= 1, "confidence must be from 0 to 1");
        Checks.present(review, "review");
        Checks.present(assignedAt, "assignedAt");
        reviewedBy = reviewedBy == null ? null : Checks.text(reviewedBy, "reviewedBy");
        reviewNote = reviewNote == null ? null : Checks.text(reviewNote, "reviewNote");
        Checks.that((reviewedBy == null) == (reviewedAt == null), "reviewedBy and reviewedAt belong together");
        Checks.that(review != ReviewStatus.NEEDS_REVIEW || (reviewedBy == null && source != AssignmentSource.MANUAL),
                "what a person said or decided needs no review");
        Checks.that(review != ReviewStatus.REJECTED || reviewedBy != null, "only a person can reject");
        Checks.that((review == ReviewStatus.REJECTED) == (reviewNote != null),
                "a note says why something was rejected, and only that");
    }

    /**
     * What a person said. It counts at once.
     *
     * @param target what was given
     * @param now    when
     * @return the assignment
     */
    public static TagAssignment manual(Target target, Instant now) {
        return new TagAssignment(target, AssignmentSource.MANUAL, 1, ReviewStatus.APPROVED, now, null, null, null);
    }

    /**
     * What a rule or an AI thinks. It counts only after a person agreed.
     *
     * @param target     what was given
     * @param source     who or what said it, but not a person
     * @param confidence how sure they were, from 0 to 1
     * @param now        when
     * @return the assignment
     */
    public static TagAssignment suggestion(Target target, AssignmentSource source, double confidence, Instant now) {
        return new TagAssignment(target, source, confidence, ReviewStatus.NEEDS_REVIEW, now, null, null, null);
    }

    /**
     * Says yes to a suggestion.
     *
     * @param person who says it
     * @param now    when
     * @return the approved assignment
     * @throws KnowledgeException if it does not need a review
     */
    public TagAssignment approve(String person, Instant now) {
        if (review != ReviewStatus.NEEDS_REVIEW) {
            throw new KnowledgeException(Reason.WRONG_STATE, "it is already " + review);
        }
        return new TagAssignment(target, source, confidence, ReviewStatus.APPROVED, assignedAt, person, now, null);
    }

    /**
     * Says no, to a suggestion or to something that counted until now.
     *
     * @param person who says it
     * @param why    why not
     * @param now    when
     * @return the rejected assignment
     * @throws KnowledgeException if it was rejected before, or the reason is blank
     */
    public TagAssignment reject(String person, String why, Instant now) {
        if (review == ReviewStatus.REJECTED) {
            throw new KnowledgeException(Reason.WRONG_STATE, "it is already " + review);
        }
        return new TagAssignment(target, source, confidence, ReviewStatus.REJECTED, assignedAt, person, now, why);
    }

    /**
     * Returns whether it counts.
     *
     * @return whether it was approved
     */
    public boolean counts() {
        return review == ReviewStatus.APPROVED;
    }
}
