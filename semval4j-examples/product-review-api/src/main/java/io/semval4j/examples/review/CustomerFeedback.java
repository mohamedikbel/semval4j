package io.semval4j.examples.review;

import io.semval4j.jakarta.SemanticIgnore;
import io.semval4j.jakarta.SemanticRule;
import io.semval4j.jakarta.SemanticValid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Example G - privacy-first validation. The allow-list sends only {@code message}; contact data never
 * leaves the application, even if a future field is added without {@link SemanticIgnore}.
 */
@SemanticValid(include = "message", value = {
        @SemanticRule(id = "constructive", question = "Is the message feedback about the service rather than spam?",
                property = "message")
})
public record CustomerFeedback(
        @NotBlank String message,
        @Email @SemanticIgnore String email,
        String phone) {
}
