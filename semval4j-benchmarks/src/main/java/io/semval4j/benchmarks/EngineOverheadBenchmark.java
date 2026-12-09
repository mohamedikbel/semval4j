package io.semval4j.benchmarks;

import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.model.SemanticQuestion;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.model.SemanticValidationReport;
import io.semval4j.core.model.SemanticDecisionResult;
import io.semval4j.jakarta.SemanticValidator;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * JMH measurement of in-process overhead (in-memory provider, no network).
 * Run: {@code mvn -Pbenchmarks -pl semval4j-benchmarks -am package} then
 * {@code java -jar semval4j-benchmarks/target/benchmarks.jar -rf json}.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 10, time = 1)
@Fork(2)
public class EngineOverheadBenchmark {

    private final OverheadHarness.Review review =
            new OverheadHarness.Review("Samsung Galaxy S26", 5, "Excellent phone, fast, great screen!");
    private final SemanticState state = SemanticState.of(Map.of("product", review.product(),
            "rating", review.rating(), "comment", review.comment()));
    private final List<SemanticRuleDefinition> rules = List.of(
            SemanticRuleDefinition.of("rating-consistency", "Consistent?"),
            SemanticRuleDefinition.of("product-relevance", "Relevant?"));
    private final List<SemanticQuestion> questions = rules.stream().map(SemanticRuleDefinition::toQuestion).toList();
    private final SemanticValidationEngine engine = new SemanticValidationEngine(OverheadHarness::answer);
    private final SemanticValidator validator = new SemanticValidator(engine);

    @Benchmark
    public SemanticDecisionResult directProvider() {
        return OverheadHarness.answer(state, questions);
    }

    @Benchmark
    public SemanticValidationReport engineEvaluate() {
        return engine.evaluate(state, rules);
    }

    @Benchmark
    public SemanticValidationReport programmaticWithMapping() {
        return validator.evaluate(review);
    }
}
