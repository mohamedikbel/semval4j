package io.semval4j.jakarta;

import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticRuleResult;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.model.SemanticValidationResult;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.List;
import java.util.Set;

/**
 * Bridges Jakarta Bean Validation and the SemVal4j engine.
 *
 * <ul>
 *   <li>Rules are read once during {@link #initialize(SemanticValid)}.</li>
 *   <li>{@code null} objects are valid (use {@code @NotNull} for nullability).</li>
 *   <li>Inside {@link SemanticValidationScope#structuralOnly}, the validator reports "valid" without
 *   mapping the state or calling the engine (deterministic-first support).</li>
 *   <li>The engine is called once per validated object, never once per rule.</li>
 *   <li>Each failed rule yields one violation, attached to {@code rule.property()}
 *   when set, otherwise at object level.</li>
 *   <li>Technical failures (provider errors, timeouts, limits, {@code UncertainPolicy.ERROR}) are thrown,
 *   never reported as violations.</li>
 * </ul>
 */
public class SemanticObjectValidator implements ConstraintValidator<SemanticValid, Object> {

    private List<SemanticRuleDefinition> rules = List.of();
    private Set<String> include = Set.of();
    private String message;
    private volatile Class<?> checkedType;

    @Override
    public void initialize(SemanticValid constraintAnnotation) {
        this.message = constraintAnnotation.message();
        SemanticRules.Declaration declaration = SemanticRules.of(constraintAnnotation);
        this.rules = declaration.rules();
        this.include = declaration.include();
    }

    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        if (value == null || rules.isEmpty()) {
            return true;
        }
        if (SemanticValidationScope.isStructuralOnly()) {
            SemanticValidationScope.recordSkip();
            return true;
        }

        Class<?> type = value.getClass();
        if (checkedType != type) {
            SemanticStateMapper.checkRuleProperties(type, rules);
            checkedType = type;
        }

        SemanticValidationEngine engine = SemanticEngines.get();
        SemanticState state = SemanticStateMapper.toSemanticState(value, include);
        SemanticValidationResult result = engine.validate(state, rules);

        if (result.isValid()) {
            return true;
        }

        context.disableDefaultConstraintViolation();
        for (SemanticRuleResult failure : result.failures()) {
            String detail = message + " [rule=" + failure.rule().id()
                    + ", outcome=" + failure.outcome()
                    + ", probability=" + failure.probability() + "]";
            ConstraintValidatorContext.ConstraintViolationBuilder builder =
                    context.buildConstraintViolationWithTemplate(detail);
            if (!failure.rule().property().isEmpty()) {
                builder.addPropertyNode(failure.rule().property()).addConstraintViolation();
            } else {
                builder.addConstraintViolation();
            }
        }
        return false;
    }
}
