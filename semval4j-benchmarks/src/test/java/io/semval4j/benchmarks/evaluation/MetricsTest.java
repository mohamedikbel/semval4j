package io.semval4j.benchmarks.evaluation;

import io.semval4j.core.model.DecisionOutcome;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.semval4j.benchmarks.evaluation.EvaluationCase.Label.AMBIGUOUS;
import static io.semval4j.benchmarks.evaluation.EvaluationCase.Label.INVALID;
import static io.semval4j.benchmarks.evaluation.EvaluationCase.Label.VALID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MetricsTest {

    private static Metrics.Prediction p(EvaluationCase.Label label, DecisionOutcome outcome, double score) {
        return new Metrics.Prediction(label, outcome, score);
    }

    @Test
    void metricsMatchAHandComputedExample() {
        // INVALID: 2 rejected (TP), 1 accepted (FN), 1 abstained. VALID: 3 accepted (TN), 1 rejected (FP), 1 abstained.
        Metrics m = Metrics.of(List.of(
                p(INVALID, DecisionOutcome.INVALID, 0.1), p(INVALID, DecisionOutcome.INVALID, 0.0),
                p(INVALID, DecisionOutcome.VALID, 0.9), p(INVALID, DecisionOutcome.UNCERTAIN, 0.5),
                p(VALID, DecisionOutcome.VALID, 1.0), p(VALID, DecisionOutcome.VALID, 0.9), p(VALID, DecisionOutcome.VALID, 0.8),
                p(VALID, DecisionOutcome.INVALID, 0.2), p(VALID, DecisionOutcome.UNCERTAIN, 0.6),
                p(AMBIGUOUS, DecisionOutcome.UNCERTAIN, 0.5), p(AMBIGUOUS, DecisionOutcome.VALID, 0.9)));

        assertEquals(11, m.total());
        assertEquals(2, m.ambiguous());
        assertEquals(7, m.decided());
        assertEquals(7.0 / 9, m.coverage(), 1e-12);
        assertEquals(5.0 / 7, m.accuracy(), 1e-12);
        assertEquals(2.0 / 3, m.precision(), 1e-12);
        assertEquals(2.0 / 3, m.recall(), 1e-12);
        assertEquals(2.0 / 3, m.f1(), 1e-12);
        assertEquals(1.0 / 4, m.falseAcceptanceRate(), 1e-12);
        assertEquals(1.0 / 5, m.falseRejectionRate(), 1e-12);
        assertEquals(2.0 / 9, m.uncertaintyRate(), 1e-12);
        assertEquals(3.0 / 4, m.accuracyAmongAccepted(), 1e-12);
        assertEquals(0.5, m.ambiguousUncertainRate(), 1e-12);
        double brier = (0.01 + 0 + 0.81 + 0.25 + 0 + 0.01 + 0.04 + 0.64 + 0.16) / 9;
        assertEquals(brier, m.brierScore(), 1e-12);
    }

    @Test
    void undefinedRatiosAreNullInJson() {
        Metrics m = Metrics.of(List.of());
        assertTrue(Double.isNaN(m.accuracy()));
        assertTrue(m.toJson().contains("\"accuracy\":null"));
    }

    @Test
    void datasetLoadsAndHasBothSplitsAndAllLabels() throws Exception {
        List<EvaluationCase> cases = AccuracyEvaluation.load();
        assertEquals(47, cases.size());
        assertTrue(cases.stream().anyMatch(c -> c.split().equals("calibration")));
        assertTrue(cases.stream().anyMatch(c -> c.split().equals("test")));
        for (EvaluationCase.Label label : EvaluationCase.Label.values()) {
            assertTrue(cases.stream().anyMatch(c -> c.label() == label), label.name());
        }
        assertEquals(cases.size(), cases.stream().map(EvaluationCase::id).distinct().count());
    }
}
