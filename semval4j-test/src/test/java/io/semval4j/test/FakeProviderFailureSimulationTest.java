package io.semval4j.test;

import io.semval4j.core.engine.ResiliencePolicy;
import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.exception.SemValProviderException;
import io.semval4j.core.model.ExecutionStatus;
import io.semval4j.core.model.FailureCategory;
import io.semval4j.core.model.SemanticQuestion;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.model.SemanticValidationReport;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FakeProviderFailureSimulationTest {

    private static final SemanticState STATE = SemanticState.of(Map.of("comment", "x"));

    @Test
    void alwaysFailRaisesTheConfiguredCategory() {
        FakeSemanticDecisionProvider fake = FakeSemanticDecisionProvider.builder()
                .defaultProbability(0.9).alwaysFail(FailureCategory.TIMEOUT).build();
        SemValProviderException e = assertThrows(SemValProviderException.class,
                () -> fake.evaluate(STATE, List.of(new SemanticQuestion("a", "q"))));
        assertEquals(FailureCategory.TIMEOUT, e.category());
        assertEquals(1, fake.invocationCount());
    }

    @Test
    void failFirstThenAnswersAllowsRetryScenarios() {
        FakeSemanticDecisionProvider fake = FakeSemanticDecisionProvider.builder()
                .defaultProbability(0.9).failFirst(2, FailureCategory.UNAVAILABLE).build();
        SemanticValidationReport report = SemanticValidationEngine.builder(fake)
                .resilience(ResiliencePolicy.builder().maxAttempts(3)
                        .backoff(Duration.ofMillis(1), Duration.ofMillis(2)).build())
                .build()
                .evaluate(STATE, List.of(SemanticRuleDefinition.of("a", "q")));
        assertEquals(ExecutionStatus.COMPLETED, report.status());
        assertEquals(3, fake.invocationCount());
    }

    @Test
    void latencyCombinedWithADeadlineProducesATimeout() {
        FakeSemanticDecisionProvider fake = FakeSemanticDecisionProvider.builder()
                .defaultProbability(0.9).latency(Duration.ofSeconds(2)).build();
        SemanticValidationReport report = SemanticValidationEngine.builder(fake)
                .resilience(ResiliencePolicy.builder().deadline(Duration.ofMillis(100)).build())
                .build()
                .evaluate(STATE, List.of(SemanticRuleDefinition.of("a", "q")));
        assertEquals(ExecutionStatus.TIMEOUT, report.status());
    }

    @Test
    void invalidSimulationSettingsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> FakeSemanticDecisionProvider.builder().failFirst(0, FailureCategory.TIMEOUT));
        assertThrows(IllegalArgumentException.class,
                () -> FakeSemanticDecisionProvider.builder().latency(Duration.ofMillis(-1)));
    }
}
