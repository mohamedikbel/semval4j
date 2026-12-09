<div align="center">

# SemVal4j

**Java validates structure. SemVal4j validates meaning.**

Semantic validation for Jakarta Bean Validation: yes/no rules answered by Decision Models,
with explicit uncertainty, deterministic-first ordering and strict separation of technical failures.

[![Maven Central](https://img.shields.io/badge/Maven%20Central-v0.2.0-blue)](https://central.sonatype.com/artifact/io.github.mohamedikbel/semval4j-core/0.2.0)
[![GitHub release](https://img.shields.io/github/v/release/mohamedikbel/semval4j)](https://github.com/mohamedikbel/semval4j/releases/tag/v0.2.0)
[![CI](https://github.com/mohamedikbel/semval4j/actions/workflows/ci.yml/badge.svg)](https://github.com/mohamedikbel/semval4j/actions/workflows/ci.yml)
[![Java 21+](https://img.shields.io/badge/Java-21%2B-blue)](docs/compatibility.md)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

[Quick start](#quick-start) · [How it works](#how-it-works) · [Performance](#performance) ·
[User guide](docs/guide.md) · [Changelog](CHANGELOG.md)

</div>

---

```java
@SemanticValid(include = {"rating", "comment"}, value = @SemanticRule(
        id = "rating-consistency",
        question = "Is the sentiment of the review consistent with the numeric rating?",
        property = "comment"))
public record ProductReview(@NotBlank String product,
                            @Min(1) @Max(5) int rating,
                            @NotBlank @Size(max = 2000) String comment) {}
```

`@NotBlank` and `@Min` check the shape of the data. `@SemanticRule` checks what it *means*: a 1-star
review saying "excellent, I recommend it" is structurally valid and semantically inconsistent.

## Features

- **Plain Jakarta Bean Validation.** Keep using `@Valid`; semantic failures are ordinary
  `ConstraintViolation`s attached to the property you choose.
- **Deterministic first.** Structural constraints run first; invalid input never reaches the model and
  costs nothing.
- **Uncertainty is explicit.** Scores are classified as `VALID`, `UNCERTAIN` or `INVALID` with your
  thresholds; uncertain cases can fail, pass or go to human review.
- **Failures are not verdicts.** A timeout, a rate limit or an outage is reported as a technical status,
  never as "invalid input".
- **Bounded by design.** Timeouts, an overall deadline, retries only for transient failures, a
  concurrency cap and input-size limits.
- **Privacy controls.** Allow-list the fields sent to the provider; `@SemanticIgnore` works at every
  nesting level; nothing sensitive is logged.
- **Explicit and async APIs** for application services and workers, with or without Spring.
- **Provider-neutral core** (JDK only), with a TypeSafe/Jev adapter, a Spring Boot starter, Micrometer
  metrics and an offline fake provider for tests.

## Quick start

### Spring Boot

```xml
<dependency>
  <groupId>io.github.mohamedikbel</groupId>
  <artifactId>semval4j-spring-boot-starter</artifactId>
  <version>0.2.0</version>
</dependency>
```

```yaml
semval4j:
  enabled: true
  provider: typesafe
  api-key: ${TYPESAFE_API_KEY}
  validation:
    order: deterministic-first
  resilience:
    max-attempts: 2
    deadline: 3s
```

```java
@PostMapping("/reviews")
ResponseEntity<Void> create(@Valid @RequestBody ProductReview review) { ... }
```

Structural errors are rejected without a provider call; semantic rejections come back as violations
(map them to 422); an unavailable provider surfaces as an exception (map it to 503). The
[example application](semval4j-examples/product-review-api) shows the complete mapping.

### Plain Java

```java
SemanticValidationEngine engine = SemanticValidationEngine.builder(
                TypeSafeSemanticProvider.builder().apiKey(System.getenv("TYPESAFE_API_KEY")).build())
        .resilience(ResiliencePolicy.builder().maxAttempts(2).deadline(Duration.ofSeconds(3)).build())
        .build();

SemanticValidator validator = new SemanticValidator(engine, jakartaValidator);
CombinedValidationResult<ProductReview> result = validator.validate(review);

switch (result.semantic().verdict()) {
    case ACCEPTED        -> save(review);
    case REJECTED        -> reject(result.semantic().failures());
    case REVIEW_REQUIRED -> sendToModeration(review);
    case NOT_EVALUATED   -> retryLater(result.semantic().status());   // timeout, outage, rate limit...
}
```

### Tests without a network

```java
FakeSemanticDecisionProvider provider = FakeSemanticDecisionProvider.builder()
        .answer("rating-consistency", 0.04)
        .failFirst(1, FailureCategory.UNAVAILABLE)
        .build();
```

## How it works

```
0.00 ─────── failBelow ─────── passAt ─────── 1.00
      INVALID        UNCERTAIN        VALID
```

1. Jakarta validates the structure; with deterministic-first, semantic rules are skipped if it fails.
2. The object's allowed fields are captured once; all rules of the object go to the provider in **one
   batched call**.
3. Each score is classified with the rule's thresholds; the rule's `UncertainPolicy` decides what an
   uncertain score means.
4. The result is either violations (`@Valid`) or a `SemanticValidationReport` with an execution status,
   a verdict, per-rule scores, attempts and duration.

Network calls happen only when an object is validated: never on construction, serialization or
persistence without validation. The [user guide](docs/guide.md) lists every trigger (including JPA
lifecycle validation) and explains failure handling, limits, privacy and observability.

## Performance

Measured on 2026-12-09; raw data and methodology in [docs/benchmarks](docs/benchmarks/README.md).

| In-process cost (JMH, Java 21, in-memory provider) | µs/op |
|---|---|
| Hibernate Validator alone, no semantic rule | 0.96 |
| `@Valid` with one semantic rule (collect-all) | 3.32 |
| `@Valid` deterministic-first, structurally invalid input — no provider call | 2.19 |
| `engine.evaluate`, two rules | 1.64 |

| Real provider (TypeSafe System One, `jev-latest`, workstation) | p50 | p95 |
|---|---|---|
| One rule, 20 sequential calls | 131 ms | 148 ms |
| One rule, 20 calls on 4 threads (≈ 30 evaluations/s) | 128 ms | 146 ms |

The library's own overhead is a few microseconds; the provider call dominates, which is why
deterministic-first and input limits matter.

**Accuracy.** On a small synthetic dataset (47 cases, not yet human-reviewed), `jev-latest` decided 23
of 25 clear test cases, all correctly, and abstained on 2, including adversarial, multilingual and
sarcastic inputs. This shows the thresholds behave sensibly; it is not a production accuracy claim.
See the [evaluation notes](docs/benchmarks/README.md#real-provider-accuracy-on-the-draft-dataset--executed-with-strong-caveats).

## Modules

| Artifact | Purpose |
|---|---|
| `semval4j-core` | Engine, report model, thresholds, limits, resilience, provider SPI. JDK only. |
| `semval4j-jakarta` | `@SemanticValid`, `@SemanticRule`, `@SemanticIgnore`, `DeterministicFirstValidator`, `SemanticValidator`. |
| `semval4j-typesafe` | Jev / TypeSafe System One provider over HTTPS. |
| `semval4j-langchain4j` | Small decision-model port and batching adapter (no LangChain4j dependency). |
| `semval4j-spring-boot-starter` | Auto-configuration, properties, MVC deterministic-first, Micrometer metrics. |
| `semval4j-test` | Deterministic fake provider with failure and latency simulation. |

All modules require Java 21+. Tested with Spring Boot 3.3, Hibernate Validator 8 and Java 21 and 25
([compatibility](docs/compatibility.md)).

## When not to use SemVal4j

Semantic decisions are probabilistic: they can be wrong, vary between calls and change when the
provider updates its model. Do not use SemVal4j for authorization, financial or accounting decisions,
security invariants, database constraints, or any rule that must be correct every time. Keep a
deterministic rule or a human in charge of consequential decisions, and remember that every evaluated
field is sent to the configured provider.

## Documentation

- [User guide](docs/guide.md): remote-call triggers, failures, deterministic-first, async, cost, privacy, metrics
- [Architecture](docs/architecture.md)
- [Security and threat model](docs/security/threat-model.md)
- [Benchmarks and evaluation](docs/benchmarks/README.md)
- [Compatibility](docs/compatibility.md) and [migration from 0.1.1](docs/migration/0.1.1-to-0.2.0.md)

## Contributing

Contributions are welcome: read [CONTRIBUTING.md](CONTRIBUTING.md) and the
[code of conduct](CODE_OF_CONDUCT.md). Report vulnerabilities privately as described in
[SECURITY.md](SECURITY.md).

```bash
mvn verify                       # offline, no credentials needed
TYPESAFE_API_KEY=... mvn verify  # also runs the live end-to-end tests
```

## License

[Apache License 2.0](LICENSE)
