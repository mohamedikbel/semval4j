package io.semval4j.benchmarks;

import io.semval4j.core.engine.ResiliencePolicy;
import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.model.SemanticAnswer;
import io.semval4j.core.model.SemanticDecisionResult;
import io.semval4j.core.model.SemanticQuestion;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.provider.SemanticDecisionProvider;
import io.semval4j.jakarta.SemanticRule;
import io.semval4j.jakarta.SemanticValid;
import io.semval4j.jakarta.SemanticValidator;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Dependency-free micro-measurement of SemVal4j's in-process overhead with an in-memory provider
 * (no network). Indicative only: it uses {@code System.nanoTime()} with warm-up, not JMH, so JIT
 * effects are not controlled as rigorously. Use {@link EngineOverheadBenchmark} (JMH) for publishable
 * numbers. Network latency of a real provider dominates these figures by orders of magnitude.
 */
public final class OverheadHarness {

    @SemanticValid({
            @SemanticRule(id = "rating-consistency", question = "Consistent?", property = "comment"),
            @SemanticRule(id = "product-relevance", question = "Relevant?", property = "comment")
    })
    public record Review(String product, int rating, String comment) {
    }

    private static final SemanticDecisionProvider PROVIDER = OverheadHarness::answer;

    private OverheadHarness() {
    }

    static SemanticDecisionResult answer(SemanticState state, List<SemanticQuestion> questions) {
        return new SemanticDecisionResult(questions.stream().map(q -> new SemanticAnswer(q.id(), 0.9, null)).toList(),
                "in-memory", "none");
    }

    public static void main(String[] args) {
        int iterations = args.length > 0 ? Integer.parseInt(args[0]) : 200_000;
        Review review = new Review("Samsung Galaxy S26", 5, "Excellent phone, fast, great screen, I recommend it!");
        SemanticState state = SemanticState.of(Map.of("product", review.product(), "rating", review.rating(),
                "comment", review.comment()));
        List<SemanticRuleDefinition> rules = List.of(SemanticRuleDefinition.of("rating-consistency", "Consistent?"),
                SemanticRuleDefinition.of("product-relevance", "Relevant?"));
        List<SemanticQuestion> questions = rules.stream().map(SemanticRuleDefinition::toQuestion).toList();

        SemanticValidationEngine plainEngine = new SemanticValidationEngine(PROVIDER);
        SemanticValidationEngine deadlineEngine = SemanticValidationEngine.builder(PROVIDER)
                .resilience(ResiliencePolicy.builder().deadline(java.time.Duration.ofSeconds(5)).build()).build();
        SemanticValidator programmatic = new SemanticValidator(plainEngine);

        System.out.printf(Locale.ROOT, "java=%s os=%s %s cpus=%d iterations=%d%n", System.getProperty("java.version"),
                System.getProperty("os.name"), System.getProperty("os.arch"),
                Runtime.getRuntime().availableProcessors(), iterations);
        measure("1. direct provider call (baseline)", iterations, () -> PROVIDER.evaluate(state, questions));
        measure("2. engine.validate (0.1.1 path)", iterations, () -> plainEngine.validate(state, rules));
        measure("3. engine.evaluate (report API)", iterations, () -> plainEngine.evaluate(state, rules));
        measure("4. engine.evaluate with deadline (virtual thread)", iterations / 4, () -> deadlineEngine.evaluate(state, rules));
        measure("5. SemanticValidator.evaluate (reflection mapping + engine)", iterations, () -> programmatic.evaluate(review));
    }

    private static void measure(String name, int iterations, Supplier<Object> action) {
        for (int i = 0; i < Math.min(iterations, 50_000); i++) {
            action.get();
        }
        long[] samples = new long[iterations];
        Object sink = null;
        for (int i = 0; i < iterations; i++) {
            long start = System.nanoTime();
            sink = action.get();
            samples[i] = System.nanoTime() - start;
        }
        Arrays.sort(samples);
        System.out.printf(Locale.ROOT, "%-58s p50=%7.2f us  p95=%7.2f us  p99=%7.2f us  (%s)%n", name,
                samples[iterations / 2] / 1000.0, samples[(int) (iterations * 0.95)] / 1000.0,
                samples[(int) (iterations * 0.99)] / 1000.0, sink == null ? "null" : "ok");
    }
}
