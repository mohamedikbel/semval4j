package io.semval4j.benchmarks.evaluation;

import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.model.ExecutionStatus;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.model.SemanticValidationReport;
import io.semval4j.typesafe.TypeSafeSemanticProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Real-provider accuracy run and latency measurement (paid, network). Opt-in through
 * {@code TYPESAFE_API_KEY}. Writes {@code target/evaluation/accuracy-typesafe.json} and
 * {@code target/evaluation/latency-typesafe.json}. Accuracy numbers are only meaningful once the
 * dataset labels are human-reviewed (see the dataset README).
 */
@EnabledIfEnvironmentVariable(named = "TYPESAFE_API_KEY", matches = ".+")
class LiveProviderEvaluationTest {

    @Test
    void accuracyRunOnTheDataset() throws Exception {
        AccuracyEvaluation.main(new String[]{"typesafe", "0.85", "0.20", "target/evaluation"});
        assertTrue(Files.exists(Path.of("target/evaluation/accuracy-typesafe.json")));
    }

    @Test
    void latencySequentialAndConcurrent() throws Exception {
        SemanticValidationEngine engine = new SemanticValidationEngine(TypeSafeSemanticProvider.builder()
                .apiKey(System.getenv("TYPESAFE_API_KEY")).requestTimeout(Duration.ofSeconds(30)).build());
        SemanticState state = SemanticState.of(Map.of("rating", 4,
                "comment", "Very good overall, the charger is a bit slow."));
        List<SemanticRuleDefinition> rules = List.of(SemanticRuleDefinition.of("rating-consistency",
                "Is the sentiment of the review consistent with the numeric rating (1 = very negative, 5 = very positive)?"));

        List<SemanticValidationReport> sequential = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            sequential.add(engine.evaluate(state, rules));
        }
        List<SemanticValidationReport> concurrent = new ArrayList<>();
        long start = System.nanoTime();
        try (ExecutorService executor = Executors.newFixedThreadPool(4)) {
            List<Future<SemanticValidationReport>> futures = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                futures.add(executor.submit(() -> engine.evaluate(state, rules)));
            }
            for (Future<SemanticValidationReport> f : futures) {
                concurrent.add(f.get());
            }
        }
        double wallSeconds = (System.nanoTime() - start) / 1e9;

        String json = String.format(Locale.ROOT,
                "{\"date\":\"%s\",\"java\":\"%s\",\"os\":\"%s\",\"model\":\"jev-latest\",\"rules\":1,"
                        + "\"sequential\":%s,\"concurrent4\":%s,\"concurrentWallSeconds\":%.3f,"
                        + "\"concurrentThroughputPerSecond\":%.2f}",
                Instant.now(), System.getProperty("java.version"), System.getProperty("os.name"),
                stats(sequential), stats(concurrent), wallSeconds, concurrent.size() / wallSeconds);
        Files.createDirectories(Path.of("target/evaluation"));
        Files.writeString(Path.of("target/evaluation/latency-typesafe.json"), json);
        System.out.println(json);
        assertTrue(sequential.stream().filter(r -> r.status() == ExecutionStatus.COMPLETED).count() >= 18,
                "too many technical failures: " + json);
    }

    private static String stats(List<SemanticValidationReport> reports) {
        long[] ms = reports.stream().filter(SemanticValidationReport::isCompleted)
                .mapToLong(r -> r.duration().toMillis()).sorted().toArray();
        long failures = reports.stream().filter(r -> !r.isCompleted()).count();
        if (ms.length == 0) {
            return "{\"completed\":0,\"failures\":" + failures + "}";
        }
        return String.format(Locale.ROOT, "{\"completed\":%d,\"failures\":%d,\"p50Ms\":%d,\"p95Ms\":%d,\"maxMs\":%d,"
                        + "\"meanMs\":%.1f,\"firstCallMs\":%d}",
                ms.length, failures, ms[ms.length / 2], ms[Math.min(ms.length - 1, (int) Math.ceil(ms.length * 0.95) - 1)],
                ms[ms.length - 1], Arrays.stream(ms).average().orElse(0),
                reports.get(0).duration().toMillis());
    }
}
