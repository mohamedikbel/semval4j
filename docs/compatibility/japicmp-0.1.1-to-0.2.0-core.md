
# Compatibility Report

![semver MINOR](https://img.shields.io/badge/semver-MINOR-orange?logo=semver "semver MINOR")

## Summary

> [!WARNING]
>
> Compatible changes found while checking backward compatibility of version `0.2.0-SNAPSHOT` with the previous version `0.1.1`.

<details markdown="1">
<summary>Expand to see options used.</summary>

- **Report only summary**: No
- **Report only changes**: Yes
- **Report only binary-incompatible changes**: No
- **Access modifier filter**: `PROTECTED`
- **Old archives**:
  - ![semval4j-core 0.1.1](https://img.shields.io/badge/semval4j_core-0.1.1-blue "semval4j-core 0.1.1")
- **New archives**:
  - ![semval4j-core 0.2.0-SNAPSHOT](https://img.shields.io/badge/semval4j_core-0.2.0_SNAPSHOT-blue "semval4j-core 0.2.0-SNAPSHOT")
- **Evaluate annotations**: Yes
- **Include synthetic classes and class members**: No
- **Include specific elements**: No
- **Exclude specific elements**: No
- **Ignore all missing classes**: No
- **Ignore specific missing classes**: No
- **Treat changes as errors**:
  - Any changes: No
  - Binary incompatible changes: No
  - Source incompatible changes: No
  - Incompatible changes caused by excluded classes: Yes
  - Semantically incompatible changes: No
  - Semantically incompatible changes, including development versions: No
- **Classpath mode**: `ONE_COMMON_CLASSPATH`
- **Old classpath**:
```

```
- **New classpath**:
```

```

</details>


## Results

| Status   | Type                                                       | Serialization                       | Compatibility Changes |
|----------|------------------------------------------------------------|-------------------------------------|-----------------------|
| Added    | [io.semval4j.core.engine.ResiliencePolicy]                 | ![Not serializable]                 | ![Method added to public class] |
| Added    | [io.semval4j.core.engine.ResiliencePolicy$Builder]         | ![Not serializable]                 | ![Method added to public class] |
| Added    | [io.semval4j.core.engine.SemanticEvaluationListener]       | ![Not serializable]                 | ![Annotation added]   |
| Added    | [io.semval4j.core.engine.SemanticLimits]                   | ![Not serializable]                 | ![Method added to public class] |
| Modified | [io.semval4j.core.engine.SemanticValidationEngine]         | ![Not serializable]                 | ![Method added to public class] |
| Added    | [io.semval4j.core.engine.SemanticValidationEngine$Builder] | ![Not serializable]                 | ![Method added to public class] |
| Added    | [io.semval4j.core.exception.SemValLimitExceededException]  | ![Compatible]                       | ![Interface added] ![Method added to public class] |
| Modified | [io.semval4j.core.exception.SemValProviderException]       | ![Default serialversionuid changed] | ![Method added to public class] |
| Added    | [io.semval4j.core.model.ExecutionStatus]                   | ![Compatible]                       | ![Interface added] ![Method added to public class] |
| Added    | [io.semval4j.core.model.FailureCategory]                   | ![Compatible]                       | ![Interface added] ![Method added to public class] |
| Modified | [io.semval4j.core.model.SemanticRuleResult]                | ![Not serializable]                 | ![Method added to public class] |
| Added    | [io.semval4j.core.model.SemanticValidationReport]          | ![Not serializable]                 | ![Method added to public class] |
| Added    | [io.semval4j.core.model.SemanticVerdict]                   | ![Compatible]                       | ![Interface added] ![Method added to public class] |

<details markdown="1">
<summary>Expand for details.</summary>

___

<a id="user-content-io.semval4j.core.engine.resiliencepolicy"></a>
### `io.semval4j.core.engine.ResiliencePolicy`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                | Type      | Name                   | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|--------------------------|-----------|------------------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`public`** | **Class** | **`ResiliencePolicy`** | **[`Record`]** | **JDK 21** | ![Not serializable] | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|-------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`ResiliencePolicy`**(`int`, [`Duration`], [`Duration`], [`Duration`], `int`, [`Duration`]) |  |  | ![No changes] |


#### Methods

| Status | Modifiers                 | Generics | Type                     | Method                           | Annotations | Throws | Compatibility Changes |
|--------|---------------------------|----------|--------------------------|----------------------------------|-------------|--------|-----------------------|
| Added  | **`static`** **`public`** |          | **[`Builder`]**          | **`builder`**()                  |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`Duration`]**         | **`deadline`**()                 |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`**  |          | **`boolean`**            | **`equals`**([`Object`])         |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **`boolean`**            | **`hasDeadline`**()              |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`**  |          | **`int`**                | **`hashCode`**()                 |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`Duration`]**         | **`initialBackoff`**()           |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **`int`**                | **`maxAttempts`**()              |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`Duration`]**         | **`maxBackoff`**()               |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **`int`**                | **`maxConcurrentEvaluations`**() |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`Duration`]**         | **`maxQueueWait`**()             |             |        | ![Method added to public class] |
| Added  | **`static`** **`public`** |          | **[`ResiliencePolicy`]** | **`none`**()                     |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`**  |          | **[`String`]**           | **`toString`**()                 |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.core.engine.resiliencepolicy$builder"></a>
### `io.semval4j.core.engine.ResiliencePolicy$Builder`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                             | Type      | Name          | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|---------------------------------------|-----------|---------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`static`** **`public`** | **Class** | **`Builder`** | **[`Object`]** | **JDK 21** | ![Not serializable] | ![No changes]         |


#### Methods

| Status | Modifiers    | Generics | Type                     | Method                                              | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|--------------------------|-----------------------------------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **[`Builder`]**          | **`backoff`**([`Duration`], [`Duration`])           |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`ResiliencePolicy`]** | **`build`**()                                       |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`Builder`]**          | **`deadline`**([`Duration`])                        |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`Builder`]**          | **`maxAttempts`**(`int`)                            |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`Builder`]**          | **`maxConcurrentEvaluations`**(`int`, [`Duration`]) |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.core.engine.semanticevaluationlistener"></a>
### `io.semval4j.core.engine.SemanticEvaluationListener`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                   | Type          | Name                             | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|-----------------------------|---------------|----------------------------------|----------------|------------|---------------------|-----------------------|
| Added  | **`public`** **`abstract`** | **Interface** | **`SemanticEvaluationListener`** | **[`Object`]** | **JDK 21** | ![Not serializable] | ![Annotation added]   |


#### Annotations

| Status | Annotation                  | Compatibility Changes |
|--------|-----------------------------|-----------------------|
| Added  | **[`FunctionalInterface`]** | ![No changes]         |


#### Methods

| Status | Modifiers                   | Generics | Type       | Method                                           | Annotations | Throws | Compatibility Changes |
|--------|-----------------------------|----------|------------|--------------------------------------------------|-------------|--------|-----------------------|
| Added  | **`public`** **`abstract`** |          | **`void`** | **`onEvaluation`**([`SemanticValidationReport`]) |             |        | ![No changes]         |

___

<a id="user-content-io.semval4j.core.engine.semanticlimits"></a>
### `io.semval4j.core.engine.SemanticLimits`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                | Type      | Name                 | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|--------------------------|-----------|----------------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`public`** | **Class** | **`SemanticLimits`** | **[`Record`]** | **JDK 21** | ![Not serializable] | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor                               | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|-------------------------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`SemanticLimits`**(`int`, `int`, `int`) |             |        | ![No changes]         |


#### Methods

| Status | Modifiers                 | Generics | Type                   | Method                     | Annotations | Throws | Compatibility Changes |
|--------|---------------------------|----------|------------------------|----------------------------|-------------|--------|-----------------------|
| Added  | **`final`** **`public`**  |          | **`boolean`**          | **`equals`**([`Object`])   |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`**  |          | **`int`**              | **`hashCode`**()           |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **`int`**              | **`maxRules`**()           |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **`int`**              | **`maxStateCharacters`**() |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **`int`**              | **`maxStringLength`**()    |             |        | ![Method added to public class] |
| Added  | **`static`** **`public`** |          | **[`SemanticLimits`]** | **`recommended`**()        |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`**  |          | **[`String`]**         | **`toString`**()           |             |        | ![Method added to public class] |
| Added  | **`static`** **`public`** |          | **[`SemanticLimits`]** | **`unlimited`**()          |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.core.engine.semanticvalidationengine"></a>
### `io.semval4j.core.engine.SemanticValidationEngine`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status   | Modifiers        | Type  | Name                       | Extends    | JDK    | Serialization       | Compatibility Changes |
|----------|------------------|-------|----------------------------|------------|--------|---------------------|-----------------------|
| Modified | `final` `public` | Class | `SemanticValidationEngine` | [`Object`] | JDK 21 | ![Not serializable] | ![No changes]         |


#### Methods

| Status | Modifiers                 | Generics | Type                                                | Method                                      | Annotations | Throws | Compatibility Changes |
|--------|---------------------------|----------|-----------------------------------------------------|---------------------------------------------|-------------|--------|-----------------------|
| Added  | **`static`** **`public`** |          | **[`Builder`][1]**                                  | **`builder`**([`SemanticDecisionProvider`]) |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`SemanticValidationReport`]**                    | **`evaluate`**([`SemanticState`], [`List<SemanticRuleDefinition>`]) |  |  | ![Method added to public class] |
| Added  | **`public`**              |          | **[`SemanticValidationReport`]**                    | **`evaluate`**([`SemanticState`], [`List<SemanticRuleDefinition>`], [`String`]) |  |  | ![Method added to public class] |
| Added  | **`public`**              |          | **[`CompletableFuture<SemanticValidationReport>`]** | **`evaluateAsync`**([`SemanticState`], [`List<SemanticRuleDefinition>`]) |  |  | ![Method added to public class] |
| Added  | **`public`**              |          | **[`CompletableFuture<SemanticValidationReport>`]** | **`evaluateAsync`**([`SemanticState`], [`List<SemanticRuleDefinition>`], [`ExecutorService`]) |  |  | ![Method added to public class] |
| Added  | **`public`**              |          | **[`SemanticLimits`]**                              | **`limits`**()                              |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`ResiliencePolicy`]**                            | **`resilience`**()                          |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.core.engine.semanticvalidationengine$builder"></a>
### `io.semval4j.core.engine.SemanticValidationEngine$Builder`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                             | Type      | Name          | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|---------------------------------------|-----------|---------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`static`** **`public`** | **Class** | **`Builder`** | **[`Object`]** | **JDK 21** | ![Not serializable] | ![No changes]         |


#### Methods

| Status | Modifiers    | Generics | Type                             | Method                                         | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|----------------------------------|------------------------------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **[`Builder`][1]**               | **`asyncExecutor`**([`ExecutorService`])       |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`SemanticValidationEngine`]** | **`build`**()                                  |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`Builder`][1]**               | **`limits`**([`SemanticLimits`])               |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`Builder`][1]**               | **`listener`**([`SemanticEvaluationListener`]) |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`Builder`][1]**               | **`resilience`**([`ResiliencePolicy`])         |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.core.exception.semvallimitexceededexception"></a>
### `io.semval4j.core.exception.SemValLimitExceededException`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers    | Type      | Name                               | Extends                 | JDK        | Serialization | Compatibility Changes |
|--------|--------------|-----------|------------------------------------|-------------------------|------------|---------------|-----------------------|
| Added  | **`public`** | **Class** | **`SemValLimitExceededException`** | **[`SemValException`]** | **JDK 21** | ![Compatible] | ![Interface added]    |


#### Implemented Interfaces

| Status | Interface            | Compatibility Changes |
|--------|----------------------|-----------------------|
| Added  | **[`Serializable`]** | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor                                                | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|------------------------------------------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`SemValLimitExceededException`**([`String`], [`String`]) |             |        | ![No changes]         |


#### Methods

| Status | Modifiers    | Generics | Type           | Method        | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|----------------|---------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **[`String`]** | **`limit`**() |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.core.exception.semvalproviderexception"></a>
### `io.semval4j.core.exception.SemValProviderException`

- [X] Binary-compatible
- [X] Source-compatible
- [ ] Serialization-compatible

| Status   | Modifiers | Type  | Name                      | Extends             | JDK    | Serialization                       | Compatibility Changes |
|----------|-----------|-------|---------------------------|---------------------|--------|-------------------------------------|-----------------------|
| Modified | `public`  | Class | `SemValProviderException` | [`SemValException`] | JDK 21 | ![Default serialversionuid changed] | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor                                                    | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|----------------------------------------------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`SemValProviderException`**([`String`], [`FailureCategory`], [`Duration`], [`Throwable`]) |  |  | ![No changes] |
| Added  | **`public`** |          | **`SemValProviderException`**([`String`], [`FailureCategory`]) |             |        | ![No changes]         |
| Added  | **`public`** |          | **`SemValProviderException`**([`String`], [`FailureCategory`], [`Throwable`]) |  |    | ![No changes]         |


#### Methods

| Status | Modifiers    | Generics | Type                       | Method              | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|----------------------------|---------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **[`FailureCategory`]**    | **`category`**()    |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **`boolean`**              | **`isRetryable`**() |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`Optional<Duration>`]** | **`retryAfter`**()  |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.core.model.executionstatus"></a>
### `io.semval4j.core.model.ExecutionStatus`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                | Type     | Name                  | Extends         | JDK        | Serialization | Compatibility Changes |
|--------|--------------------------|----------|-----------------------|-----------------|------------|---------------|-----------------------|
| Added  | **`final`** **`public`** | **Enum** | **`ExecutionStatus`** | **[`Enum<E>`]** | **JDK 21** | ![Compatible] | ![Interface added]    |


#### Implemented Interfaces

| Status | Interface             | Compatibility Changes |
|--------|-----------------------|-----------------------|
| Added  | **[`Serializable`]**  | ![No changes]         |
| Added  | **[`Comparable<T>`]** | ![No changes]         |
| Added  | **[`Constable`]**     | ![No changes]         |


#### Methods

| Status | Modifiers                 | Generics | Type                         | Method                    | Annotations | Throws | Compatibility Changes |
|--------|---------------------------|----------|------------------------------|---------------------------|-------------|--------|-----------------------|
| Added  | **`static`** **`public`** |          | **[`ExecutionStatus`]**      | **`valueOf`**([`String`]) |             |        | ![Method added to public class] |
| Added  | **`static`** **`public`** |          | **[`ExecutionStatus[]`][2]** | **`values`**()            |             |        | ![Method added to public class] |


#### Fields

| Status | Modifiers                             | Type                    | Name             | Annotations | Compatibility Changes |
|--------|---------------------------------------|-------------------------|------------------|-------------|-----------------------|
| Added  | **`public`** **`static`** **`final`** | **[`ExecutionStatus`]** | `CANCELLED`      |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`ExecutionStatus`]** | `COMPLETED`      |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`ExecutionStatus`]** | `LIMIT_EXCEEDED` |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`ExecutionStatus`]** | `PROVIDER_ERROR` |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`ExecutionStatus`]** | `RATE_LIMITED`   |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`ExecutionStatus`]** | `SKIPPED`        |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`ExecutionStatus`]** | `TIMEOUT`        |             | ![No changes]         |

___

<a id="user-content-io.semval4j.core.model.failurecategory"></a>
### `io.semval4j.core.model.FailureCategory`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                | Type     | Name                  | Extends         | JDK        | Serialization | Compatibility Changes |
|--------|--------------------------|----------|-----------------------|-----------------|------------|---------------|-----------------------|
| Added  | **`final`** **`public`** | **Enum** | **`FailureCategory`** | **[`Enum<E>`]** | **JDK 21** | ![Compatible] | ![Interface added]    |


#### Implemented Interfaces

| Status | Interface             | Compatibility Changes |
|--------|-----------------------|-----------------------|
| Added  | **[`Serializable`]**  | ![No changes]         |
| Added  | **[`Comparable<T>`]** | ![No changes]         |
| Added  | **[`Constable`]**     | ![No changes]         |


#### Methods

| Status | Modifiers                 | Generics | Type                         | Method                    | Annotations | Throws | Compatibility Changes |
|--------|---------------------------|----------|------------------------------|---------------------------|-------------|--------|-----------------------|
| Added  | **`public`**              |          | **`boolean`**                | **`isRetryable`**()       |             |        | ![Method added to public class] |
| Added  | **`static`** **`public`** |          | **[`FailureCategory`]**      | **`valueOf`**([`String`]) |             |        | ![Method added to public class] |
| Added  | **`static`** **`public`** |          | **[`FailureCategory[]`][3]** | **`values`**()            |             |        | ![Method added to public class] |


#### Fields

| Status | Modifiers                             | Type                    | Name               | Annotations | Compatibility Changes |
|--------|---------------------------------------|-------------------------|--------------------|-------------|-----------------------|
| Added  | **`public`** **`static`** **`final`** | **[`FailureCategory`]** | `AUTHENTICATION`   |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`FailureCategory`]** | `BAD_REQUEST`      |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`FailureCategory`]** | `CANCELLED`        |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`FailureCategory`]** | `INPUT_LIMIT`      |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`FailureCategory`]** | `INVALID_RESPONSE` |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`FailureCategory`]** | `LOCAL_CAPACITY`   |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`FailureCategory`]** | `RATE_LIMITED`     |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`FailureCategory`]** | `TIMEOUT`          |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`FailureCategory`]** | `UNAVAILABLE`      |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`FailureCategory`]** | `UNKNOWN`          |             | ![No changes]         |

___

<a id="user-content-io.semval4j.core.model.semanticruleresult"></a>
### `io.semval4j.core.model.SemanticRuleResult`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status   | Modifiers        | Type  | Name                 | Extends    | JDK    | Serialization       | Compatibility Changes |
|----------|------------------|-------|----------------------|------------|--------|---------------------|-----------------------|
| Modified | `final` `public` | Class | `SemanticRuleResult` | [`Record`] | JDK 21 | ![Not serializable] | ![No changes]         |


#### Methods

| Status | Modifiers    | Generics | Type         | Method        | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|--------------|---------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`double`** | **`score`**() |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.core.model.semanticvalidationreport"></a>
### `io.semval4j.core.model.SemanticValidationReport`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                | Type      | Name                           | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|--------------------------|-----------|--------------------------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`public`** | **Class** | **`SemanticValidationReport`** | **[`Record`]** | **JDK 21** | ![Not serializable] | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|-------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`SemanticValidationReport`**([`ExecutionStatus`], [`List<SemanticRuleResult>`], [`String`], [`String`], [`Duration`], `int`, [`FailureCategory`], [`String`]) |  |  | ![No changes] |


#### Methods

| Status | Modifiers                 | Generics | Type                             | Method                    | Annotations | Throws | Compatibility Changes |
|--------|---------------------------|----------|----------------------------------|---------------------------|-------------|--------|-----------------------|
| Added  | **`public`**              |          | **`int`**                        | **`attempts`**()          |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`String`]**                   | **`correlationId`**()     |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`Duration`]**                 | **`duration`**()          |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`**  |          | **`boolean`**                    | **`equals`**([`Object`])  |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`FailureCategory`]**          | **`failureCategory`**()   |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`List<SemanticRuleResult>`]** | **`failures`**()          |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`**  |          | **`int`**                        | **`hashCode`**()          |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **`boolean`**                    | **`isCompleted`**()       |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **`boolean`**                    | **`isValid`**()           |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`String`]**                   | **`model`**()             |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`String`]**                   | **`provider`**()          |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`List<SemanticRuleResult>`]** | **`results`**()           |             |        | ![Method added to public class] |
| Added  | **`static`** **`public`** |          | **[`SemanticValidationReport`]** | **`skipped`**([`String`]) |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`ExecutionStatus`]**          | **`status`**()            |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`**  |          | **[`String`]**                   | **`toString`**()          |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`List<SemanticRuleResult>`]** | **`uncertain`**()         |             |        | ![Method added to public class] |
| Added  | **`public`**              |          | **[`SemanticVerdict`]**          | **`verdict`**()           |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.core.model.semanticverdict"></a>
### `io.semval4j.core.model.SemanticVerdict`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                | Type     | Name                  | Extends         | JDK        | Serialization | Compatibility Changes |
|--------|--------------------------|----------|-----------------------|-----------------|------------|---------------|-----------------------|
| Added  | **`final`** **`public`** | **Enum** | **`SemanticVerdict`** | **[`Enum<E>`]** | **JDK 21** | ![Compatible] | ![Interface added]    |


#### Implemented Interfaces

| Status | Interface             | Compatibility Changes |
|--------|-----------------------|-----------------------|
| Added  | **[`Serializable`]**  | ![No changes]         |
| Added  | **[`Comparable<T>`]** | ![No changes]         |
| Added  | **[`Constable`]**     | ![No changes]         |


#### Methods

| Status | Modifiers                 | Generics | Type                         | Method                    | Annotations | Throws | Compatibility Changes |
|--------|---------------------------|----------|------------------------------|---------------------------|-------------|--------|-----------------------|
| Added  | **`static`** **`public`** |          | **[`SemanticVerdict`]**      | **`valueOf`**([`String`]) |             |        | ![Method added to public class] |
| Added  | **`static`** **`public`** |          | **[`SemanticVerdict[]`][4]** | **`values`**()            |             |        | ![Method added to public class] |


#### Fields

| Status | Modifiers                             | Type                    | Name              | Annotations | Compatibility Changes |
|--------|---------------------------------------|-------------------------|-------------------|-------------|-----------------------|
| Added  | **`public`** **`static`** **`final`** | **[`SemanticVerdict`]** | `ACCEPTED`        |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`SemanticVerdict`]** | `NOT_EVALUATED`   |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`SemanticVerdict`]** | `REJECTED`        |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`SemanticVerdict`]** | `REVIEW_REQUIRED` |             | ![No changes]         |


</details>


___

*Generated on: 2026-12-09 01:38:40.770+0100*.

[1]: # "io.semval4j.core.engine.SemanticValidationEngine$Builder"
[2]: # "io.semval4j.core.model.ExecutionStatus[]"
[3]: # "io.semval4j.core.model.FailureCategory[]"
[4]: # "io.semval4j.core.model.SemanticVerdict[]"
[Annotation added]: https://img.shields.io/badge/Annotation_added-yellow "Annotation added"
[Compatible]: https://img.shields.io/badge/Compatible-green "Compatible"
[Default serialversionuid changed]: https://img.shields.io/badge/Incompatible-red "Default serialversionuid changed"
[Interface added]: https://img.shields.io/badge/Interface_added-orange "Interface added"
[Method added to public class]: https://img.shields.io/badge/Method_added_to_public_class-yellow "Method added to public class"
[No changes]: https://img.shields.io/badge/No_changes-green "No changes"
[Not serializable]: https://img.shields.io/badge/Not_serializable-green "Not serializable"
[`Builder`]: # "io.semval4j.core.engine.ResiliencePolicy$Builder"
[`Comparable<T>`]: # "java.lang.Comparable<T extends java.lang.Object>"
[`CompletableFuture<SemanticValidationReport>`]: # "java.util.concurrent.CompletableFuture<io.semval4j.core.model.SemanticValidationReport>"
[`Constable`]: # "java.lang.constant.Constable"
[`Duration`]: # "java.time.Duration"
[`Enum<E>`]: # "java.lang.Enum<E extends java.lang.Enum<E>>"
[`ExecutionStatus`]: # "io.semval4j.core.model.ExecutionStatus"
[`ExecutorService`]: # "java.util.concurrent.ExecutorService"
[`FailureCategory`]: # "io.semval4j.core.model.FailureCategory"
[`FunctionalInterface`]: # "java.lang.FunctionalInterface"
[`List<SemanticRuleDefinition>`]: # "java.util.List<io.semval4j.core.model.SemanticRuleDefinition>"
[`List<SemanticRuleResult>`]: # "java.util.List<io.semval4j.core.model.SemanticRuleResult>"
[`Object`]: # "java.lang.Object"
[`Optional<Duration>`]: # "java.util.Optional<java.time.Duration>"
[`Record`]: # "java.lang.Record"
[`ResiliencePolicy`]: # "io.semval4j.core.engine.ResiliencePolicy"
[`SemValException`]: # "io.semval4j.core.exception.SemValException"
[`SemanticDecisionProvider`]: # "io.semval4j.core.provider.SemanticDecisionProvider"
[`SemanticEvaluationListener`]: # "io.semval4j.core.engine.SemanticEvaluationListener"
[`SemanticLimits`]: # "io.semval4j.core.engine.SemanticLimits"
[`SemanticState`]: # "io.semval4j.core.model.SemanticState"
[`SemanticValidationEngine`]: # "io.semval4j.core.engine.SemanticValidationEngine"
[`SemanticValidationReport`]: # "io.semval4j.core.model.SemanticValidationReport"
[`SemanticVerdict`]: # "io.semval4j.core.model.SemanticVerdict"
[`Serializable`]: # "java.io.Serializable"
[`String`]: # "java.lang.String"
[`Throwable`]: # "java.lang.Throwable"
[io.semval4j.core.engine.ResiliencePolicy]: #user-content-io.semval4j.core.engine.resiliencepolicy
[io.semval4j.core.engine.ResiliencePolicy$Builder]: #user-content-io.semval4j.core.engine.resiliencepolicy$builder
[io.semval4j.core.engine.SemanticEvaluationListener]: #user-content-io.semval4j.core.engine.semanticevaluationlistener
[io.semval4j.core.engine.SemanticLimits]: #user-content-io.semval4j.core.engine.semanticlimits
[io.semval4j.core.engine.SemanticValidationEngine]: #user-content-io.semval4j.core.engine.semanticvalidationengine
[io.semval4j.core.engine.SemanticValidationEngine$Builder]: #user-content-io.semval4j.core.engine.semanticvalidationengine$builder
[io.semval4j.core.exception.SemValLimitExceededException]: #user-content-io.semval4j.core.exception.semvallimitexceededexception
[io.semval4j.core.exception.SemValProviderException]: #user-content-io.semval4j.core.exception.semvalproviderexception
[io.semval4j.core.model.ExecutionStatus]: #user-content-io.semval4j.core.model.executionstatus
[io.semval4j.core.model.FailureCategory]: #user-content-io.semval4j.core.model.failurecategory
[io.semval4j.core.model.SemanticRuleResult]: #user-content-io.semval4j.core.model.semanticruleresult
[io.semval4j.core.model.SemanticValidationReport]: #user-content-io.semval4j.core.model.semanticvalidationreport
[io.semval4j.core.model.SemanticVerdict]: #user-content-io.semval4j.core.model.semanticverdict
