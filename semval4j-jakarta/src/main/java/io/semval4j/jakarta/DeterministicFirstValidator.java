package io.semval4j.jakarta;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.validation.executable.ExecutableValidator;
import jakarta.validation.metadata.BeanDescriptor;

import java.util.Objects;
import java.util.Set;

/**
 * {@link Validator} decorator guaranteeing that structural (deterministic) constraints are checked
 * before any semantic evaluation.
 *
 * <p>{@link #validate(Object, Class[])} runs two standard Jakarta passes over the whole object graph
 * (nested beans, cascaded {@code @Valid}, collections, any group):
 * <ol>
 *   <li>A structural pass inside {@link SemanticValidationScope#structuralOnly}: every
 *   {@code @SemanticValid} constraint is skipped, no provider is called.</li>
 *   <li>If the structural pass found violations, they are returned and <strong>no provider call is
 *   made</strong>. If it met no semantic constraint at all, its (empty) result is returned. Otherwise a
 *   normal pass runs; since every structural constraint already passed, the violations it returns are
 *   the semantic ones.</li>
 * </ol>
 *
 * <p>The decorator never calls {@code Validator.validate} from inside a constraint validator, relies
 * only on portable Jakarta behaviour and on the thread-bound scope (Jakarta validation is synchronous).
 *
 * <p>Limitations: structural constraints run twice when the object is structurally valid and has
 * semantic constraints (they must be side-effect free, as the Jakarta specification expects);
 * {@code validateProperty}, {@code validateValue} and {@link #forExecutables()} are delegated unchanged
 * (method validation therefore keeps the collect-all behaviour).
 */
public final class DeterministicFirstValidator implements Validator {

    private final Validator delegate;

    private DeterministicFirstValidator(Validator delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
    }

    /**
     * @param delegate the application's Jakarta validator (for example from
     *                 {@code Validation.buildDefaultValidatorFactory().getValidator()})
     * @return a deterministic-first view of it
     */
    public static DeterministicFirstValidator wrap(Validator delegate) {
        if (delegate instanceof DeterministicFirstValidator alreadyWrapped) {
            return alreadyWrapped;
        }
        return new DeterministicFirstValidator(delegate);
    }

    @Override
    public <T> Set<ConstraintViolation<T>> validate(T object, Class<?>... groups) {
        SemanticValidationScope.StructuralPass<Set<ConstraintViolation<T>>> structural =
                SemanticValidationScope.runStructuralPass(() -> delegate.validate(object, groups));
        if (!structural.value().isEmpty() || structural.skippedSemanticConstraints() == 0) {
            return structural.value();
        }
        return delegate.validate(object, groups);
    }

    @Override
    public <T> Set<ConstraintViolation<T>> validateProperty(T object, String propertyName, Class<?>... groups) {
        return delegate.validateProperty(object, propertyName, groups);
    }

    @Override
    public <T> Set<ConstraintViolation<T>> validateValue(Class<T> beanType, String propertyName, Object value,
                                                         Class<?>... groups) {
        return delegate.validateValue(beanType, propertyName, value, groups);
    }

    @Override
    public BeanDescriptor getConstraintsForClass(Class<?> clazz) {
        return delegate.getConstraintsForClass(clazz);
    }

    @Override
    public <T> T unwrap(Class<T> type) {
        if (type.isInstance(this)) {
            return type.cast(this);
        }
        return delegate.unwrap(type);
    }

    @Override
    public ExecutableValidator forExecutables() {
        return delegate.forExecutables();
    }
}
