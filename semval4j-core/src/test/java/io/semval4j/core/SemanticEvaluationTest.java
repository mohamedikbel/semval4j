package io.semval4j.core;

import io.semval4j.core.engine.SemanticLimits;
import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.exception.SemValConfigurationException;
import io.semval4j.core.exception.SemValLimitExceededException;
import io.semval4j.core.exception.SemValProviderException;
import io.semval4j.core.exception.SemValUncertainException;
import io.semval4j.core.model.ExecutionStatus;
import io.semval4j.core.model.FailureCategory;
import io.semval4j.core.model.SemanticAnswer;
import io.semval4j.core.model.SemanticDecisionResult;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.model.SemanticValidationReport;
import io.semval4j.core.model.SemanticVerdict;
import io.semval4j.core.policy.UncertainPolicy;
import io.semval4j.core.provider.SemanticDecisionProvider;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Programmatic API: separation of semantic outcomes and technical failures, input limits. */
class SemanticEvaluationTest {

    private static final SemanticState STATE = SemanticState.of(Map.of("comment", "great phone", "rating", 1));
    private final AtomicInteger calls = new AtomicInteger();

    private SemanticDecisionProvider answering(double score) {
        return (state, questions) -> {
            calls.incrementAndGet();
            return new SemanticDecisionResult(questions.stream()
                    .map(q -> new SemanticAnswer(q.id(), score, null)).toList(), "test", "test-1");
        };
    }

    private SemanticDecisionProvider failing(FailureCategory category) {
        return (state, questions) -> {
            calls.incrementAndGet();
            throw new SemValProviderException("simulated", category);
        };
    }

    private static SemanticRuleDefinition rule(String id) {
        return SemanticRuleDefinition.of(id, "question " + id);
    }

    private static SemanticRuleDefinition rule(String id, UncertainPolicy policy) {
        return new SemanticRuleDefinition(id, "q", "comment", 0.85, 0.2, policy);
    }

    @Test
    void completedEvaluationExposesScoresThresholdsAndMetadata() {
        SemanticValidationReport report = new SemanticValidationEngine(answering(0.04))
                .evaluate(STATE, List.of(rule("a", UncertainPolicy.FAIL)), "req-42");

        assertEquals(ExecutionStatus.COMPLETED, report.status());
        assertEquals(SemanticVerdict.REJECTED, report.verdict());
        assertEquals("test", report.provider());
        assertEquals("test-1", report.model());
        assertEquals("req-42", report.correlationId());
        assertEquals(1, report.attempts());
        assertNull(report.failureCategory());
        assertEquals(0.04, report.results().get(0).score());
        assertEquals(0.2, report.results().get(0).rule().failBelow());
        assertEquals("comment", report.results().get(0).rule().property());
    }

    @Test
    void timeoutIsReportedAsTechnicalFailureWithoutAnyScore() {
        SemanticValidationReport report = new SemanticValidationEngine(failing(FailureCategory.TIMEOUT))
                .evaluate(STATE, List.of(rule("a")));

        assertEquals(ExecutionStatus.TIMEOUT, report.status());
        assertEquals(FailureCategory.TIMEOUT, report.failureCategory());
        assertEquals(SemanticVerdict.NOT_EVALUATED, report.verdict());
        assertTrue(report.results().isEmpty());
    }

    @Test
    void eachFailureCategoryMapsToItsExecutionStatus() {
        Map<FailureCategory, ExecutionStatus> expected = Map.of(
                FailureCategory.TIMEOUT, ExecutionStatus.TIMEOUT,
                FailureCategory.RATE_LIMITED, ExecutionStatus.RATE_LIMITED,
                FailureCategory.UNAVAILABLE, ExecutionStatus.PROVIDER_ERROR,
                FailureCategory.AUTHENTICATION, ExecutionStatus.PROVIDER_ERROR,
                FailureCategory.INVALID_RESPONSE, ExecutionStatus.PROVIDER_ERROR,
                FailureCategory.CANCELLED, ExecutionStatus.CANCELLED,
                FailureCategory.UNKNOWN, ExecutionStatus.PROVIDER_ERROR);
        expected.forEach((category, status) -> assertEquals(status,
                new SemanticValidationEngine(failing(category)).evaluate(STATE, List.of(rule("a"))).status(),
                category.name()));
    }

    @Test
    void synchronousApiStillThrowsButNowCarriesTheCategory() {
        SemValProviderException e = assertThrows(SemValProviderException.class,
                () -> new SemanticValidationEngine(failing(FailureCategory.RATE_LIMITED)).validate(STATE, List.of(rule("a"))));
        assertEquals(FailureCategory.RATE_LIMITED, e.category());
        assertTrue(e.isRetryable());
    }

    @Test
    void foreignProviderExceptionsAreUnknownAndNotRetried() {
        SemanticDecisionProvider broken = (state, questions) -> {
            calls.incrementAndGet();
            throw new IllegalStateException("sdk failure");
        };
        SemanticValidationReport report = SemanticValidationEngine.builder(broken)
                .resilience(io.semval4j.core.engine.ResiliencePolicy.builder().maxAttempts(3).build())
                .build()
                .evaluate(STATE, List.of(rule("a")));
        assertEquals(ExecutionStatus.PROVIDER_ERROR, report.status());
        assertEquals(FailureCategory.UNKNOWN, report.failureCategory());
        assertEquals(1, calls.get());
    }

    @Test
    void answersForUnknownIdsAreRejected() {
        SemanticDecisionProvider extra = (state, questions) -> new SemanticDecisionResult(List.of(
                new SemanticAnswer("a", 0.9, null), new SemanticAnswer("zzz", 0.9, null)), "t", "m");

        SemanticValidationReport report = new SemanticValidationEngine(extra).evaluate(STATE, List.of(rule("a")));

        assertEquals(ExecutionStatus.PROVIDER_ERROR, report.status());
        assertEquals(FailureCategory.INVALID_RESPONSE, report.failureCategory());
    }

    @Test
    void missingDuplicateAndNullResponsesAreInvalidResponses() {
        SemanticDecisionProvider missing = (s, q) -> new SemanticDecisionResult(List.of(new SemanticAnswer("a", 0.9, null)), "t", "m");
        SemanticDecisionProvider duplicate = (s, q) -> new SemanticDecisionResult(List.of(
                new SemanticAnswer("a", 0.9, null), new SemanticAnswer("a", 0.1, null)), "t", "m");
        SemanticDecisionProvider nothing = (s, q) -> null;
        for (SemanticDecisionProvider provider : List.of(missing, duplicate, nothing)) {
            SemanticValidationReport report = new SemanticValidationEngine(provider)
                    .evaluate(STATE, List.of(rule("a"), rule("b")));
            assertEquals(FailureCategory.INVALID_RESPONSE, report.failureCategory());
            assertTrue(report.results().isEmpty(), "partial batches must not produce partial results");
        }
    }

    @Test
    void uncertainWithErrorPolicyIsReturnedForReviewInsteadOfThrown() {
        SemanticValidationEngine engine = new SemanticValidationEngine(answering(0.62));
        List<SemanticRuleDefinition> rules = List.of(rule("a", UncertainPolicy.ERROR));

        SemanticValidationReport report = engine.evaluate(STATE, rules);
        assertEquals(SemanticVerdict.REVIEW_REQUIRED, report.verdict());
        assertEquals(1, report.uncertain().size());

        assertThrows(SemValUncertainException.class, () -> engine.validate(STATE, rules));
    }

    @Test
    void emptyRuleListCompletesWithoutProviderCall() {
        SemanticValidationReport report = new SemanticValidationEngine(answering(0.9)).evaluate(STATE, List.of());
        assertEquals(ExecutionStatus.COMPLETED, report.status());
        assertEquals(SemanticVerdict.ACCEPTED, report.verdict());
        assertEquals(0, report.attempts());
        assertEquals(0, calls.get());
    }

    @Test
    void duplicateRuleIdsRemainAProgrammingError() {
        assertThrows(SemValConfigurationException.class,
                () -> new SemanticValidationEngine(answering(0.9)).evaluate(STATE, List.of(rule("a"), rule("a"))));
    }

    @Test
    void ruleCountLimitRefusesBeforeAnyProviderCall() {
        SemanticValidationEngine engine = SemanticValidationEngine.builder(answering(0.9))
                .limits(new SemanticLimits(1, 0, 0)).build();

        SemanticValidationReport report = engine.evaluate(STATE, List.of(rule("a"), rule("b")));
        assertEquals(ExecutionStatus.LIMIT_EXCEEDED, report.status());
        assertEquals(FailureCategory.INPUT_LIMIT, report.failureCategory());
        assertEquals(0, report.attempts());
        assertEquals(0, calls.get());

        SemValLimitExceededException e = assertThrows(SemValLimitExceededException.class,
                () -> engine.validate(STATE, List.of(rule("a"), rule("b"))));
        assertEquals("maxRules", e.limit());
        assertEquals(0, calls.get());
    }

    @Test
    void oversizedStateIsRefusedBeforeAnyProviderCall() {
        SemanticState big = SemanticState.of(Map.of("comment", "x".repeat(5_000),
                "nested", Map.of("items", List.of("y".repeat(3_000), "z".repeat(3_000)))));

        SemanticValidationEngine perString = SemanticValidationEngine.builder(answering(0.9))
                .limits(new SemanticLimits(0, 0, 4_000)).build();
        assertEquals(ExecutionStatus.LIMIT_EXCEEDED, perString.evaluate(big, List.of(rule("a"))).status());

        SemanticValidationEngine total = SemanticValidationEngine.builder(answering(0.9))
                .limits(new SemanticLimits(0, 10_000, 0)).build();
        assertEquals(ExecutionStatus.LIMIT_EXCEEDED, total.evaluate(big, List.of(rule("a"))).status());

        SemanticValidationEngine roomy = SemanticValidationEngine.builder(answering(0.9))
                .limits(new SemanticLimits(0, 20_000, 6_000)).build();
        assertEquals(ExecutionStatus.COMPLETED, roomy.evaluate(big, List.of(rule("a"))).status());
        assertEquals(1, calls.get());
    }

    @Test
    void defaultLimitsAreUnlimitedForCompatibility() {
        SemanticValidationEngine engine = new SemanticValidationEngine(answering(0.9));
        assertEquals(SemanticLimits.unlimited(), engine.limits());
        SemanticState big = SemanticState.of(Map.of("comment", "x".repeat(100_000)));
        assertTrue(engine.validate(big, List.of(rule("a"))).isValid());
    }

    @Test
    void listenersSeeEveryReportAndCannotBreakValidation() {
        List<SemanticValidationReport> seen = new ArrayList<>();
        SemanticValidationEngine engine = SemanticValidationEngine.builder(failing(FailureCategory.UNAVAILABLE))
                .listener(seen::add)
                .listener(report -> {
                    throw new IllegalStateException("broken listener");
                })
                .build();

        SemanticValidationReport report = engine.evaluate(STATE, List.of(rule("a")));

        assertEquals(1, seen.size());
        assertEquals(report, seen.get(0));
        assertFalse(seen.get(0).toString().contains("great phone"), "reports must not contain the semantic state");
    }

    @Test
    void invalidLimitValuesAreRejected() {
        assertThrows(SemValConfigurationException.class, () -> new SemanticLimits(-1, 0, 0));
    }
}
