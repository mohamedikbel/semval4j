package io.semval4j.examples.review;

import io.semval4j.core.policy.UncertainPolicy;
import io.semval4j.jakarta.SemanticIgnore;
import io.semval4j.jakarta.SemanticRule;
import io.semval4j.jakarta.SemanticValid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Example B - expense classification. Only {@code description} and {@code category} leave the
 * application ({@code include}); the amount and the bank details never do. The semantic check is a
 * plausibility signal for reviewers, never a financial approval.
 */
@SemanticValid(include = {"description", "category"}, value = {
        @SemanticRule(
                id = "category-match",
                question = "Does the expense description plausibly match the selected expense category?",
                property = "category",
                uncertain = UncertainPolicy.ERROR)
})
public record ExpenseClaim(
        @NotBlank @Size(max = 500) String description,
        @NotNull ExpenseCategory category,
        @NotNull @Positive BigDecimal amount,
        @SemanticIgnore String employeeIban) {
}
