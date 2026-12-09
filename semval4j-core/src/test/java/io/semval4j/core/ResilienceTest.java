package io.semval4j.core;

import io.semval4j.core.engine.ResiliencePolicy;
import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.exception.SemValConfigurationException;
import io.semval4j.core.exception.SemValProviderException;
import io.semval4j.core.model.ExecutionStatus;
import io.semval4j.core.model.FailureCategory;
import io.semval4j.core.model.SemanticAnswer;
import io.semval4j.core.model.SemanticDecisionResult;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.model.SemanticValidationReport;
import io.semval4j.core.provider.SemanticDecisionProvider;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Bounded retries, deadlines, concurrency and async behaviour. */
class ResilienceTest {

    private static final SemanticState STATE = SemanticState.of(Map.of("comment", "ok"));
    private static final List<SemanticRuleDefinition> RULES = List.of(SemanticRuleDefinition.of("a", "q"));
    private final AtomicInteger calls = new AtomicInteger();

    private static SemanticDecisionResult ok(double score) {
        return new SemanticDecisionResult(List.of(new SemanticAnswer("a", score, null)), "t", "m");
    }

    /** Fails with the given categories in order, then answers 0.9. */
    private SemanticDecisionProvider failThenSucceed(FailureCategory... failures) {
        return (state, questions) -> {
            int n = calls.getAndIncrement();
            if (n < failures.length) {
                throw new SemValProviderException("simulated", failures[n]);
            }
            return ok(0.9);
        };
    }

    private static ResiliencePolicy retries(int attempts) {
        return ResiliencePolicy.builder().maxAttempts(attempts)
                .backoff(Duration.ofMillis(1), Duration.ofMillis(5)).build();
    }

    @Test
    void transientFailuresAreRetriedUpToMaxAttempts() {
        SemanticValidationReport report = SemanticValidationEngine
                .builder(failThenSucceed(FailureCategory.UNAVAILABLE, FailureCategory.TIMEOUT))
                .resilience(retries(3)).build()
                .evaluate(STATE, RULES);

        assertEquals(ExecutionStatus.COMPLETED, report.status());
        assertEquals(3, report.attempts());
        assertEquals(3, calls.get());
    }

    @Test
    void retriesStopAtMaxAttempts() {
        SemanticValidationReport report = SemanticValidationEngine
                .builder(failThenSucceed(FailureCategory.UNAVAILABLE, FailureCategory.UNAVAILABLE, FailureCategory.UNAVAILABLE))
                .resilience(retries(2)).build()
                .evaluate(STATE, RULES);

        assertEquals(ExecutionStatus.PROVIDER_ERROR, report.status());
        assertEquals(2, report.attempts());
        assertEquals(2, calls.get());
    }

    @Test
    void nonRetryableFailuresAreNeverRetried() {
        for (FailureCategory category : List.of(FailureCategory.AUTHENTICATION, FailureCategory.BAD_REQUEST,
                FailureCategory.INVALID_RESPONSE, FailureCategory.UNKNOWN)) {
            calls.set(0);
            SemanticValidationReport report = SemanticValidationEngine.builder(failThenSucceed(category))
                    .resilience(retries(5)).build().evaluate(STATE, RULES);
            assertEquals(1, calls.get(), category.name());
            assertEquals(category, report.failureCategory());
        }
    }

    @Test
    void semanticRejectionsAreNeverRetried() {
        SemanticDecisionProvider rejecting = (s, q) -> {
            calls.incrementAndGet();
            return ok(0.01);
        };
        SemanticValidationReport report = SemanticValidationEngine.builder(rejecting)
                .resilience(retries(5)).build().evaluate(STATE, RULES);
        assertEquals(ExecutionStatus.COMPLETED, report.status());
        assertEquals(1, calls.get());
    }

    @Test
    void retryAfterLongerThanMaxBackoffStopsRetrying() {
        SemanticDecisionProvider limited = (s, q) -> {
            calls.incrementAndGet();
            throw new SemValProviderException("429", FailureCategory.RATE_LIMITED, Duration.ofSeconds(30), null);
        };
        long start = System.nanoTime();
        SemanticValidationReport report = SemanticValidationEngine.builder(limited)
                .resilience(retries(3)).build().evaluate(STATE, RULES);

        assertEquals(ExecutionStatus.RATE_LIMITED, report.status());
        assertEquals(1, calls.get());
        assertTrue(Duration.ofNanos(System.nanoTime() - start).compareTo(Duration.ofSeconds(5)) < 0,
                "must not sleep for the requested 30 s");
    }

    @Test
    void shortRetryAfterIsHonoured() {
        AtomicInteger n = new AtomicInteger();
        List<Long> times = new ArrayList<>();
        SemanticDecisionProvider limitedOnce = (s, q) -> {
            times.add(System.nanoTime());
            if (n.getAndIncrement() == 0) {
                throw new SemValProviderException("429", FailureCategory.RATE_LIMITED, Duration.ofMillis(120), null);
            }
            return ok(0.9);
        };
        SemanticValidationReport report = SemanticValidationEngine.builder(limitedOnce)
                .resilience(ResiliencePolicy.builder().maxAttempts(2)
                        .backoff(Duration.ofMillis(1), Duration.ofMillis(500)).build())
                .build().evaluate(STATE, RULES);

        assertEquals(ExecutionStatus.COMPLETED, report.status());
        assertTrue(times.get(1) - times.get(0) >= TimeUnit.MILLISECONDS.toNanos(120), "Retry-After not honoured");
    }

    @Test
    void deadlineBoundsASlowProviderAndInterruptsIt() {
        AtomicBoolean interrupted = new AtomicBoolean();
        SemanticDecisionProvider slow = (s, q) -> {
            calls.incrementAndGet();
            try {
                Thread.sleep(5_000);
            } catch (InterruptedException e) {
                interrupted.set(true);
                throw new SemValProviderException("interrupted", FailureCategory.CANCELLED, e);
            }
            return ok(0.9);
        };
        long start = System.nanoTime();
        SemanticValidationReport report = SemanticValidationEngine.builder(slow)
                .resilience(ResiliencePolicy.builder().maxAttempts(3)
                        .backoff(Duration.ofMillis(1), Duration.ofMillis(5))
                        .deadline(Duration.ofMillis(200)).build())
                .build().evaluate(STATE, RULES);
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

        assertEquals(ExecutionStatus.TIMEOUT, report.status());
        assertTrue(elapsedMs < 2_000, "deadline not enforced: " + elapsedMs + " ms");
        assertEquals(1, calls.get(), "the deadline includes retries: no second attempt after expiry");
        waitUntil(interrupted::get);
        assertTrue(interrupted.get(), "the abandoned provider call must be interrupted");
    }

    @Test
    void deadlineIncludesBackoffPauses() {
        SemanticDecisionProvider alwaysUnavailable = (s, q) -> {
            calls.incrementAndGet();
            throw new SemValProviderException("503", FailureCategory.UNAVAILABLE);
        };
        long start = System.nanoTime();
        SemanticValidationReport report = SemanticValidationEngine.builder(alwaysUnavailable)
                .resilience(ResiliencePolicy.builder().maxAttempts(10)
                        .backoff(Duration.ofMillis(100), Duration.ofMillis(400))
                        .deadline(Duration.ofMillis(300)).build())
                .build().evaluate(STATE, RULES);

        assertTrue(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start) < 1_000);
        assertTrue(calls.get() < 10, "retries must stop when the deadline cannot accommodate the next pause");
        assertEquals(ExecutionStatus.PROVIDER_ERROR, report.status());
    }

    @Test
    void concurrencyBoundRejectsExcessEvaluationsWithoutCallingTheProvider() throws Exception {
        CountDownLatch inside = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        SemanticDecisionProvider blocking = (s, q) -> {
            calls.incrementAndGet();
            inside.countDown();
            try {
                release.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return ok(0.9);
        };
        SemanticValidationEngine engine = SemanticValidationEngine.builder(blocking)
                .resilience(ResiliencePolicy.builder().maxConcurrentEvaluations(1, Duration.ofMillis(50)).build())
                .build();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            CompletableFuture<SemanticValidationReport> first = engine.evaluateAsync(STATE, RULES, executor);
            assertTrue(inside.await(5, TimeUnit.SECONDS));

            SemanticValidationReport second = engine.evaluate(STATE, RULES);
            assertEquals(ExecutionStatus.RATE_LIMITED, second.status());
            assertEquals(FailureCategory.LOCAL_CAPACITY, second.failureCategory());
            assertEquals(0, second.attempts());

            release.countDown();
            assertEquals(ExecutionStatus.COMPLETED, first.get(5, TimeUnit.SECONDS).status());
        }
        assertEquals(1, calls.get());
        assertEquals(ExecutionStatus.COMPLETED, engine.evaluate(STATE, RULES).status(), "permit must be released");
    }

    @Test
    void manyConcurrentEvaluationsShareOneEngineSafely() throws Exception {
        SemanticDecisionProvider provider = (s, q) -> {
            calls.incrementAndGet();
            return ok(0.9);
        };
        SemanticValidationEngine engine = SemanticValidationEngine.builder(provider)
                .resilience(ResiliencePolicy.builder().maxConcurrentEvaluations(8, Duration.ofSeconds(5)).build())
                .build();
        List<CompletableFuture<SemanticValidationReport>> futures = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(16)) {
            for (int i = 0; i < 500; i++) {
                futures.add(engine.evaluateAsync(STATE, RULES, executor));
            }
            for (CompletableFuture<SemanticValidationReport> f : futures) {
                assertEquals(ExecutionStatus.COMPLETED, f.get(10, TimeUnit.SECONDS).status());
            }
        }
        assertEquals(500, calls.get());
    }

    @Test
    void cancellingTheAsyncFutureInterruptsTheEvaluation() throws Exception {
        CountDownLatch inside = new CountDownLatch(1);
        AtomicBoolean interrupted = new AtomicBoolean();
        SemanticDecisionProvider slow = (s, q) -> {
            inside.countDown();
            try {
                Thread.sleep(10_000);
            } catch (InterruptedException e) {
                interrupted.set(true);
                throw new SemValProviderException("interrupted", FailureCategory.CANCELLED, e);
            }
            return ok(0.9);
        };
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            CompletableFuture<SemanticValidationReport> future =
                    new SemanticValidationEngine(slow).evaluateAsync(STATE, RULES, executor);
            assertTrue(inside.await(5, TimeUnit.SECONDS));
            assertTrue(future.cancel(true));
            waitUntil(interrupted::get);
            assertTrue(interrupted.get());
        }
    }

    @Test
    void rejectedAsyncSubmissionYieldsRateLimitedReport() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.shutdown();
        SemanticValidationReport report = new SemanticValidationEngine((s, q) -> ok(0.9))
                .evaluateAsync(STATE, RULES, executor).get(1, TimeUnit.SECONDS);
        assertEquals(ExecutionStatus.RATE_LIMITED, report.status());
        assertEquals(FailureCategory.LOCAL_CAPACITY, report.failureCategory());
    }

    @Test
    void asyncWithoutConfiguredExecutorFailsFast() {
        assertThrows(IllegalStateException.class,
                () -> new SemanticValidationEngine((s, q) -> ok(0.9)).evaluateAsync(STATE, RULES));
    }

    @Test
    void invalidPoliciesAreRejected() {
        assertThrows(SemValConfigurationException.class, () -> ResiliencePolicy.builder().maxAttempts(0).build());
        assertThrows(SemValConfigurationException.class, () -> ResiliencePolicy.builder().maxAttempts(11).build());
        assertThrows(SemValConfigurationException.class,
                () -> ResiliencePolicy.builder().backoff(Duration.ofSeconds(2), Duration.ofSeconds(1)).build());
        assertThrows(SemValConfigurationException.class, () -> ResiliencePolicy.builder().deadline(Duration.ZERO).build());
        assertThrows(SemValConfigurationException.class,
                () -> ResiliencePolicy.builder().maxConcurrentEvaluations(-1, Duration.ZERO).build());
    }

    private static void waitUntil(java.util.function.BooleanSupplier condition) {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condition.getAsBoolean() && System.nanoTime() < end) {
            Thread.onSpinWait();
        }
    }
}
