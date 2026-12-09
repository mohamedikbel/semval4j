package io.semval4j.jakarta;

import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.exception.SemValProviderException;
import io.semval4j.core.model.FailureCategory;
import io.semval4j.core.model.SemanticVerdict;
import io.semval4j.test.FakeSemanticDecisionProvider;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.GroupSequence;
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.ValidationException;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Deterministic-first validation against the real Hibernate Validator: no provider call when
 * structural constraints fail.
 */
class DeterministicFirstValidationTest {

    @SemanticValid({@SemanticRule(id = "rating-consistency", question = "Consistent?", property = "comment")})
    public record Review(@NotBlank String comment, @Min(1) @Max(5) int rating) {
    }

    public record Order(@NotBlank String customer, @Valid @NotNull List<Review> reviews) {
    }

    public record Shipment(@NotBlank String carrier, @Valid Order order) {
    }

    /** Custom group: deterministic-first must work for any requested group. */
    public interface Moderation {
    }

    @SemanticValid(groups = Moderation.class, value = {@SemanticRule(id = "on-topic", question = "On topic?")})
    public record Post(@NotBlank(groups = Moderation.class) String body) {
    }

    /** Portable declarative alternative: redefined default group sequence. */
    @GroupSequence({SequencedReview.class, SemanticChecks.class})
    @SemanticValid(groups = SemanticChecks.class,
            value = {@SemanticRule(id = "rating-consistency", question = "Consistent?", property = "comment")})
    public record SequencedReview(@NotBlank String comment, @Min(1) @Max(5) int rating) {
    }

    private ValidatorFactory factory;
    private Validator plain;
    private Validator deterministicFirst;
    private FakeSemanticDecisionProvider provider;

    @BeforeEach
    void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        plain = factory.getValidator();
        deterministicFirst = DeterministicFirstValidator.wrap(plain);
        useProvider(FakeSemanticDecisionProvider.builder().defaultProbability(0.04).build());
    }

    @AfterEach
    void tearDown() {
        factory.close();
        SemanticEngines.clear();
    }

    private void useProvider(FakeSemanticDecisionProvider fake) {
        provider = fake;
        SemanticEngines.register(new SemanticValidationEngine(fake));
    }

    private static Set<String> paths(Set<? extends ConstraintViolation<?>> violations) {
        return violations.stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }

    @Test
    void structurallyInvalidInputMakesZeroProviderCallsAndReturnsOnlyStructuralViolations() {
        Set<ConstraintViolation<Review>> violations = deterministicFirst.validate(new Review(" ", 9));

        assertEquals(Set.of("comment", "rating"), paths(violations));
        assertEquals(0, provider.invocationCount());
    }

    @Test
    void collectAllModeIsUnchangedAndStillCallsTheProvider() {
        Set<ConstraintViolation<Review>> violations = plain.validate(new Review(" ", 9));

        assertEquals(3, violations.size(), "two structural + one semantic violation, as in 0.1.1");
        assertEquals(1, provider.invocationCount());
    }

    @Test
    void structurallyValidInputIsEvaluatedSemanticallyOnce() {
        Set<ConstraintViolation<Review>> violations = deterministicFirst.validate(new Review("Excellent!", 1));

        assertEquals(Set.of("comment"), paths(violations));
        assertTrue(violations.iterator().next().getMessage().contains("rating-consistency"));
        assertEquals(1, provider.invocationCount());
    }

    @Test
    void nullFieldIsAStructuralViolationNotACrash() {
        Set<ConstraintViolation<Review>> violations = deterministicFirst.validate(new Review(null, 3));
        assertEquals(Set.of("comment"), paths(violations));
        assertEquals(0, provider.invocationCount());
    }

    @Test
    void structuralViolationAnywhereInTheGraphPreventsAllNestedSemanticCalls() {
        Order order = new Order(" ", List.of(new Review("Great", 5), new Review("Bad", 1)));

        assertEquals(Set.of("customer"), paths(deterministicFirst.validate(order)));
        assertEquals(0, provider.invocationCount());

        plain.validate(order);
        assertEquals(2, provider.invocationCount(), "collect-all evaluates every nested review");
    }

    @Test
    void nestedSemanticViolationsKeepTheirPropertyPathInCollectionsAndDeepCascades() {
        Shipment shipment = new Shipment("DHL", new Order("Ada", List.of(new Review("Great", 1))));

        Set<ConstraintViolation<Shipment>> violations = deterministicFirst.validate(shipment);

        assertEquals(Set.of("order.reviews[0].comment"), paths(violations));
        assertEquals(1, provider.invocationCount());
    }

    @Test
    void customGroupsAreHonoured() {
        assertEquals(Set.of("body"), paths(deterministicFirst.validate(new Post(""), Moderation.class)));
        assertEquals(0, provider.invocationCount());

        assertEquals(Set.of(""), paths(deterministicFirst.validate(new Post("hello"), Moderation.class)));
        assertEquals(1, provider.invocationCount());

        assertTrue(deterministicFirst.validate(new Post("")).isEmpty(), "Default group has no constraint here");
        assertEquals(1, provider.invocationCount());
    }

    @Test
    void objectsWithoutSemanticRulesAreValidatedOnlyOnce() {
        Set<ConstraintViolation<Order>> violations = deterministicFirst.validate(new Order("Ada", List.of()));
        assertTrue(violations.isEmpty());
        assertEquals(0, provider.invocationCount());
    }

    @Test
    void groupSequenceAlternativeSkipsSemanticChecksOnStructuralFailure() {
        assertEquals(Set.of("comment"), paths(plain.validate(new SequencedReview("", 3))));
        assertEquals(0, provider.invocationCount());

        assertEquals(Set.of("comment"), paths(plain.validate(new SequencedReview("Excellent!", 1))));
        assertEquals(1, provider.invocationCount());
    }

    @Test
    void providerFailureIsThrownNotReportedAsViolation() {
        useProvider(FakeSemanticDecisionProvider.builder().defaultProbability(0.9)
                .alwaysFail(FailureCategory.TIMEOUT).build());

        ValidationException e = assertThrows(ValidationException.class,
                () -> deterministicFirst.validate(new Review("Great", 5)));
        SemValProviderException cause = assertInstanceOf(SemValProviderException.class, e.getCause());
        assertEquals(FailureCategory.TIMEOUT, cause.category());
    }

    @Test
    void programmaticCombinedValidationIsDeterministicFirst() {
        SemanticValidator semanticValidator =
                new SemanticValidator(new SemanticValidationEngine(provider), plain);

        CombinedValidationResult<Review> invalid = semanticValidator.validate(new Review("", 0));
        assertTrue(invalid.hasStructuralViolations());
        assertTrue(invalid.semanticSkipped());
        assertEquals(0, provider.invocationCount());

        CombinedValidationResult<Review> rejected = semanticValidator.validate(new Review("Excellent!", 1));
        assertEquals(SemanticVerdict.REJECTED, rejected.semantic().verdict());
        assertEquals(1, provider.invocationCount());
    }

    @Test
    void wrappingIsIdempotentAndUnwrapReachesTheDecorator() {
        assertSame(deterministicFirst, DeterministicFirstValidator.wrap(deterministicFirst));
        assertSame(deterministicFirst, deterministicFirst.unwrap(DeterministicFirstValidator.class));
    }
}
