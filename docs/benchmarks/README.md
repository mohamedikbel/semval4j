# Benchmarks and evaluation

All figures below come from the raw files in [`results/`](results/). They were measured on
2026-12-09 on a developer workstation (Windows 10; CPU not recorded) and are indicative: rerun them on
your own hardware and provider before drawing conclusions.

## In-process overhead (JMH)

Microsoft OpenJDK 21.0.9, JMH 1.37, average time, 2 forks × (5 warm-up + 10 measurement iterations
of 1 s), 1 thread, in-memory provider (no network). Raw file: `results/2026-12-09-jmh-java21.json`.

| Benchmark | µs/op (± 99.9 % CI) |
|---|---|
| Direct provider call (baseline) | 0.093 ± 0.017 |
| `engine.evaluate` (2 rules) | 1.638 ± 0.027 |
| `SemanticValidator.evaluate` (reflection mapping + engine) | 2.797 ± 0.404 |
| Hibernate Validator, same shape, **no semantic rule** | 0.964 ± 0.059 |
| `@Valid` collect-all, valid input | 3.315 ± 0.068 |
| `@Valid` deterministic-first, valid input | 4.766 ± 0.207 |
| `@Valid` collect-all, structurally invalid input (provider still called) | 5.527 ± 0.717 |
| `@Valid` deterministic-first, structurally invalid input (no provider call) | 2.186 ± 0.030 |

SemVal4j adds about 2.4 µs to a Hibernate Validator call. Deterministic-first costs about 1.5 µs more on
valid input (structural constraints run twice) and saves the provider call on invalid input, which
dominates as soon as a real provider is involved.

## Real provider latency

TypeSafe System One API, model `jev-latest`, one rule per call. Raw file:
`results/2026-12-09-latency-typesafe-jev-latest.json`. Only 20 calls per mode: not a load test.

| Mode | Completed / failures | p50 | p95 | max |
|---|---|---|---|---|
| Sequential, 20 calls | 20 / 0 | 131 ms | 148 ms | 152 ms |
| 4 threads, 20 calls (≈ 30 evaluations/s) | 20 / 0 | 128 ms | 146 ms | 149 ms |

## Accuracy on the evaluation dataset

Dataset: `semval4j-benchmarks/src/main/resources/datasets/semantic-validation-eval-v1.jsonl`
(47 synthetic cases, calibration/test split). Thresholds `passAt=0.85`, `failBelow=0.20`; uncertain
scores count as abstentions. Raw file: `results/2026-12-09-accuracy-typesafe-jev-latest.json`.

| Split | Non-ambiguous | Decided | Coverage | Accuracy (decided) | False acceptance | False rejection | Brier |
|---|---|---|---|---|---|---|---|
| calibration | 12 | 11 | 0.917 | 1.00 | 0.00 | 0.00 | 0.014 |
| test | 25 | 23 | 0.920 | 1.00 | 0.00 | 0.00 | 0.008 |

All decided test cases were correct, including the adversarial (6/6), multilingual (6/6) and sarcasm
(2/2) slices. Of the 9 ambiguous test cases, 5 were scored uncertain.

**Limits.** The labels have not yet been reviewed by independent human annotators (a
[review kit](../../semval4j-benchmarks/src/main/resources/datasets/review/README.md) is provided), the
dataset is small and synthetic, and 23/23 is compatible with a true accuracy well below 100 % (95 %
lower bound ≈ 85 %). Provider scores are not calibrated probabilities. Treat these numbers as a sanity
check, not as a production accuracy claim.

## Reproducing

```bash
mvn -Pbenchmarks,jmh -pl semval4j-benchmarks -am verify            # JMH → semval4j-benchmarks/target/jmh-results.json
TYPESAFE_API_KEY=... mvn -Pbenchmarks -pl semval4j-benchmarks -am verify   # latency + accuracy → target/evaluation/
```

When publishing new results, include hardware, runtime, versions, model identifier, region and date.
