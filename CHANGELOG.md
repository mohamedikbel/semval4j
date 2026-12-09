# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses semantic versioning
(pre-1.0: minor versions may contain documented behaviour changes).

## [0.2.0] - 2026-12-09

### Added
- Programmatic API: `SemanticValidationEngine.evaluate` / `evaluateAsync` returning an immutable
  `SemanticValidationReport` with `ExecutionStatus`, `FailureCategory`, `SemanticVerdict`, attempts,
  duration, provider/model and correlation id.
- `SemanticValidator` (jakarta module): explicit semantic evaluation, async evaluation and combined
  deterministic-first validation (`CombinedValidationResult`), usable without Spring.
- Deterministic-first validation: `SemanticValidationScope`, `DeterministicFirstValidator`,
  `SemanticChecks` group; Spring property `semval4j.validation.order=deterministic-first`.
- `ResiliencePolicy`: bounded retries for transient failures, exponential back-off with full jitter,
  `Retry-After` support, overall deadline including retries and queueing, concurrency bound.
- `SemanticLimits`: max rules, max state size, max string length; refusals make zero provider calls.
- `SemanticEvaluationListener` and optional Micrometer metrics in the starter.
- `@SemanticValid(include = ...)` allow-list projection.
- Fake provider: `alwaysFail`, `failFirst`, `latency`.
- TypeSafe adapter: failure classification (timeout, rate limit with `Retry-After`, unavailable,
  authentication, bad request, invalid response, cancelled), `allowInsecureHttp`.
- Starter properties: timeouts, resilience, limits, validation order, metrics, insecure HTTP opt-in.
- Example application: expense classification (B), contradictions (C), asynchronous moderation with
  idempotency and human review (D), provider failure mapping to 503 (F), privacy-first allow-list (G).
- Evaluation dataset (draft), accuracy runner, metrics, overhead harness, JMH benchmarks
  (`-Pbenchmarks`).
- Opt-in live end-to-end tests against the real TypeSafe API (`TypeSafeLiveE2ETest`,
  `LiveProviderEndToEndTest`, `LiveProviderEvaluationTest`), enabled only when `TYPESAFE_API_KEY` is set.
- Documentation: user guide, architecture, threat model, migration guide, benchmarks, compatibility
  report, SECURITY, CONTRIBUTING, CODE_OF_CONDUCT, issue/PR templates.

### Fixed
- `NaN` and infinite thresholds were accepted and silently mis-classified every answer.
- A `null` property value caused a `NullPointerException` in `SemanticState` and `DecisionRequest`.
- `@SemanticIgnore` was not applied to nested objects and was ignored on JavaBean fields.
- A non-numeric provider score was read as `0.0` (a semantic rejection); duplicate JSON keys were
  collapsed; answers for unknown ids were accepted.
- Provider error messages could include provider payload; response bodies were unbounded.
- README referenced version 0.1.0.
- A connect timeout (including a request timeout expiring while connecting) is classified `TIMEOUT`,
  not `UNAVAILABLE` (found by the live end-to-end tests).
- Example application: `@PathVariable` without an explicit name failed without the `-parameters`
  compiler flag.

### Changed
- `SemValProviderException` carries a `FailureCategory` and optional `Retry-After`.
- TypeSafe adapter refuses plain HTTP to non-loopback hosts, never follows redirects, reports provider
  name `typesafe`.
- A rule `property` that does not exist on the validated type is a configuration error.
- Release profile: `autoPublish` disabled (manual publication after review), CycloneDX SBOM generation.
- CI: least-privilege permissions, benchmark module compilation, dependency review on pull requests.

## [0.1.1]
- Enriched module descriptions.

## [0.1.0]
- Initial release.
