package io.semval4j.examples.review;

import io.semval4j.core.policy.UncertainPolicy;
import io.semval4j.jakarta.SemanticRule;
import io.semval4j.jakarta.SemanticValid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Example D - content moderated asynchronously; uncertain decisions go to human review. */
@SemanticValid({
        @SemanticRule(
                id = "on-topic",
                question = "Is the post a genuine contribution about the forum topic rather than spam or abuse?",
                property = "body",
                uncertain = UncertainPolicy.ERROR)
})
public record ForumPost(@NotBlank @Size(max = 120) String title, @NotBlank @Size(max = 5000) String body) {
}
