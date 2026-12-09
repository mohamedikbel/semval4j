package io.semval4j.jakarta;

/**
 * Validation group for semantic constraints, for the portable declarative
 * deterministic-first pattern based on {@code @GroupSequence}:
 *
 * <pre>{@code
 * @GroupSequence({ProductReview.class, SemanticChecks.class})
 * @SemanticValid(groups = SemanticChecks.class, value = { ... })
 * public record ProductReview(@NotBlank String comment, @Min(1) @Max(5) int rating) {}
 * }</pre>
 *
 * <p>Redefining the default group sequence of {@code ProductReview} makes {@code @Valid} (which
 * validates the {@code Default} group) evaluate the structural constraints first and stop before
 * {@code SemanticChecks} when any of them fails. Beware that the redefined sequence also applies to
 * every other trigger of the {@code Default} group, including JPA lifecycle validation if the type is
 * an entity. See the README section "Deterministic-first validation".
 */
public interface SemanticChecks {
}
