package io.semval4j.core.engine;

import io.semval4j.core.exception.SemValConfigurationException;

import java.time.Duration;
import java.util.Objects;

/**
 * Bounded retry, deadline and concurrency behaviour of the engine.
 *
 * <p>Retries happen only for failures whose category is retryable
 * ({@code TIMEOUT}, {@code RATE_LIMITED}, {@code UNAVAILABLE}). Semantic outcomes,
 * configuration errors and invalid responses are never retried. Back-off is
 * exponential with full jitter. The {@code deadline} bounds the whole evaluation:
 * queueing for a concurrency permit, every attempt and every back-off pause.
 *
 * <p>Do not combine engine retries with retries inside a provider or a provider
 * decorator (for example a Resilience4j {@code Retry}): attempts would multiply.
 *
 * @param maxAttempts              total attempts including the first one, 1 to 10
 * @param initialBackoff           upper bound of the first back-off pause
 * @param maxBackoff               upper bound of any back-off pause; a provider {@code Retry-After}
 *                                 longer than this stops retrying
 * @param deadline                 overall time budget of one evaluation, {@code null} for none
 * @param maxConcurrentEvaluations maximum evaluations in flight per engine, 0 for unbounded
 * @param maxQueueWait             how long an evaluation may wait for a concurrency permit
 */
public record ResiliencePolicy(
        int maxAttempts,
        Duration initialBackoff,
        Duration maxBackoff,
        Duration deadline,
        int maxConcurrentEvaluations,
        Duration maxQueueWait) {

    private static final ResiliencePolicy NONE =
            new ResiliencePolicy(1, Duration.ZERO, Duration.ZERO, null, 0, Duration.ZERO);

    public ResiliencePolicy {
        if (maxAttempts < 1 || maxAttempts > 10) {
            throw new SemValConfigurationException("maxAttempts must be between 1 and 10, got " + maxAttempts);
        }
        initialBackoff = nonNegative(initialBackoff, "initialBackoff");
        maxBackoff = nonNegative(maxBackoff, "maxBackoff");
        maxQueueWait = nonNegative(maxQueueWait, "maxQueueWait");
        if (initialBackoff.compareTo(maxBackoff) > 0) {
            throw new SemValConfigurationException("initialBackoff must not exceed maxBackoff");
        }
        if (deadline != null && (deadline.isZero() || deadline.isNegative())) {
            throw new SemValConfigurationException("deadline must be positive when set");
        }
        if (maxConcurrentEvaluations < 0) {
            throw new SemValConfigurationException("maxConcurrentEvaluations must be >= 0 (0 = unbounded)");
        }
    }

    /** @return one attempt, no deadline, no concurrency bound: exactly the 0.1.1 behaviour (default) */
    public static ResiliencePolicy none() {
        return NONE;
    }

    /** @return a builder starting from {@link #none()} */
    public static Builder builder() {
        return new Builder();
    }

    /** @return whether a deadline is configured */
    public boolean hasDeadline() {
        return deadline != null;
    }

    private static Duration nonNegative(Duration value, String name) {
        Objects.requireNonNull(value, name + " must not be null");
        if (value.isNegative()) {
            throw new SemValConfigurationException(name + " must not be negative");
        }
        return value;
    }

    /** Fluent builder. */
    public static final class Builder {

        private int maxAttempts = 1;
        private Duration initialBackoff = Duration.ZERO;
        private Duration maxBackoff = Duration.ZERO;
        private Duration deadline;
        private int maxConcurrentEvaluations;
        private Duration maxQueueWait = Duration.ZERO;

        private Builder() {
        }

        /** Total attempts including the first one (1 to 10). */
        public Builder maxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
            return this;
        }

        /** Exponential back-off bounds; each pause is a random value up to the current bound. */
        public Builder backoff(Duration initial, Duration max) {
            this.initialBackoff = initial;
            this.maxBackoff = max;
            return this;
        }

        /** Overall time budget of one evaluation, including queueing and retries. */
        public Builder deadline(Duration deadline) {
            this.deadline = deadline;
            return this;
        }

        /** Maximum evaluations in flight and how long to wait for a slot. */
        public Builder maxConcurrentEvaluations(int max, Duration maxQueueWait) {
            this.maxConcurrentEvaluations = max;
            this.maxQueueWait = maxQueueWait;
            return this;
        }

        /** @return a validated policy */
        public ResiliencePolicy build() {
            return new ResiliencePolicy(maxAttempts, initialBackoff, maxBackoff, deadline,
                    maxConcurrentEvaluations, maxQueueWait);
        }
    }
}
