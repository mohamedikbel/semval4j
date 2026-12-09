# Architecture

```mermaid
flowchart LR
    subgraph App["Application"]
        MVC["Spring MVC @Valid"]
        SVC["Application service"]
        WRK["Async worker"]
    end
    subgraph Jakarta["semval4j-jakarta"]
        DFV["DeterministicFirstValidator"]
        SOV["SemanticObjectValidator<br/>(ConstraintValidator)"]
        SV["SemanticValidator<br/>(programmatic)"]
        MAP["SemanticStateMapper<br/>(include / @SemanticIgnore)"]
        SCOPE["SemanticValidationScope<br/>(thread-bound)"]
    end
    subgraph Core["semval4j-core (JDK only)"]
        ENG["SemanticValidationEngine<br/>limits · retries · deadline · concurrency"]
        RPT["SemanticValidationReport<br/>ExecutionStatus · Verdict"]
        SPI["SemanticDecisionProvider SPI"]
        LST["SemanticEvaluationListener"]
    end
    subgraph Adapters
        LC["semval4j-langchain4j<br/>DecisionModel port"]
        TS["semval4j-typesafe<br/>HTTP, error classification"]
        FAKE["semval4j-test<br/>Fake provider"]
    end
    STARTER["semval4j-spring-boot-starter<br/>properties · MVC · Micrometer"]

    MVC --> DFV --> SOV
    SVC --> SV
    WRK --> SV
    SOV --> SCOPE
    SOV --> MAP
    SV --> MAP
    SOV --> ENG
    SV --> ENG
    ENG --> SPI
    ENG --> RPT
    ENG --> LST
    SPI -.implemented by.-> LC
    LC --> TS
    SPI -.implemented by.-> FAKE
    STARTER --> ENG
    STARTER --> DFV
    TS -->|HTTPS| EXT[("Decision Model provider")]
```

## Dependency direction

`core` ← `jakarta`, `langchain4j`, `test` ← `typesafe` (via `langchain4j`) ← `spring-boot-starter`.
The core never depends on an integration; it has no dependency beyond the JDK.

## Evaluation pipeline (one object)

1. **Rules** are read from `@SemanticValid` (cached per class) and validated (ids, thresholds,
   referenced properties).
2. **State** is captured on the calling thread by `SemanticStateMapper`: allow-list, `@SemanticIgnore`
   at every level, depth and cycle limits, proxy rejection, nulls preserved.
3. **Limits** (rules, state size, string length) are checked: refusal = zero provider calls.
4. **Concurrency permit** acquired within `maxQueueWait` (bounded by the deadline).
5. **Provider call**: one batched request; with a deadline, on a virtual thread that is abandoned and
   interrupted at expiry. Transient failures are retried with jittered exponential back-off within the
   deadline.
6. **Strict response validation**: missing, duplicate or unknown answer ids and invalid scores are
   `INVALID_RESPONSE`; a batch is all-or-nothing.
7. **Classification**: score → `VALID` / `UNCERTAIN` / `INVALID` by thresholds; `UncertainPolicy`
   decides `passed`.
8. **Report** (immutable, no payload) delivered to listeners (metrics) and returned, or converted into
   the 0.1.1 synchronous contract (result or exception) for the Jakarta path.

## Thread safety and lifecycle

Engines, validators, providers and the TypeSafe `HttpClient` are immutable or thread-safe and meant to
be shared. The engine never creates thread pools: asynchronous evaluation runs on an executor owned by
the caller; deadline enforcement uses one short-lived virtual thread per attempt.
`SemanticEngines` is a static locator because Bean Validation instantiates constraint validators
itself; the Spring starter registers and clears it with the application context.
