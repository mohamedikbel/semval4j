package io.semval4j.core.engine;

import io.semval4j.core.exception.SemValConfigurationException;
import io.semval4j.core.exception.SemValException;
import io.semval4j.core.exception.SemValLimitExceededException;
import io.semval4j.core.exception.SemValProviderException;
import io.semval4j.core.exception.SemValUncertainException;
import io.semval4j.core.model.DecisionOutcome;
import io.semval4j.core.model.ExecutionStatus;
import io.semval4j.core.model.FailureCategory;
import io.semval4j.core.model.SemanticAnswer;
import io.semval4j.core.model.SemanticDecisionResult;
import io.semval4j.core.model.SemanticQuestion;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticRuleResult;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.model.SemanticValidationReport;
import io.semval4j.core.model.SemanticValidationResult;
import io.semval4j.core.policy.UncertainPolicy;
import io.semval4j.core.provider.ProviderExceptions;
import io.semval4j.core.provider.SemanticDecisionProvider;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Core semantic validation engine.
 *
 * <p>All rules of one object are batched into a single provider call. Each
 * provider score is classified into {@link DecisionOutcome#VALID},
 * {@link DecisionOutcome#UNCERTAIN} or {@link DecisionOutcome#INVALID} using the
 * rule thresholds, and the rule's {@code UncertainPolicy} decides whether an
 * uncertain result passes, fails or requires a decision by the application.
 *
 * <p>Two entry points share the same evaluation logic:
 * <ul>
 *   <li>{@link #validate(SemanticState, List)}: the 0.1.1 contract used by the Jakarta
 *   integration; technical failures are thrown as exceptions.</li>
 *   <li>{@link #evaluate(SemanticState, List)} / {@link #evaluateAsync}: the programmatic API;
 *   technical failures are returned as a {@link SemanticValidationReport} whose
 *   {@link ExecutionStatus} is not {@code COMPLETED}.</li>
 * </ul>
 *
 * <p>The engine is immutable and thread-safe. {@code new SemanticValidationEngine(provider)}
 * behaves exactly like 0.1.1: no limits, one attempt, no deadline, no concurrency bound.
 * Use {@link #builder(SemanticDecisionProvider)} to configure {@link SemanticLimits},
 * {@link ResiliencePolicy} and {@link SemanticEvaluationListener}s.
 */
public final class SemanticValidationEngine {

    private static final System.Logger LOG = System.getLogger(SemanticValidationEngine.class.getName());

    private final SemanticDecisionProvider provider;
    private final SemanticLimits limits;
    private final ResiliencePolicy resilience;
    private final List<SemanticEvaluationListener> listeners;
    private final ExecutorService asyncExecutor;
    private final Semaphore permits;

    /**
     * Creates an engine with the 0.1.1 behaviour (no limits, single attempt, no deadline).
     *
     * @param provider the Decision Model provider, never {@code null}
     */
    public SemanticValidationEngine(SemanticDecisionProvider provider) {
        this(new Builder(provider));
    }

    private SemanticValidationEngine(Builder builder) {
        this.provider = Objects.requireNonNull(builder.provider, "provider must not be null");
        this.limits = builder.limits;
        this.resilience = builder.resilience;
        this.listeners = List.copyOf(builder.listeners);
        this.asyncExecutor = builder.asyncExecutor;
        this.permits = resilience.maxConcurrentEvaluations() > 0
                ? new Semaphore(resilience.maxConcurrentEvaluations(), true)
                : null;
    }

    /**
     * @param provider the Decision Model provider, never {@code null}
     * @return a builder for a configured engine
     */
    public static Builder builder(SemanticDecisionProvider provider) {
        return new Builder(provider);
    }

    /** @return the configured limits */
    public SemanticLimits limits() {
        return limits;
    }

    /** @return the configured resilience policy */
    public ResiliencePolicy resilience() {
        return resilience;
    }

    /**
     * Validates one object state against all given rules (0.1.1 contract).
     *
     * @param state snapshot of the validated object
     * @param rules semantic rules declared on the object, may be empty
     * @return the per-rule results; never {@code null}
     * @throws SemValConfigurationException  for duplicate rule ids
     * @throws SemValProviderException       when the provider fails, times out or answers inconsistently;
     *                                       {@link SemValProviderException#category()} tells which
     * @throws SemValLimitExceededException  when a configured limit refuses the evaluation
     * @throws SemValUncertainException      when a rule is uncertain with policy ERROR
     */
    public SemanticValidationResult validate(SemanticState state, List<SemanticRuleDefinition> rules) {
        Execution execution = execute(state, rules, null);
        if (execution.failure() != null) {
            throw execution.failure();
        }
        for (SemanticRuleResult result : execution.report().results()) {
            if (result.outcome() == DecisionOutcome.UNCERTAIN && result.rule().uncertain() == UncertainPolicy.ERROR) {
                throw new SemValUncertainException(result.rule().id(), result.probability());
            }
        }
        return new SemanticValidationResult(execution.report().results());
    }

    /**
     * Evaluates one object state and reports the outcome without throwing for technical failures.
     *
     * @param state snapshot of the validated object
     * @param rules semantic rules, may be empty (a {@code COMPLETED} report without results is returned)
     * @return the report; never {@code null}
     * @throws SemValConfigurationException for duplicate rule ids
     */
    public SemanticValidationReport evaluate(SemanticState state, List<SemanticRuleDefinition> rules) {
        return evaluate(state, rules, null);
    }

    /**
     * Same as {@link #evaluate(SemanticState, List)} with a caller-supplied correlation id
     * (for example a request or message id). The id must not contain user data.
     *
     * @param correlationId identifier copied into the report, generated when {@code null} or blank
     * @return the report; never {@code null}
     */
    public SemanticValidationReport evaluate(SemanticState state, List<SemanticRuleDefinition> rules,
                                             String correlationId) {
        return execute(state, rules, correlationId).report();
    }

    /**
     * Asynchronous evaluation on the executor configured with {@link Builder#asyncExecutor}.
     *
     * @return a future completed with the report; cancelling it interrupts the evaluation
     * @throws IllegalStateException when no executor was configured
     */
    public CompletableFuture<SemanticValidationReport> evaluateAsync(SemanticState state,
                                                                     List<SemanticRuleDefinition> rules) {
        if (asyncExecutor == null) {
            throw new IllegalStateException(
                    "No async executor configured: use builder().asyncExecutor(...) or evaluateAsync(state, rules, executor)");
        }
        return evaluateAsync(state, rules, asyncExecutor);
    }

    /**
     * Asynchronous evaluation on the given executor. The engine never creates thread pools of its
     * own; the caller owns the executor and its lifecycle. When the executor rejects the task the
     * returned future completes with a {@link ExecutionStatus#RATE_LIMITED} report (backpressure).
     *
     * <p>This is independent of Jakarta Bean Validation, which is synchronous by specification.
     *
     * @param executor executor running the evaluation, never {@code null}
     * @return a future completed with the report; cancelling it interrupts the evaluation
     * @throws SemValConfigurationException for duplicate rule ids (checked before submission)
     */
    public CompletableFuture<SemanticValidationReport> evaluateAsync(SemanticState state,
                                                                     List<SemanticRuleDefinition> rules,
                                                                     ExecutorService executor) {
        Objects.requireNonNull(state, "state must not be null");
        Objects.requireNonNull(rules, "rules must not be null");
        Objects.requireNonNull(executor, "executor must not be null");
        checkUniqueRuleIds(rules);
        String correlationId = newCorrelationId(null);

        CompletableFuture<SemanticValidationReport> result = new CompletableFuture<>();
        Future<?> task;
        try {
            task = executor.submit(() -> {
                try {
                    result.complete(evaluate(state, rules, correlationId));
                } catch (Throwable t) {
                    result.completeExceptionally(t);
                }
            });
        } catch (RejectedExecutionException e) {
            SemanticValidationReport rejected = new SemanticValidationReport(ExecutionStatus.RATE_LIMITED, List.of(),
                    null, null, Duration.ZERO, 0, FailureCategory.LOCAL_CAPACITY, correlationId);
            notifyListeners(rejected);
            result.complete(rejected);
            return result;
        }
        result.whenComplete((report, error) -> {
            if (result.isCancelled()) {
                task.cancel(true);
            }
        });
        return result;
    }

    // ------------------------------------------------------------------ evaluation

    private Execution execute(SemanticState state, List<SemanticRuleDefinition> rules, String requestedId) {
        Objects.requireNonNull(state, "state must not be null");
        Objects.requireNonNull(rules, "rules must not be null");
        checkUniqueRuleIds(rules);

        String correlationId = newCorrelationId(requestedId);
        long start = System.nanoTime();

        if (rules.isEmpty()) {
            return finish(new Execution(report(ExecutionStatus.COMPLETED, List.of(), null, null, start, 0, null,
                    correlationId), null));
        }

        SemValLimitExceededException limitFailure = checkLimits(state, rules);
        if (limitFailure != null) {
            return finish(new Execution(report(ExecutionStatus.LIMIT_EXCEEDED, List.of(), null, null, start, 0,
                    FailureCategory.INPUT_LIMIT, correlationId), limitFailure));
        }

        long deadlineNanos = resilience.hasDeadline() ? start + resilience.deadline().toNanos() : Long.MAX_VALUE;

        boolean acquired = false;
        if (permits != null) {
            long wait = Math.min(resilience.maxQueueWait().toNanos(), remaining(deadlineNanos));
            try {
                acquired = permits.tryAcquire(Math.max(0, wait), TimeUnit.NANOSECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return finish(failure(new SemValProviderException("Semantic evaluation interrupted while queued",
                        FailureCategory.CANCELLED, e), start, 0, correlationId));
            }
            if (!acquired) {
                return finish(new Execution(report(ExecutionStatus.RATE_LIMITED, List.of(), null, null, start, 0,
                        FailureCategory.LOCAL_CAPACITY, correlationId),
                        new SemValLimitExceededException("maxConcurrentEvaluations",
                                "Too many concurrent semantic evaluations (limit "
                                        + resilience.maxConcurrentEvaluations() + ")")));
            }
        }
        try {
            return finish(attempt(state, rules, correlationId, start, deadlineNanos));
        } finally {
            if (acquired) {
                permits.release();
            }
        }
    }

    private Execution attempt(SemanticState state, List<SemanticRuleDefinition> rules, String correlationId,
                              long start, long deadlineNanos) {
        List<SemanticQuestion> questions = rules.stream().map(SemanticRuleDefinition::toQuestion).toList();
        int attempts = 0;
        while (true) {
            if (remaining(deadlineNanos) <= 0) {
                return failure(deadlineExceeded(), start, attempts, correlationId);
            }
            attempts++;
            try {
                SemanticDecisionResult decision = callProvider(state, questions, deadlineNanos);
                List<SemanticRuleResult> results = classify(decision, rules);
                return new Execution(report(ExecutionStatus.COMPLETED, results, decision.provider(), decision.model(),
                        start, attempts, null, correlationId), null);
            } catch (SemValProviderException e) {
                if (e.category() == FailureCategory.CANCELLED || !e.isRetryable()
                        || attempts >= resilience.maxAttempts()) {
                    return failure(e, start, attempts, correlationId);
                }
                Optional<Duration> pause = backoff(attempts, e.retryAfter());
                if (pause.isEmpty() || pause.get().toNanos() >= remaining(deadlineNanos)) {
                    return failure(e, start, attempts, correlationId);
                }
                try {
                    TimeUnit.NANOSECONDS.sleep(pause.get().toNanos());
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return failure(new SemValProviderException("Semantic evaluation interrupted during back-off",
                            FailureCategory.CANCELLED, ie), start, attempts, correlationId);
                }
            }
        }
    }

    private SemanticDecisionResult callProvider(SemanticState state, List<SemanticQuestion> questions,
                                                long deadlineNanos) {
        if (deadlineNanos == Long.MAX_VALUE) {
            return invokeProvider(state, questions);
        }
        FutureTask<SemanticDecisionResult> task = new FutureTask<>(() -> invokeProvider(state, questions));
        Thread.ofVirtual().name("semval4j-evaluation").start(task);
        try {
            return task.get(Math.max(0, remaining(deadlineNanos)), TimeUnit.NANOSECONDS);
        } catch (TimeoutException e) {
            task.cancel(true);
            throw deadlineExceeded();
        } catch (InterruptedException e) {
            task.cancel(true);
            Thread.currentThread().interrupt();
            throw new SemValProviderException("Semantic evaluation interrupted", FailureCategory.CANCELLED, e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof SemValProviderException providerException) {
                throw providerException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new SemValProviderException("Decision provider call failed", FailureCategory.UNKNOWN, cause);
        }
    }

    private SemanticDecisionResult invokeProvider(SemanticState state, List<SemanticQuestion> questions) {
        SemanticDecisionResult decision = ProviderExceptions.wrap(() -> provider.evaluate(state, questions));
        if (decision == null) {
            throw new SemValProviderException("Decision provider returned null", FailureCategory.INVALID_RESPONSE);
        }
        return decision;
    }

    private static List<SemanticRuleResult> classify(SemanticDecisionResult decision, List<SemanticRuleDefinition> rules) {
        Map<String, SemanticAnswer> answersById = new HashMap<>();
        for (SemanticAnswer answer : decision.answers()) {
            if (answersById.putIfAbsent(answer.id(), answer) != null) {
                throw new SemValProviderException("Provider returned duplicate answer id: '" + answer.id() + "'",
                        FailureCategory.INVALID_RESPONSE);
            }
        }
        List<SemanticRuleResult> results = new ArrayList<>(rules.size());
        for (SemanticRuleDefinition rule : rules) {
            SemanticAnswer answer = answersById.get(rule.id());
            if (answer == null) {
                throw new SemValProviderException("Provider returned no answer for rule '" + rule.id() + "'",
                        FailureCategory.INVALID_RESPONSE);
            }
            DecisionOutcome outcome = answer.outcome() != null
                    ? answer.outcome()
                    : rule.outcomeFor(answer.probability());
            results.add(new SemanticRuleResult(rule, answer.probability(), outcome, passed(rule, outcome)));
        }
        if (answersById.size() != rules.size()) {
            Set<String> ruleIds = new HashSet<>();
            rules.forEach(rule -> ruleIds.add(rule.id()));
            for (String answerId : answersById.keySet()) {
                if (!ruleIds.contains(answerId)) {
                    throw new SemValProviderException("Provider returned an answer for unknown id: '" + answerId + "'",
                            FailureCategory.INVALID_RESPONSE);
                }
            }
        }
        return results;
    }

    private static boolean passed(SemanticRuleDefinition rule, DecisionOutcome outcome) {
        return switch (outcome) {
            case VALID -> true;
            case INVALID -> false;
            case UNCERTAIN -> rule.uncertain() == UncertainPolicy.PASS;
        };
    }

    private SemValLimitExceededException checkLimits(SemanticState state, List<SemanticRuleDefinition> rules) {
        if (limits.maxRules() > 0 && rules.size() > limits.maxRules()) {
            return new SemValLimitExceededException("maxRules",
                    "Too many semantic rules: " + rules.size() + " > " + limits.maxRules());
        }
        if (limits.maxStateCharacters() > 0 || limits.maxStringLength() > 0) {
            StateSize size = StateSize.of(state.values());
            if (limits.maxStringLength() > 0 && size.longestString() > limits.maxStringLength()) {
                return new SemValLimitExceededException("maxStringLength",
                        "A semantic state value is too long: " + size.longestString() + " > " + limits.maxStringLength());
            }
            if (limits.maxStateCharacters() > 0 && size.characters() > limits.maxStateCharacters()) {
                return new SemValLimitExceededException("maxStateCharacters",
                        "Semantic state is too large: ~" + size.characters() + " > " + limits.maxStateCharacters());
            }
        }
        return null;
    }

    private Optional<Duration> backoff(int attempt, Optional<Duration> retryAfter) {
        Duration max = resilience.maxBackoff();
        if (retryAfter.isPresent() && retryAfter.get().compareTo(max) > 0) {
            return Optional.empty();
        }
        long bound = resilience.initialBackoff().toNanos();
        for (int i = 1; i < attempt && bound < max.toNanos(); i++) {
            bound = Math.min(max.toNanos(), bound * 2);
        }
        long jittered = bound <= 0 ? 0 : ThreadLocalRandom.current().nextLong(bound + 1);
        long pause = Math.max(jittered, retryAfter.map(Duration::toNanos).orElse(0L));
        return Optional.of(Duration.ofNanos(pause));
    }

    private static long remaining(long deadlineNanos) {
        return deadlineNanos == Long.MAX_VALUE ? Long.MAX_VALUE : deadlineNanos - System.nanoTime();
    }

    private static SemValProviderException deadlineExceeded() {
        return new SemValProviderException("Semantic evaluation deadline exceeded", FailureCategory.TIMEOUT);
    }

    private static Execution failure(SemValProviderException e, long start, int attempts, String correlationId) {
        return new Execution(report(statusOf(e.category()), List.of(), null, null, start, attempts, e.category(),
                correlationId), e);
    }

    private static ExecutionStatus statusOf(FailureCategory category) {
        return switch (category) {
            case TIMEOUT -> ExecutionStatus.TIMEOUT;
            case RATE_LIMITED, LOCAL_CAPACITY -> ExecutionStatus.RATE_LIMITED;
            case CANCELLED -> ExecutionStatus.CANCELLED;
            case INPUT_LIMIT -> ExecutionStatus.LIMIT_EXCEEDED;
            default -> ExecutionStatus.PROVIDER_ERROR;
        };
    }

    private static SemanticValidationReport report(ExecutionStatus status, List<SemanticRuleResult> results,
                                                   String provider, String model, long start, int attempts,
                                                   FailureCategory category, String correlationId) {
        return new SemanticValidationReport(status, results, provider, model,
                Duration.ofNanos(System.nanoTime() - start), attempts, category, correlationId);
    }

    private Execution finish(Execution execution) {
        SemanticValidationReport report = execution.report();
        if (LOG.isLoggable(System.Logger.Level.DEBUG)) {
            // Metadata only: never the state, the questions' answers or provider payloads.
            LOG.log(System.Logger.Level.DEBUG, "semval4j evaluation {0}: status={1}, provider calls={2}, duration={3} ms",
                    report.correlationId(), report.status(), report.attempts(), report.duration().toMillis());
        }
        notifyListeners(report);
        return execution;
    }

    private void notifyListeners(SemanticValidationReport report) {
        for (SemanticEvaluationListener listener : listeners) {
            try {
                listener.onEvaluation(report);
            } catch (RuntimeException ignored) {
                // Observation must never change a validation outcome.
            }
        }
    }

    private static void checkUniqueRuleIds(List<SemanticRuleDefinition> rules) {
        Set<String> seen = new HashSet<>();
        for (SemanticRuleDefinition rule : rules) {
            Objects.requireNonNull(rule, "rules must not contain null");
            if (!seen.add(rule.id())) {
                throw new SemValConfigurationException("Duplicate semantic rule id: '" + rule.id() + "'");
            }
        }
    }

    private static String newCorrelationId(String requested) {
        return requested == null || requested.isBlank() ? UUID.randomUUID().toString() : requested;
    }

    /** Report plus the exception the synchronous API throws for it. */
    private record Execution(SemanticValidationReport report, SemValException failure) {
    }

    /** Fluent builder of a configured engine. */
    public static final class Builder {

        private final SemanticDecisionProvider provider;
        private SemanticLimits limits = SemanticLimits.unlimited();
        private ResiliencePolicy resilience = ResiliencePolicy.none();
        private final List<SemanticEvaluationListener> listeners = new ArrayList<>();
        private ExecutorService asyncExecutor;

        private Builder(SemanticDecisionProvider provider) {
            this.provider = Objects.requireNonNull(provider, "provider must not be null");
        }

        /** Local input and cost guards, default {@link SemanticLimits#unlimited()}. */
        public Builder limits(SemanticLimits limits) {
            this.limits = Objects.requireNonNull(limits, "limits must not be null");
            return this;
        }

        /** Retry, deadline and concurrency policy, default {@link ResiliencePolicy#none()}. */
        public Builder resilience(ResiliencePolicy resilience) {
            this.resilience = Objects.requireNonNull(resilience, "resilience must not be null");
            return this;
        }

        /** Adds an observation listener. */
        public Builder listener(SemanticEvaluationListener listener) {
            this.listeners.add(Objects.requireNonNull(listener, "listener must not be null"));
            return this;
        }

        /**
         * Executor used by {@link SemanticValidationEngine#evaluateAsync(SemanticState, List)}.
         * The application owns it and shuts it down.
         */
        public Builder asyncExecutor(ExecutorService executor) {
            this.asyncExecutor = Objects.requireNonNull(executor, "executor must not be null");
            return this;
        }

        /** @return the engine */
        public SemanticValidationEngine build() {
            return new SemanticValidationEngine(this);
        }
    }
}
