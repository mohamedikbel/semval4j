package io.semval4j.core.exception;

import io.semval4j.core.model.FailureCategory;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/**
 * Raised when a Decision Model provider call fails or returns an unusable
 * answer. Provider SDK exceptions are always wrapped in this type so that
 * application code never sees provider-specific classes.
 *
 * <p>This is a <strong>technical</strong> failure: it says nothing about the
 * semantic validity of the input. {@link #category()} classifies it so that
 * applications can map it (for example HTTP 503 for {@code UNAVAILABLE}) and the
 * engine can decide whether a retry is safe. Messages never contain the
 * semantic state, provider payloads or credentials.
 */
public class SemValProviderException extends SemValException {

    private final FailureCategory category;
    private final Duration retryAfter;

    /** Creates an unclassified ({@link FailureCategory#UNKNOWN}) provider failure. */
    public SemValProviderException(String message) {
        this(message, FailureCategory.UNKNOWN, null, null);
    }

    /** Creates an unclassified ({@link FailureCategory#UNKNOWN}) provider failure. */
    public SemValProviderException(String message, Throwable cause) {
        this(message, FailureCategory.UNKNOWN, null, cause);
    }

    /** Creates a classified provider failure. */
    public SemValProviderException(String message, FailureCategory category) {
        this(message, category, null, null);
    }

    /** Creates a classified provider failure. */
    public SemValProviderException(String message, FailureCategory category, Throwable cause) {
        this(message, category, null, cause);
    }

    /**
     * Creates a classified provider failure with a provider-supplied retry hint.
     *
     * @param message    safe message, without payload data
     * @param category   failure category, never {@code null}
     * @param retryAfter delay requested by the provider before retrying, may be {@code null}
     * @param cause      underlying cause, may be {@code null}
     */
    public SemValProviderException(String message, FailureCategory category, Duration retryAfter, Throwable cause) {
        super(message, cause);
        this.category = Objects.requireNonNull(category, "category must not be null");
        if (retryAfter != null && retryAfter.isNegative()) {
            throw new IllegalArgumentException("retryAfter must not be negative");
        }
        this.retryAfter = retryAfter;
    }

    /** @return the failure category, never {@code null} */
    public FailureCategory category() {
        return category;
    }

    /** @return the delay requested by the provider before a new attempt, if any */
    public Optional<Duration> retryAfter() {
        return Optional.ofNullable(retryAfter);
    }

    /** @return whether a new identical attempt may succeed */
    public boolean isRetryable() {
        return category.isRetryable();
    }
}
