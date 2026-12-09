package io.semval4j.examples.review;

import io.semval4j.core.model.SemanticValidationReport;
import io.semval4j.jakarta.CombinedValidationResult;
import io.semval4j.jakarta.SemanticValidator;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Explicit semantic validation in the application layer (no {@code @Valid}): the controller sees and
 * decides every outcome, including provider unavailability. A positive semantic verdict only means
 * "description consistent with category"; the claim still goes to the normal approval workflow.
 */
@RestController
public class ExpenseController {

    private final SemanticValidator semanticValidator;

    public ExpenseController(SemanticValidator semanticValidator) {
        this.semanticValidator = semanticValidator;
    }

    @PostMapping("/expenses")
    public ResponseEntity<Map<String, Object>> submit(@RequestBody ExpenseClaim claim) {
        CombinedValidationResult<ExpenseClaim> result = semanticValidator.validate(claim);
        if (result.hasStructuralViolations()) {
            return ResponseEntity.badRequest().body(Map.of("errors", result.structuralViolations().stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage()).sorted().toList()));
        }
        SemanticValidationReport semantic = result.semantic();
        return switch (semantic.verdict()) {
            case ACCEPTED -> ResponseEntity.ok(Map.of("status", "category-consistent",
                    "approval", "pending-human-approval"));
            case REJECTED -> ResponseEntity.unprocessableEntity().body(Map.of("status", "category-mismatch"));
            case REVIEW_REQUIRED -> ResponseEntity.accepted().body(Map.of("status", "manual-review"));
            case NOT_EVALUATED -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("status", "semantic-check-unavailable", "reason", semantic.status().name()));
        };
    }
}
