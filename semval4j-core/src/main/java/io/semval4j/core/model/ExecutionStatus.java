package io.semval4j.core.model;

/**
 * Whether a semantic evaluation could be carried out, independently of what
 * the Decision Model concluded.
 *
 * <p>Only {@link #COMPLETED} carries semantic results. Every other status
 * means <em>no semantic judgement exists</em>: it must never be read as
 * "the input is invalid".
 */
public enum ExecutionStatus {

    /** The provider answered every rule; results are available. */
    COMPLETED,

    /** Evaluation deliberately not performed (for example deterministic-first after structural violations). */
    SKIPPED,

    /** The provider failed or returned an unusable response. */
    PROVIDER_ERROR,

    /** The provider call or the overall evaluation deadline timed out. */
    TIMEOUT,

    /** The provider, or a local concurrency bound, asked the caller to slow down. */
    RATE_LIMITED,

    /** The evaluation was cancelled or its thread interrupted. */
    CANCELLED,

    /** A local resource or cost limit refused the evaluation before any provider call. */
    LIMIT_EXCEEDED
}
