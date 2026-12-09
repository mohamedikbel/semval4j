package io.semval4j.jakarta;

import io.semval4j.core.model.ExecutionStatus;
import io.semval4j.core.model.SemanticValidationReport;
import jakarta.validation.ConstraintViolation;

import java.util.Objects;
import java.util.Set;

/**
 * Result of {@link SemanticValidator#validate(Object, Class[])}: structural violations first, then the
 * semantic report. When structural violations exist the semantic report is {@code SKIPPED} and no
 * provider call was made.
 *
 * @param structuralViolations Jakarta violations of the structural pass
 * @param semantic             semantic report ({@code SKIPPED} when structural violations exist)
 * @param <T>                  validated type
 */
public record CombinedValidationResult<T>(Set<ConstraintViolation<T>> structuralViolations,
                                          SemanticValidationReport semantic) {

    public CombinedValidationResult {
        structuralViolations = Set.copyOf(Objects.requireNonNull(structuralViolations, "structuralViolations"));
        Objects.requireNonNull(semantic, "semantic must not be null");
    }

    /** @return whether structural constraints failed (semantic evaluation was then skipped) */
    public boolean hasStructuralViolations() {
        return !structuralViolations.isEmpty();
    }

    /** @return {@code true} only if structure is valid and the semantic verdict is ACCEPTED */
    public boolean isValid() {
        return structuralViolations.isEmpty() && semantic.isValid();
    }

    /** @return whether the semantic evaluation was skipped because of structural violations */
    public boolean semanticSkipped() {
        return semantic.status() == ExecutionStatus.SKIPPED;
    }
}
