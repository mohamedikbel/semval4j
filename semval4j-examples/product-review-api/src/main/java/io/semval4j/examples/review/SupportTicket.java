package io.semval4j.examples.review;

import io.semval4j.jakarta.SemanticRule;
import io.semval4j.jakarta.SemanticValid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Example C - contradiction between two free-text fields. */
@SemanticValid({
        @SemanticRule(
                id = "summary-details-consistency",
                question = "Do the summary and the details describe the same issue without contradicting each other?",
                property = "details")
})
public record SupportTicket(
        @NotBlank @Size(max = 200) String summary,
        @NotBlank @Size(max = 4000) String details) {
}
