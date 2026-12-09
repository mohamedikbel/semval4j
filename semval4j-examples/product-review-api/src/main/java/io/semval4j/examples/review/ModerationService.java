package io.semval4j.examples.review;

import io.semval4j.core.model.SemanticValidationReport;
import io.semval4j.jakarta.SemanticValidator;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Example D - application-managed asynchronous moderation.
 *
 * <ol>
 *   <li>The controller validates structure synchronously and stores the submission as PENDING (202).</li>
 *   <li>A worker evaluates it semantically with {@link SemanticValidator#evaluateAsync}.</li>
 *   <li>Short transient failures are retried by the engine ({@code semval4j.resilience.*}); longer outages
 *   are retried here, later, a bounded number of times. A technical failure never rejects a post.</li>
 *   <li>Uncertain decisions (policy ERROR) go to human review.</li>
 *   <li>Processing is idempotent: duplicate submissions (same idempotency key) and duplicate deliveries of
 *   the same work item are no-ops once the submission left PENDING.</li>
 * </ol>
 *
 * <p>The in-memory map and executor stand in for the application's database and queue (Kafka, a
 * transactional outbox, ...). SemVal4j itself has no dependency on any of them.
 */
@Service
public class ModerationService implements DisposableBean {

    /** Lifecycle of a submission. */
    public enum Status { PENDING, PUBLISHED, REJECTED, HUMAN_REVIEW, FAILED }

    /** Stored submission. */
    public record Submission(String id, ForumPost post, Status status, int technicalFailures, String lastFailure) {
        Submission with(Status newStatus, int failures, String failure) {
            return new Submission(id, post, newStatus, failures, failure);
        }
    }

    static final int MAX_TECHNICAL_FAILURES = 3;
    private static final Duration RETRY_DELAY = Duration.ofMillis(200);

    private final SemanticValidator semanticValidator;
    private final Map<String, Submission> store = new ConcurrentHashMap<>();
    private final Map<String, Boolean> inFlight = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public ModerationService(SemanticValidator semanticValidator) {
        this.semanticValidator = semanticValidator;
    }

    /** Stores the post as PENDING once per idempotency key and schedules its evaluation. */
    public Submission submit(String idempotencyKey, ForumPost post) {
        boolean[] created = {false};
        Submission submission = store.computeIfAbsent(idempotencyKey, key -> {
            created[0] = true;
            return new Submission(key, post, Status.PENDING, 0, null);
        });
        if (created[0]) {
            deliver(idempotencyKey);
        }
        return submission;
    }

    /** Processes one work item; safe to call any number of times (duplicate deliveries). */
    public void deliver(String id) {
        Submission current = store.get(id);
        if (current == null || current.status() != Status.PENDING || inFlight.putIfAbsent(id, Boolean.TRUE) != null) {
            return;
        }
        semanticValidator.evaluateAsync(current.post(), executor)
                .whenComplete((report, error) -> {
                    Submission updated = store.computeIfPresent(id, (key, sub) ->
                            sub.status() != Status.PENDING ? sub : apply(sub, report, error));
                    inFlight.remove(id);
                    if (updated != null && updated.status() == Status.PENDING) {
                        CompletableFuture.delayedExecutor(RETRY_DELAY.toMillis(), TimeUnit.MILLISECONDS, executor)
                                .execute(() -> deliver(id));
                    }
                });
    }

    public Optional<Submission> find(String id) {
        return Optional.ofNullable(store.get(id));
    }

    private static Submission apply(Submission submission, SemanticValidationReport report, Throwable error) {
        if (error == null) {
            switch (report.verdict()) {
                case ACCEPTED:
                    return submission.with(Status.PUBLISHED, submission.technicalFailures(), null);
                case REJECTED:
                    return submission.with(Status.REJECTED, submission.technicalFailures(), null);
                case REVIEW_REQUIRED:
                    return submission.with(Status.HUMAN_REVIEW, submission.technicalFailures(), null);
                default:
                    break;
            }
        }
        String reason = error != null ? error.getClass().getSimpleName() : report.status().name();
        int failures = submission.technicalFailures() + 1;
        Status next = failures >= MAX_TECHNICAL_FAILURES ? Status.FAILED : Status.PENDING;
        return submission.with(next, failures, reason);
    }

    @Override
    public void destroy() {
        executor.shutdownNow();
    }
}
