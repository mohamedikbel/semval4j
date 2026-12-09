package io.semval4j.core.model;

/**
 * Application-facing summary of a {@link SemanticValidationReport}.
 */
public enum SemanticVerdict {

    /** Evaluation completed and every rule passed after applying its uncertainty policy. */
    ACCEPTED,

    /** Evaluation completed and at least one rule failed (INVALID, or UNCERTAIN with policy FAIL). */
    REJECTED,

    /**
     * Evaluation completed, no rule was rejected, but at least one rule is UNCERTAIN with policy
     * {@code ERROR}: the library refuses to decide and the application should route the input to
     * human review (or treat it as it sees fit).
     */
    REVIEW_REQUIRED,

    /** No semantic judgement exists: the evaluation was skipped or failed for technical reasons. */
    NOT_EVALUATED
}
