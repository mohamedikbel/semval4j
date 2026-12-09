package io.semval4j.core.model;

/**
 * Safe, low-cardinality category of a technical failure. Suitable for logs,
 * metrics tags and HTTP mapping; never contains payload data.
 */
public enum FailureCategory {

    /** Provider call or evaluation deadline exceeded. Retryable. */
    TIMEOUT(true),

    /** Provider rate limit (for example HTTP 429). Retryable, possibly after a delay. */
    RATE_LIMITED(true),

    /** Provider unreachable or failing on its side (connection error, HTTP 5xx). Retryable. */
    UNAVAILABLE(true),

    /** Credentials rejected (HTTP 401/403). Not retryable. */
    AUTHENTICATION(false),

    /** Request refused by the provider (other HTTP 4xx, unexpected redirect). Not retryable. */
    BAD_REQUEST(false),

    /** Response missing, malformed, incomplete or inconsistent with the request. Not retryable. */
    INVALID_RESPONSE(false),

    /** Evaluation cancelled or thread interrupted. Not retryable. */
    CANCELLED(false),

    /** Local concurrency bound reached. Not retried within the same evaluation. */
    LOCAL_CAPACITY(false),

    /** Input exceeded a configured local limit. Not retryable. */
    INPUT_LIMIT(false),

    /** Unclassified failure. Not retryable. */
    UNKNOWN(false);

    private final boolean retryable;

    FailureCategory(boolean retryable) {
        this.retryable = retryable;
    }

    /** @return whether a new attempt may succeed without changing the request */
    public boolean isRetryable() {
        return retryable;
    }
}
