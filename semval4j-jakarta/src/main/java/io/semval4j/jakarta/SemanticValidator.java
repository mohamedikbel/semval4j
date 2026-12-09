package io.semval4j.jakarta;

import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.model.SemanticValidationReport;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * Explicit, programmatic semantic validation for application services, workers and tests.
 * Works without Spring and without going through {@code @Valid}.
 *
 * <pre>{@code
 * SemanticValidator semanticValidator = new SemanticValidator(engine, jakartaValidator);
 *
 * CombinedValidationResult<ProductReview> result = semanticValidator.validate(review);
 * if (result.hasStructuralViolations()) { ... 400, no provider call was made ... }
 * switch (result.semantic().verdict()) {
 *     case ACCEPTED -> save(review);
 *     case REJECTED -> reject(result.semantic().failures());          // e.g. HTTP 422
 *     case REVIEW_REQUIRED -> queueForHumanReview(review);
 *     case NOT_EVALUATED -> retryLater(result.semantic().status());    // e.g. HTTP 503 or keep pending
 * }
 * }</pre>
 *
 * <p>Rules are read from {@link SemanticValid} on the object's class and its superclasses and evaluated
 * in one batch. Unlike {@code @Valid}, semantic rules of nested objects are not evaluated here; use
 * {@link DeterministicFirstValidator} for object graphs. The state is captured on the calling thread,
 * also for {@link #evaluateAsync}, so later mutations of the object do not affect the evaluation.
 */
public final class SemanticValidator {

    private final SemanticValidationEngine engine;
    private final Validator structuralValidator;

    /**
     * Semantic-only validator ({@link #validate} is unavailable).
     *
     * @param engine the engine, never {@code null}
     */
    public SemanticValidator(SemanticValidationEngine engine) {
        this(engine, null);
    }

    /**
     * @param engine              the engine, never {@code null}
     * @param structuralValidator Jakarta validator used by {@link #validate}, may be {@code null}
     */
    public SemanticValidator(SemanticValidationEngine engine, Validator structuralValidator) {
        this.engine = Objects.requireNonNull(engine, "engine must not be null");
        this.structuralValidator = structuralValidator;
    }

    /**
     * Semantic-only evaluation of the object's own rules. Calls the provider (unless the object
     * declares no rules or a limit refuses it); never throws for technical failures.
     */
    public SemanticValidationReport evaluate(Object bean) {
        return evaluate(bean, null);
    }

    /** Same as {@link #evaluate(Object)} with a caller-supplied correlation id (no user data). */
    public SemanticValidationReport evaluate(Object bean, String correlationId) {
        Objects.requireNonNull(bean, "bean must not be null");
        SemanticRules.Declaration declaration = SemanticRules.forType(bean.getClass());
        return engine.evaluate(capture(bean, declaration), declaration.rules(), correlationId);
    }

    private static SemanticState capture(Object bean, SemanticRules.Declaration declaration) {
        if (declaration.rules().isEmpty()) {
            return SemanticState.of(Map.of());
        }
        SemanticStateMapper.checkRuleProperties(bean.getClass(), declaration.rules());
        return SemanticStateMapper.toSemanticState(bean, declaration.include());
    }

    /**
     * Asynchronous semantic-only evaluation on the caller's executor. The state is captured before
     * this method returns. Outside the Jakarta {@code ConstraintValidator} contract.
     */
    public CompletableFuture<SemanticValidationReport> evaluateAsync(Object bean, ExecutorService executor) {
        Objects.requireNonNull(bean, "bean must not be null");
        SemanticRules.Declaration declaration = SemanticRules.forType(bean.getClass());
        SemanticState state = capture(bean, declaration);
        return engine.evaluateAsync(state, declaration.rules(), executor);
    }

    /**
     * Deterministic-first validation: Jakarta structural constraints first (semantic constraints
     * skipped), then, only if they all pass, the semantic evaluation of the object's own rules.
     *
     * @throws IllegalStateException when no structural validator was given
     */
    public <T> CombinedValidationResult<T> validate(T bean, Class<?>... groups) {
        Objects.requireNonNull(bean, "bean must not be null");
        if (structuralValidator == null) {
            throw new IllegalStateException("No Jakarta Validator configured: use new SemanticValidator(engine, validator)");
        }
        Set<ConstraintViolation<T>> structural =
                SemanticValidationScope.structuralOnly(() -> structuralValidator.validate(bean, groups));
        if (!structural.isEmpty()) {
            return new CombinedValidationResult<>(structural, SemanticValidationReport.skipped(UUID.randomUUID().toString()));
        }
        return new CombinedValidationResult<>(structural, evaluate(bean));
    }
}
