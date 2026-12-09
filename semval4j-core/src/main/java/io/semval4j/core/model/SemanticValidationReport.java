package io.semval4j.core.model;

import io.semval4j.core.policy.UncertainPolicy;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Complete, immutable account of one semantic evaluation, returned by the
 * programmatic API ({@code SemanticValidationEngine.evaluate}).
 *
 * <p>The report separates two independent questions:
 * <ul>
 *   <li>{@link #status()}: could the evaluation be carried out?</li>
 *   <li>{@link #results()} / {@link #verdict()}: what did the Decision Model conclude, after the
 *   rule thresholds and uncertainty policies were applied?</li>
 * </ul>
 * When {@code status != COMPLETED} there are no results and no scores: a timeout or a provider
 * error is never turned into a semantic judgement.
 *
 * <p>The report never contains the semantic state, the provider payload or credentials, so it is
 * safe to log or to store.
 *
 * @param status          execution status, never {@code null}
 * @param results         per-rule results; empty unless {@code status == COMPLETED}
 * @param provider        provider name reported by the adapter, may be {@code null}
 * @param model           model identifier reported by the adapter, may be {@code null}
 * @param duration        wall-clock duration including queueing, retries and back-off
 * @param attempts        number of physical provider calls made (0 when none was made)
 * @param failureCategory category of the technical failure, {@code null} when completed or skipped
 * @param correlationId   identifier of this evaluation, never {@code null}
 */
public record SemanticValidationReport(
        ExecutionStatus status,
        List<SemanticRuleResult> results,
        String provider,
        String model,
        Duration duration,
        int attempts,
        FailureCategory failureCategory,
        String correlationId) {

    public SemanticValidationReport {
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(correlationId, "correlationId must not be null");
        results = results == null ? List.of() : List.copyOf(results);
        duration = duration == null ? Duration.ZERO : duration;
        if (attempts < 0) {
            throw new IllegalArgumentException("attempts must not be negative");
        }
        if (status != ExecutionStatus.COMPLETED && !results.isEmpty()) {
            throw new IllegalArgumentException("only a COMPLETED report may carry rule results");
        }
    }

    /**
     * Creates a report for an evaluation that was deliberately not performed.
     *
     * @param correlationId identifier of the evaluation
     * @return a {@link ExecutionStatus#SKIPPED} report
     */
    public static SemanticValidationReport skipped(String correlationId) {
        return new SemanticValidationReport(ExecutionStatus.SKIPPED, List.of(), null, null,
                Duration.ZERO, 0, null, correlationId);
    }

    /** @return {@code true} when the provider answered every rule */
    public boolean isCompleted() {
        return status == ExecutionStatus.COMPLETED;
    }

    /**
     * @return {@code true} only when the evaluation completed and every rule passed; a failed or
     * skipped evaluation is never "valid"
     */
    public boolean isValid() {
        return verdict() == SemanticVerdict.ACCEPTED;
    }

    /** @return the application-facing verdict */
    public SemanticVerdict verdict() {
        if (status != ExecutionStatus.COMPLETED) {
            return SemanticVerdict.NOT_EVALUATED;
        }
        boolean review = false;
        for (SemanticRuleResult result : results) {
            if (result.passed()) {
                continue;
            }
            if (requiresReview(result)) {
                review = true;
            } else {
                return SemanticVerdict.REJECTED;
            }
        }
        return review ? SemanticVerdict.REVIEW_REQUIRED : SemanticVerdict.ACCEPTED;
    }

    /** @return rules that did not pass (INVALID, or UNCERTAIN not accepted by their policy) */
    public List<SemanticRuleResult> failures() {
        return results.stream().filter(r -> !r.passed()).toList();
    }

    /** @return rules whose score fell inside the uncertainty band, whatever their policy */
    public List<SemanticRuleResult> uncertain() {
        return results.stream().filter(r -> r.outcome() == DecisionOutcome.UNCERTAIN).toList();
    }

    private static boolean requiresReview(SemanticRuleResult result) {
        return result.outcome() == DecisionOutcome.UNCERTAIN
                && result.rule().uncertain() == UncertainPolicy.ERROR;
    }
}
