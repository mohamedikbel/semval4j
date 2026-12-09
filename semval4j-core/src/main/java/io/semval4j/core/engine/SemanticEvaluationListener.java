package io.semval4j.core.engine;

import io.semval4j.core.model.SemanticValidationReport;

/**
 * Observation hook called once per evaluation, after it finished, with the
 * complete report. Implementations must be thread-safe and fast; exceptions
 * they throw are caught and ignored so that observation can never change a
 * validation outcome.
 *
 * <p>The report contains no semantic state and no provider payload, so it can
 * feed metrics, traces or audit logs without exposing user data.
 */
@FunctionalInterface
public interface SemanticEvaluationListener {

    /**
     * @param report the finished evaluation
     */
    void onEvaluation(SemanticValidationReport report);
}
