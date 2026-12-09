package io.semval4j.core;

import io.semval4j.core.exception.SemValConfigurationException;
import io.semval4j.core.model.DecisionOutcome;
import io.semval4j.core.model.SemanticAnswer;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.policy.UncertainPolicy;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regression tests: non-finite thresholds are rejected, null state values are supported. */
class ThresholdAndStateValidationTest {

    private static SemanticRuleDefinition rule(double passAt, double failBelow) {
        return new SemanticRuleDefinition("r", "q", "", passAt, failBelow, UncertainPolicy.FAIL);
    }

    @Test
    void nanAndInfiniteThresholdsAreRejectedAtInitialization() {
        for (double bad : new double[]{Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThrows(SemValConfigurationException.class, () -> rule(bad, 0.2), "passAt=" + bad);
            assertThrows(SemValConfigurationException.class, () -> rule(0.85, bad), "failBelow=" + bad);
        }
    }

    @Test
    void outOfRangeAndInconsistentThresholdsAreRejected() {
        assertThrows(SemValConfigurationException.class, () -> rule(1.01, 0.2));
        assertThrows(SemValConfigurationException.class, () -> rule(0.85, -0.01));
        assertThrows(SemValConfigurationException.class, () -> rule(0.5, 0.5));
        assertThrows(SemValConfigurationException.class, () -> rule(0.4, 0.6));
    }

    @Test
    void exactBoundariesFollowTheDocumentedBand() {
        SemanticRuleDefinition rule = rule(0.85, 0.20);
        assertEquals(DecisionOutcome.INVALID, rule.outcomeFor(0.0));
        assertEquals(DecisionOutcome.INVALID, rule.outcomeFor(0.20));
        assertEquals(DecisionOutcome.UNCERTAIN, rule.outcomeFor(Math.nextUp(0.20)));
        assertEquals(DecisionOutcome.UNCERTAIN, rule.outcomeFor(Math.nextDown(0.85)));
        assertEquals(DecisionOutcome.VALID, rule.outcomeFor(0.85));
        assertEquals(DecisionOutcome.VALID, rule.outcomeFor(1.0));
    }

    @Test
    void extremeThresholdsAreAllowed() {
        SemanticRuleDefinition rule = rule(1.0, 0.0);
        assertEquals(DecisionOutcome.INVALID, rule.outcomeFor(0.0));
        assertEquals(DecisionOutcome.UNCERTAIN, rule.outcomeFor(0.5));
        assertEquals(DecisionOutcome.VALID, rule.outcomeFor(1.0));
    }

    @Test
    void scoresOutsideTheUnitIntervalAreNotClassified() {
        SemanticRuleDefinition rule = rule(0.85, 0.20);
        assertThrows(IllegalArgumentException.class, () -> rule.outcomeFor(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> rule.outcomeFor(1.5));
        assertThrows(IllegalArgumentException.class, () -> new SemanticAnswer("a", Double.POSITIVE_INFINITY, null));
        assertThrows(IllegalArgumentException.class, () -> new SemanticAnswer("a", Double.NaN, null));
    }

    @Test
    void stateAcceptsNullValuesAndPreservesOrder() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("comment", null);
        values.put("rating", 3);
        values.put("product", "phone");

        SemanticState state = SemanticState.of(values);

        assertNull(state.values().get("comment"));
        assertTrue(state.values().containsKey("comment"));
        assertEquals(List.of("comment", "rating", "product"), List.copyOf(state.values().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> state.values().put("x", 1));
        values.put("late", "change");
        assertTrue(!state.values().containsKey("late"), "state must be a defensive copy");
    }

    @Test
    void stateRejectsNullKeys() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put(null, "x");
        assertThrows(NullPointerException.class, () -> SemanticState.of(values));
    }
}
