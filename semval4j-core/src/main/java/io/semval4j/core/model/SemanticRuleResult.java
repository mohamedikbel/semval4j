package io.semval4j.core.model;

import java.util.Objects;

/**
 * Evaluated outcome of one semantic rule, after threshold classification and
 * application of the {@code UncertainPolicy}.
 *
 * @param rule        the rule that was evaluated
 * @param probability score returned by the provider for YES, in [0, 1]; a provider-reported
 *                    score, not a calibrated probability unless the provider documents it
 * @param outcome     threshold classification of the probability
 * @param passed      whether the rule passed after applying the uncertainty policy
 */
public record SemanticRuleResult(
        SemanticRuleDefinition rule,
        double probability,
        DecisionOutcome outcome,
        boolean passed) {

    public SemanticRuleResult {
        Objects.requireNonNull(rule, "rule must not be null");
        Objects.requireNonNull(outcome, "outcome must not be null");
    }

    /**
     * Alias of {@link #probability()} with a name that does not suggest calibration.
     *
     * @return the raw provider-reported score
     */
    public double score() {
        return probability;
    }
}
