# SemVal4j user guide

This guide covers the behaviour you need to understand before running SemVal4j in production. The
[README](../README.md) has the overview and quick start.

## When does a remote call happen?

| Action | Provider call? |
|---|---|
| Constructing, copying, serializing, persisting an object without validation | **Never** |
| `Validator.validate(obj)` on a type annotated `@SemanticValid` | Yes, one call per object (plus retries if configured) |
| Spring MVC `@Valid @RequestBody` | Yes (in `deterministic-first` mode only if structural constraints pass) |
| Spring method validation (`@Validated` beans) on such a type | Yes |
| JPA / Hibernate ORM pre-persist / pre-update validation of an *entity* annotated `@SemanticValid` | **Yes** — keep semantic rules on DTOs, or disable lifecycle validation (`spring.jpa.properties.jakarta.persistence.validation.mode=none`), or validate inside `SemanticValidationScope.structuralOnly(...)` |
| `SemanticValidator.evaluate(obj)` / `evaluateAsync(...)` | Yes, explicitly |
| Object with no semantic rules, or a structural failure in deterministic-first mode | No |

Every call has a latency (tens to hundreds of milliseconds for a remote model, more under load), a
cost, and failure modes (timeout, rate limit, outage). Measure them for your provider; the
[benchmark harness](benchmarks/README.md) helps.

## Uncertainty is explicit

```
0.00 -------- failBelow -------- passAt -------- 1.00
      INVALID       UNCERTAIN        VALID
```

`score <= failBelow` → `INVALID`, `score >= passAt` → `VALID`, otherwise `UNCERTAIN`, resolved by the
rule's `UncertainPolicy`: `FAIL` (default), `PASS`, or `ERROR` (refuse to decide; the programmatic API
reports `REVIEW_REQUIRED`). Thresholds are validated at startup (finite, in [0, 1], `failBelow < passAt`).

Scores are **provider-reported scores**, not calibrated probabilities unless your own evaluation
shows otherwise. Set thresholds by measuring on your data.

## Provider failures are not validation failures

A timeout says nothing about the input. SemVal4j keeps the two apart:

- **Declarative (`@Valid`)**: technical failures are thrown (`SemValProviderException`, with a
  `FailureCategory` such as `TIMEOUT`, `RATE_LIMITED`, `UNAVAILABLE`, `AUTHENTICATION`,
  `INVALID_RESPONSE`), wrapped by the Bean Validation provider in a `ValidationException`. They never
  become constraint violations. Map them yourself, typically to HTTP 503.
- **Programmatic**: `SemanticValidationReport.status()` is `COMPLETED`, `TIMEOUT`, `PROVIDER_ERROR`,
  `RATE_LIMITED`, `CANCELLED`, `LIMIT_EXCEEDED` or `SKIPPED`. Only `COMPLETED` reports carry scores.

Suggested HTTP mapping (application code, see the example's `ValidationExceptionHandler`):
400 structural violation · 422 semantic rejection · 503 provider unavailable · 202 accepted for
asynchronous or human review.

## Deterministic-first validation

Structural constraints should reject bad input before any paid call. Three supported ways:

1. **Spring MVC**: `semval4j.validation.order=deterministic-first`.
2. **Any Jakarta code**: `Validator validator = DeterministicFirstValidator.wrap(jakartaValidator);`
   — a structural pass runs with semantic constraints disabled; if it reports violations, they are
   returned and **zero provider calls** are made; otherwise the semantic pass runs. Works with nested
   beans, `@Valid` cascades, collections and groups.
3. **Portable declarative**: `@GroupSequence({MyType.class, SemanticChecks.class})` with
   `@SemanticValid(groups = SemanticChecks.class, ...)`. Note that this also changes what JPA
   lifecycle validation does for entities.

Limits: method validation and `validateProperty` keep the collect-all behaviour; structural
constraints run twice for structurally valid objects with semantic rules.

## Explicit and asynchronous validation (no Spring needed)

```java
SemanticValidationEngine engine = SemanticValidationEngine.builder(provider)
        .resilience(ResiliencePolicy.builder()
                .maxAttempts(2)                                         // retries TIMEOUT/RATE_LIMITED/UNAVAILABLE only
                .backoff(Duration.ofMillis(100), Duration.ofSeconds(1)) // exponential, full jitter
                .deadline(Duration.ofSeconds(3))                        // whole evaluation, retries included
                .maxConcurrentEvaluations(32, Duration.ofMillis(100))
                .build())
        .limits(SemanticLimits.recommended())   // illustrative values: size them for your payloads
        .build();

SemanticValidator semanticValidator = new SemanticValidator(engine, jakartaValidator);

CombinedValidationResult<ExpenseClaim> result = semanticValidator.validate(claim); // deterministic-first
switch (result.semantic().verdict()) {
    case ACCEPTED        -> forwardToApproval(claim);   // a plausibility signal, not an approval
    case REJECTED        -> reject(result.semantic().failures());
    case REVIEW_REQUIRED -> queueForHumanReview(claim);
    case NOT_EVALUATED   -> retryLater(result.semantic().status());
}

CompletableFuture<SemanticValidationReport> pending =
        semanticValidator.evaluateAsync(post, executor);   // your executor; cancel() interrupts
```

The [example application](../semval4j-examples/product-review-api) shows a pending/worker/retry/
human-review workflow with idempotent processing (example D), using in-memory stand-ins for your
database and queue.

## Cost and abuse controls

- Deterministic-first: structurally invalid input costs nothing.
- `SemanticLimits`: maximum rules per object, estimated state size, longest string. Exceeding a limit
  makes zero provider calls (`LIMIT_EXCEEDED`).
- `maxConcurrentEvaluations`: bounds in-flight calls per engine; excess evaluations fail fast with
  `RATE_LIMITED` instead of queueing without bound.
- Retries are bounded, only for transient categories, and stop when a provider's `Retry-After` exceeds
  `maxBackoff` or the deadline.
- Per-user quotas, tenant budgets and rate limiting belong to your application (the core knows nothing
  about identity): decorate `SemanticDecisionProvider` or check before validating.
- `report.attempts()` counts physical provider calls; SemVal4j does not estimate money because
  providers bill in different units.

## Protecting sensitive data

- Prefer an allow-list: `@SemanticValid(include = {"comment", "rating"})`. Fields added later are then
  never sent by accident.
- `@SemanticIgnore` excludes a property at every nesting level (record components, getters, fields).
- Cycles, deep graphs (> 4 levels) and runtime proxies (lazy JPA entities) are rejected rather than
  traversed: validate DTOs.
- SemVal4j never logs the state, questions' answers, prompts or credentials. At `DEBUG` it logs
  evaluation metadata only (correlation id, status, call count, duration).
- Plain-HTTP endpoints for non-loopback hosts are refused; redirects are not followed.
- Using a privacy annotation does not make an application GDPR-compliant; sending data to a third-party
  model is a processing decision you must assess. Consider a local provider for sensitive data.

See the [threat model](security/threat-model.md) and [SECURITY.md](../SECURITY.md).

## Configuration reference (Spring Boot)

All properties are optional; defaults keep the 0.1.1 behaviour.

| Property | Default | Meaning |
|---|---|---|
| `semval4j.enabled` | `false` | Activate the auto-configuration |
| `semval4j.provider` | `typesafe` | Built-in provider (or declare your own `SemanticDecisionProvider` bean) |
| `semval4j.api-key` / `model` / `base-url` / `decisions-path` | — / `jev-latest` / TypeSafe / `/v1/systemone` | Provider settings |
| `semval4j.connect-timeout` / `request-timeout` | `5s` / `10s` | HTTP timeouts of one attempt |
| `semval4j.allow-insecure-http` | `false` | Allow `http://` to non-loopback hosts |
| `semval4j.validation.order` | `collect-all` | `deterministic-first` makes Spring MVC `@Valid` skip semantic rules when structure fails |
| `semval4j.resilience.max-attempts` | `1` | Attempts for transient failures |
| `semval4j.resilience.initial-backoff` / `max-backoff` | `200ms` / `2s` | Jittered exponential back-off bounds |
| `semval4j.resilience.deadline` | none | Budget of one evaluation, retries and queueing included |
| `semval4j.resilience.max-concurrent-evaluations` / `max-queue-wait` | `0` (unbounded) / `0ms` | Concurrency cap |
| `semval4j.limits.max-rules` / `max-state-characters` / `max-string-length` | `0` (unlimited) | Input limits checked before any call |
| `semval4j.metrics.enabled` | `true` | Micrometer metrics when a `MeterRegistry` exists |

## Observability

With Micrometer and a `MeterRegistry` present: `semval4j.evaluations` (tags `status`, `verdict`,
`provider`), `semval4j.evaluation.duration`, `semval4j.provider.calls`, `semval4j.rule.outcomes`
(tag `outcome`). No rule id, text, user identifier or correlation id is used as a tag. Without Spring,
register a `SemanticEvaluationListener` on the engine builder.

## Testing without a network

```java
FakeSemanticDecisionProvider provider = FakeSemanticDecisionProvider.builder()
        .answer("rating-consistency", 0.04)
        .defaultProbability(0.98)
        .failFirst(1, FailureCategory.UNAVAILABLE)   // simulate a transient outage
        .latency(Duration.ofMillis(20))
        .build();
```

The standard Maven build needs no credentials and makes no paid calls.

