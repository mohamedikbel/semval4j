package io.semval4j.spring;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.semval4j.core.engine.SemanticEvaluationListener;
import io.semval4j.core.model.SemanticRuleResult;
import io.semval4j.core.model.SemanticValidationReport;

import java.util.Objects;

/**
 * Micrometer bridge for {@link SemanticValidationReport}s.
 *
 * <table>
 *   <caption>Meters (all tags have bounded cardinality)</caption>
 *   <tr><th>Name</th><th>Type</th><th>Tags</th></tr>
 *   <tr><td>{@code semval4j.evaluations}</td><td>counter</td><td>{@code status}, {@code verdict}, {@code provider}</td></tr>
 *   <tr><td>{@code semval4j.evaluation.duration}</td><td>timer</td><td>{@code status}, {@code provider}</td></tr>
 *   <tr><td>{@code semval4j.provider.calls}</td><td>counter</td><td>{@code provider}</td></tr>
 *   <tr><td>{@code semval4j.rule.outcomes}</td><td>counter</td><td>{@code outcome}</td></tr>
 * </table>
 *
 * <p>Never recorded: rule ids, questions, property values, user identifiers, correlation ids, provider
 * payloads. {@code status}, {@code verdict} and {@code outcome} are enums; {@code provider} is the
 * adapter name chosen by the application ({@code "unknown"} when the evaluation failed before a
 * provider answered).
 */
public final class MicrometerSemanticMetrics implements SemanticEvaluationListener {

    private final MeterRegistry registry;

    public MicrometerSemanticMetrics(MeterRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry must not be null");
    }

    @Override
    public void onEvaluation(SemanticValidationReport report) {
        String provider = report.provider() == null ? "unknown" : report.provider();
        String status = report.status().name();
        Counter.builder("semval4j.evaluations")
                .description("Semantic evaluations by execution status and verdict")
                .tag("status", status)
                .tag("verdict", report.verdict().name())
                .tag("provider", provider)
                .register(registry)
                .increment();
        Timer.builder("semval4j.evaluation.duration")
                .description("Wall-clock duration of semantic evaluations, including retries and queueing")
                .tag("status", status)
                .tag("provider", provider)
                .register(registry)
                .record(report.duration());
        if (report.attempts() > 0) {
            Counter.builder("semval4j.provider.calls")
                    .description("Physical provider calls, including retries")
                    .tag("provider", provider)
                    .register(registry)
                    .increment(report.attempts());
        }
        for (SemanticRuleResult result : report.results()) {
            Counter.builder("semval4j.rule.outcomes")
                    .description("Rule outcomes after threshold classification")
                    .tag("outcome", result.outcome().name())
                    .register(registry)
                    .increment();
        }
    }
}
