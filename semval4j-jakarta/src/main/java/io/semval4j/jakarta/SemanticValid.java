package io.semval4j.jakarta;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Class-level constraint declaring semantic rules on a Java type.
 *
 * <p>All rules are batched into a single Decision Model call and each failed
 * rule produces one standard {@code ConstraintViolation}. Keep using
 * {@code @Valid} exactly as with structural constraints.
 *
 * <p><strong>Network:</strong> every time Jakarta validates an annotated object (Spring MVC
 * {@code @Valid}, method validation, JPA lifecycle validation, an explicit
 * {@code Validator.validate}), the configured provider is called, typically over the network.
 * Constructing, serializing or persisting the object without validation never calls it.
 * Technical failures are thrown (wrapped by the Bean Validation provider in a
 * {@code ValidationException}); they never become constraint violations.
 * Use {@code DeterministicFirstValidator} or {@code SemanticChecks} to skip the call when
 * structural constraints already fail.
 */
@Documented
@Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = SemanticObjectValidator.class)
public @interface SemanticValid {

    /** The semantic rules to evaluate for the annotated type. */
    SemanticRule[] value();

    /** Prefix of the violation message; the rule id, outcome and probability are appended. */
    String message() default "Semantic validation failed";

    /**
     * Allow-list of top-level properties sent to the provider. Empty (default) sends every property
     * not annotated {@link SemanticIgnore}. Prefer listing exactly the properties your rules need:
     * new fields added later are then never sent by accident. Unknown names are a configuration error.
     */
    String[] include() default {};

    /** Validation groups this constraint belongs to (standard Bean Validation). */
    Class<?>[] groups() default {};

    /** Payload for clients of the constraint (standard Bean Validation). */
    Class<? extends Payload>[] payload() default {};
}
