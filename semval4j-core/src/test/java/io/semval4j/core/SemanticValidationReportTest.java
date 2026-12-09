package io.semval4j.core;

import io.semval4j.core.model.DecisionOutcome;
import io.semval4j.core.model.ExecutionStatus;
import io.semval4j.core.model.FailureCategory;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticRuleResult;
import io.semval4j.core.model.SemanticValidationReport;
import io.semval4j.core.model.SemanticVerdict;
import io.semval4j.core.policy.UncertainPolicy;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SemanticValidationReportTest {

    private static SemanticRuleResult result(UncertainPolicy policy, DecisionOutcome outcome, boolean passed) {
        SemanticRuleDefinition rule = new SemanticRuleDefinition("r-" + policy + "-" + outcome, "q", "", 0.85, 0.2, policy);
        return new SemanticRuleResult(rule, 0.5, outcome, passed);
    }

    private static SemanticValidationReport completed(SemanticRuleResult... results) {
        return new SemanticValidationReport(ExecutionStatus.COMPLETED, List.of(results), "p", "m",
                Duration.ofMillis(3), 1, null, "id");
    }

    @Test
    void completedWithoutFailuresIsAccepted() {
        SemanticValidationReport report = completed(result(UncertainPolicy.FAIL, DecisionOutcome.VALID, true),
                result(UncertainPolicy.PASS, DecisionOutcome.UNCERTAIN, true));
        assertEquals(SemanticVerdict.ACCEPTED, report.verdict());
        assertTrue(report.isValid());
        assertEquals(1, report.uncertain().size());
    }

    @Test
    void anyRejectedRuleWinsOverReview() {
        SemanticValidationReport report = completed(result(UncertainPolicy.ERROR, DecisionOutcome.UNCERTAIN, false),
                result(UncertainPolicy.FAIL, DecisionOutcome.INVALID, false));
        assertEquals(SemanticVerdict.REJECTED, report.verdict());
        assertEquals(2, report.failures().size());
    }

    @Test
    void uncertainWithErrorPolicyRequiresReview() {
        SemanticValidationReport report = completed(result(UncertainPolicy.ERROR, DecisionOutcome.UNCERTAIN, false),
                result(UncertainPolicy.FAIL, DecisionOutcome.VALID, true));
        assertEquals(SemanticVerdict.REVIEW_REQUIRED, report.verdict());
        assertFalse(report.isValid());
    }

    @Test
    void uncertainWithFailPolicyIsRejected() {
        assertEquals(SemanticVerdict.REJECTED,
                completed(result(UncertainPolicy.FAIL, DecisionOutcome.UNCERTAIN, false)).verdict());
    }

    @Test
    void technicalFailuresAreNeverSemanticJudgements() {
        for (ExecutionStatus status : ExecutionStatus.values()) {
            if (status == ExecutionStatus.COMPLETED) {
                continue;
            }
            SemanticValidationReport report = new SemanticValidationReport(status, List.of(), null, null,
                    Duration.ZERO, 1, FailureCategory.TIMEOUT, "id");
            assertEquals(SemanticVerdict.NOT_EVALUATED, report.verdict(), status.name());
            assertFalse(report.isValid(), status.name());
            assertTrue(report.results().isEmpty(), status.name());
        }
    }

    @Test
    void nonCompletedReportCannotCarryScores() {
        assertThrows(IllegalArgumentException.class, () -> new SemanticValidationReport(ExecutionStatus.TIMEOUT,
                List.of(result(UncertainPolicy.FAIL, DecisionOutcome.INVALID, false)), null, null,
                Duration.ZERO, 1, FailureCategory.TIMEOUT, "id"));
    }

    @Test
    void skippedReportIsNotEvaluated() {
        SemanticValidationReport report = SemanticValidationReport.skipped("c-1");
        assertEquals(ExecutionStatus.SKIPPED, report.status());
        assertEquals(SemanticVerdict.NOT_EVALUATED, report.verdict());
        assertEquals(0, report.attempts());
        assertEquals("c-1", report.correlationId());
    }
}
