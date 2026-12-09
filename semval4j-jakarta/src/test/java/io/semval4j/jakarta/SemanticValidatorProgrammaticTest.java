package io.semval4j.jakarta;

import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.model.ExecutionStatus;
import io.semval4j.core.model.FailureCategory;
import io.semval4j.core.model.SemanticValidationReport;
import io.semval4j.core.model.SemanticVerdict;
import io.semval4j.core.policy.UncertainPolicy;
import io.semval4j.test.FakeSemanticDecisionProvider;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Explicit application-service API, without Spring and without a Jakarta provider. */
class SemanticValidatorProgrammaticTest {

    @SemanticValid(include = {"rating", "comment"}, value = {
            @SemanticRule(id = "rating-consistency", question = "Is the sentiment consistent with the rating?",
                    property = "comment"),
            @SemanticRule(id = "needs-review", question = "Is it clear?", uncertain = UncertainPolicy.ERROR)
    })
    public record Review(String author, int rating, String comment) {
    }

    @SemanticValid({@SemanticRule(id = "base", question = "q")})
    public static class Base {
        public String getText() {
            return "base text";
        }
    }

    @SemanticValid({@SemanticRule(id = "child", question = "q")})
    public static class Child extends Base {
    }

    public record Plain(String text) {
    }

    private static SemanticValidator validator(FakeSemanticDecisionProvider provider) {
        return new SemanticValidator(new SemanticValidationEngine(provider));
    }

    @Test
    void evaluatesTheObjectsRulesInOneCallWithTheProjectedState() {
        FakeSemanticDecisionProvider fake = FakeSemanticDecisionProvider.builder()
                .answer("rating-consistency", 0.04).answer("needs-review", 0.99).build();

        SemanticValidationReport report = validator(fake).evaluate(new Review("Bob", 1, "Excellent!"));

        assertEquals(SemanticVerdict.REJECTED, report.verdict());
        assertEquals(1, fake.invocationCount());
        assertEquals(Map.of("rating", 1, "comment", "Excellent!"), fake.invocations().get(0).state().values());
        assertFalse(fake.invocations().get(0).state().values().containsKey("author"));
    }

    @Test
    void uncertainDecisionsCanBeRoutedToHumanReview() {
        FakeSemanticDecisionProvider fake = FakeSemanticDecisionProvider.builder()
                .answer("rating-consistency", 0.95).answer("needs-review", 0.5).build();
        assertEquals(SemanticVerdict.REVIEW_REQUIRED, validator(fake).evaluate(new Review("Bob", 5, "ok")).verdict());
    }

    @Test
    void providerTimeoutDoesNotRejectTheSubmission() {
        FakeSemanticDecisionProvider fake = FakeSemanticDecisionProvider.builder()
                .defaultProbability(0.9).alwaysFail(FailureCategory.TIMEOUT).build();
        SemanticValidationReport report = validator(fake).evaluate(new Review("Bob", 5, "fine"));
        assertEquals(ExecutionStatus.TIMEOUT, report.status());
        assertEquals(SemanticVerdict.NOT_EVALUATED, report.verdict());
    }

    @Test
    void rulesOfTheClassHierarchyAreBatchedTogether() {
        FakeSemanticDecisionProvider fake = FakeSemanticDecisionProvider.builder().defaultProbability(0.9).build();
        validator(fake).evaluate(new Child());
        assertEquals(1, fake.invocationCount());
        assertEquals(2, fake.invocations().get(0).questions().size());
    }

    @Test
    void objectsWithoutRulesNeverCallTheProvider() {
        FakeSemanticDecisionProvider fake = FakeSemanticDecisionProvider.builder().defaultProbability(0.9).build();
        SemanticValidationReport report = validator(fake).evaluate(new Plain("x"));
        assertEquals(SemanticVerdict.ACCEPTED, report.verdict());
        assertEquals(0, fake.invocationCount());
    }

    @Test
    void objectConstructionNeverCallsTheProvider() {
        FakeSemanticDecisionProvider fake = FakeSemanticDecisionProvider.builder().defaultProbability(0.9).build();
        SemanticEngines.register(new SemanticValidationEngine(fake));
        try {
            new Review("Bob", 5, "Great");
            new Review("Bob", 5, "Great").toString();
            assertEquals(0, fake.invocationCount());
        } finally {
            SemanticEngines.clear();
        }
    }

    @Test
    void asyncEvaluationCapturesTheStateOnTheCallingThread() throws Exception {
        FakeSemanticDecisionProvider fake = FakeSemanticDecisionProvider.builder().defaultProbability(0.95).build();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            SemanticValidationReport report = validator(fake)
                    .evaluateAsync(new Review("Bob", 5, "Great"), executor).get(5, TimeUnit.SECONDS);
            assertTrue(report.isValid());
        }
    }

    @Test
    void validateRequiresAStructuralValidator() {
        FakeSemanticDecisionProvider fake = FakeSemanticDecisionProvider.builder().defaultProbability(0.9).build();
        assertThrows(IllegalStateException.class, () -> validator(fake).validate(new Review("a", 1, "b")));
    }
}
