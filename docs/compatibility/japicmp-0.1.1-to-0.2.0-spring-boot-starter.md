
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
  - ![semval4j-spring-boot-starter 0.1.1](https://img.shields.io/badge/semval4j_spring_boot_starter-0.1.1-blue "semval4j-spring-boot-starter 0.1.1")
- **New archives**:
  - ![semval4j-spring-boot-starter 0.2.0-SNAPSHOT](https://img.shields.io/badge/semval4j_spring_boot_starter-0.2.0_SNAPSHOT-blue "semval4j-spring-boot-starter 0.2.0-SNAPSHOT")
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

| Status    | Type                                                    | Serialization       | Compatibility Changes |
|-----------|---------------------------------------------------------|---------------------|-----------------------|
| Added     | [io.semval4j.spring.MicrometerSemanticMetrics]          | ![Not serializable] | ![Interface added] ![Method added to public class] |
| Unchanged | [io.semval4j.spring.SemVal4jAutoConfiguration]          | ![Not serializable] | ![Annotation added] ![Annotation modified] |
| Modified  | [io.semval4j.spring.SemVal4jProperties]                 | ![Not serializable] | ![Annotation added] ![Method added to public class] |
| Added     | [io.semval4j.spring.SemVal4jProperties$Limits]          | ![Not serializable] | ![Method added to public class] |
| Added     | [io.semval4j.spring.SemVal4jProperties$Metrics]         | ![Not serializable] | ![Method added to public class] |
| Added     | [io.semval4j.spring.SemVal4jProperties$Resilience]      | ![Not serializable] | ![Method added to public class] |
| Added     | [io.semval4j.spring.SemVal4jProperties$Validation]      | ![Not serializable] | ![Method added to public class] |
| Added     | [io.semval4j.spring.SemVal4jProperties$ValidationOrder] | ![Compatible]       | ![Interface added] ![Method added to public class] |

<details markdown="1">
<summary>Expand for details.</summary>

___

<a id="user-content-io.semval4j.spring.micrometersemanticmetrics"></a>
### `io.semval4j.spring.MicrometerSemanticMetrics`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                | Type      | Name                            | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|--------------------------|-----------|---------------------------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`public`** | **Class** | **`MicrometerSemanticMetrics`** | **[`Object`]** | **JDK 21** | ![Not serializable] | ![Interface added]    |


#### Implemented Interfaces

| Status | Interface                          | Compatibility Changes |
|--------|------------------------------------|-----------------------|
| Added  | **[`SemanticEvaluationListener`]** | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor                                        | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|----------------------------------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`MicrometerSemanticMetrics`**([`MeterRegistry`]) |             |        | ![No changes]         |


#### Methods

| Status | Modifiers    | Generics | Type       | Method                                           | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|------------|--------------------------------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`void`** | **`onEvaluation`**([`SemanticValidationReport`]) |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.spring.semval4jautoconfiguration"></a>
### `io.semval4j.spring.SemVal4jAutoConfiguration`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status    | Modifiers | Type  | Name                        | Extends    | JDK    | Serialization       | Compatibility Changes |
|-----------|-----------|-------|-----------------------------|------------|--------|---------------------|-----------------------|
| Unchanged | `public`  | Class | `SemVal4jAutoConfiguration` | [`Object`] | JDK 21 | ![Not serializable] | ![Annotation modified] ![Annotation added] |


#### Annotations

| Status   | Annotation | Compatibility Changes |
|----------|------------|-----------------------|
| Modified | [`AutoConfiguration`]: **`afterName`**=**`{"org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration", "org.springframework.boot.actuate.autoconfigure.metrics.CompositeMeterRegistryAutoConfiguration"}`** | ![No changes] |
| Added    | **[`Import`]**: **`value`**=**[`{SemVal4jMetricsConfiguration, SemVal4jWebMvcConfiguration}`]** | ![No changes] |

___

<a id="user-content-io.semval4j.spring.semval4jproperties"></a>
### `io.semval4j.spring.SemVal4jProperties`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status   | Modifiers        | Type  | Name                 | Extends    | JDK    | Serialization       | Compatibility Changes |
|----------|------------------|-------|----------------------|------------|--------|---------------------|-----------------------|
| Modified | `final` `public` | Class | `SemVal4jProperties` | [`Record`] | JDK 21 | ![Not serializable] | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor | Annotations                | Throws | Compatibility Changes |
|--------|--------------|----------|-------------|----------------------------|--------|-----------------------|
| Added  | **`public`** |          | **`SemVal4jProperties`**(`boolean`, [`String`], [`String`], [`String`], [`String`], [`String`], [`Duration`], [`Duration`], `boolean`, [`Validation`], [`Resilience`], [`Limits`], [`Metrics`]) | **[`ConstructorBinding`]** |  | ![Annotation added] |


#### Methods

| Status | Modifiers    | Generics | Type               | Method                    | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|--------------------|---------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`boolean`**      | **`allowInsecureHttp`**() |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`Duration`]**   | **`connectTimeout`**()    |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`Limits`]**     | **`limits`**()            |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`Metrics`]**    | **`metrics`**()           |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`Duration`]**   | **`requestTimeout`**()    |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`Resilience`]** | **`resilience`**()        |             |        | ![Method added to public class] |
| Added  | **`public`** |          | **[`Validation`]** | **`validation`**()        |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.spring.semval4jproperties$limits"></a>
### `io.semval4j.spring.SemVal4jProperties$Limits`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                             | Type      | Name         | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|---------------------------------------|-----------|--------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`static`** **`public`** | **Class** | **`Limits`** | **[`Record`]** | **JDK 21** | ![Not serializable] | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor                       | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|-----------------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`Limits`**(`int`, `int`, `int`) |             |        | ![No changes]         |


#### Methods

| Status | Modifiers                | Generics | Type                   | Method                     | Annotations | Throws | Compatibility Changes |
|--------|--------------------------|----------|------------------------|----------------------------|-------------|--------|-----------------------|
| Added  | **`final`** **`public`** |          | **`boolean`**          | **`equals`**([`Object`])   |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`** |          | **`int`**              | **`hashCode`**()           |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **`int`**              | **`maxRules`**()           |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **`int`**              | **`maxStateCharacters`**() |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **`int`**              | **`maxStringLength`**()    |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **[`SemanticLimits`]** | **`toLimits`**()           |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`** |          | **[`String`]**         | **`toString`**()           |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.spring.semval4jproperties$metrics"></a>
### `io.semval4j.spring.SemVal4jProperties$Metrics`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                             | Type      | Name          | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|---------------------------------------|-----------|---------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`static`** **`public`** | **Class** | **`Metrics`** | **[`Record`]** | **JDK 21** | ![Not serializable] | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor              | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|--------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`Metrics`**(`boolean`) |             |        | ![No changes]         |


#### Methods

| Status | Modifiers                | Generics | Type           | Method                   | Annotations | Throws | Compatibility Changes |
|--------|--------------------------|----------|----------------|--------------------------|-------------|--------|-----------------------|
| Added  | **`public`**             |          | **`boolean`**  | **`enabled`**()          |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`** |          | **`boolean`**  | **`equals`**([`Object`]) |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`** |          | **`int`**      | **`hashCode`**()         |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`** |          | **[`String`]** | **`toString`**()         |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.spring.semval4jproperties$resilience"></a>
### `io.semval4j.spring.SemVal4jProperties$Resilience`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                             | Type      | Name             | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|---------------------------------------|-----------|------------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`static`** **`public`** | **Class** | **`Resilience`** | **[`Record`]** | **JDK 21** | ![Not serializable] | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|-------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`Resilience`**(`int`, [`Duration`], [`Duration`], [`Duration`], `int`, [`Duration`]) |  |  | ![No changes] |


#### Methods

| Status | Modifiers                | Generics | Type                     | Method                           | Annotations | Throws | Compatibility Changes |
|--------|--------------------------|----------|--------------------------|----------------------------------|-------------|--------|-----------------------|
| Added  | **`public`**             |          | **[`Duration`]**         | **`deadline`**()                 |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`** |          | **`boolean`**            | **`equals`**([`Object`])         |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`** |          | **`int`**                | **`hashCode`**()                 |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **[`Duration`]**         | **`initialBackoff`**()           |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **`int`**                | **`maxAttempts`**()              |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **[`Duration`]**         | **`maxBackoff`**()               |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **`int`**                | **`maxConcurrentEvaluations`**() |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **[`Duration`]**         | **`maxQueueWait`**()             |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **[`ResiliencePolicy`]** | **`toPolicy`**()                 |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`** |          | **[`String`]**           | **`toString`**()                 |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.spring.semval4jproperties$validation"></a>
### `io.semval4j.spring.SemVal4jProperties$Validation`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                             | Type      | Name             | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|---------------------------------------|-----------|------------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`static`** **`public`** | **Class** | **`Validation`** | **[`Record`]** | **JDK 21** | ![Not serializable] | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor                           | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|---------------------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`Validation`**([`ValidationOrder`]) |             |        | ![No changes]         |


#### Methods

| Status | Modifiers                | Generics | Type                    | Method                   | Annotations | Throws | Compatibility Changes |
|--------|--------------------------|----------|-------------------------|--------------------------|-------------|--------|-----------------------|
| Added  | **`final`** **`public`** |          | **`boolean`**           | **`equals`**([`Object`]) |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`** |          | **`int`**               | **`hashCode`**()         |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **[`ValidationOrder`]** | **`order`**()            |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`** |          | **[`String`]**          | **`toString`**()         |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.spring.semval4jproperties$validationorder"></a>
### `io.semval4j.spring.SemVal4jProperties$ValidationOrder`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                             | Type     | Name                  | Extends         | JDK        | Serialization | Compatibility Changes |
|--------|---------------------------------------|----------|-----------------------|-----------------|------------|---------------|-----------------------|
| Added  | **`final`** **`static`** **`public`** | **Enum** | **`ValidationOrder`** | **[`Enum<E>`]** | **JDK 21** | ![Compatible] | ![Interface added]    |


#### Implemented Interfaces

| Status | Interface             | Compatibility Changes |
|--------|-----------------------|-----------------------|
| Added  | **[`Serializable`]**  | ![No changes]         |
| Added  | **[`Comparable<T>`]** | ![No changes]         |
| Added  | **[`Constable`]**     | ![No changes]         |


#### Methods

| Status | Modifiers                 | Generics | Type                         | Method                    | Annotations | Throws | Compatibility Changes |
|--------|---------------------------|----------|------------------------------|---------------------------|-------------|--------|-----------------------|
| Added  | **`static`** **`public`** |          | **[`ValidationOrder`]**      | **`valueOf`**([`String`]) |             |        | ![Method added to public class] |
| Added  | **`static`** **`public`** |          | **[`ValidationOrder[]`][1]** | **`values`**()            |             |        | ![Method added to public class] |


#### Fields

| Status | Modifiers                             | Type                    | Name                  | Annotations | Compatibility Changes |
|--------|---------------------------------------|-------------------------|-----------------------|-------------|-----------------------|
| Added  | **`public`** **`static`** **`final`** | **[`ValidationOrder`]** | `COLLECT_ALL`         |             | ![No changes]         |
| Added  | **`public`** **`static`** **`final`** | **[`ValidationOrder`]** | `DETERMINISTIC_FIRST` |             | ![No changes]         |


</details>


___

*Generated on: 2026-12-09 01:39:20.826+0100*.

[1]: # "io.semval4j.spring.SemVal4jProperties$ValidationOrder[]"
[Annotation added]: https://img.shields.io/badge/Annotation_added-yellow "Annotation added"
[Annotation modified]: https://img.shields.io/badge/Annotation_modified-yellow "Annotation modified"
[Compatible]: https://img.shields.io/badge/Compatible-green "Compatible"
[Interface added]: https://img.shields.io/badge/Interface_added-orange "Interface added"
[Method added to public class]: https://img.shields.io/badge/Method_added_to_public_class-yellow "Method added to public class"
[No changes]: https://img.shields.io/badge/No_changes-green "No changes"
[Not serializable]: https://img.shields.io/badge/Not_serializable-green "Not serializable"
[`AutoConfiguration`]: # "org.springframework.boot.autoconfigure.AutoConfiguration"
[`Comparable<T>`]: # "java.lang.Comparable<T extends java.lang.Object>"
[`Constable`]: # "java.lang.constant.Constable"
[`ConstructorBinding`]: # "org.springframework.boot.context.properties.bind.ConstructorBinding"
[`Duration`]: # "java.time.Duration"
[`Enum<E>`]: # "java.lang.Enum<E extends java.lang.Enum<E>>"
[`Import`]: # "org.springframework.context.annotation.Import"
[`Limits`]: # "io.semval4j.spring.SemVal4jProperties$Limits"
[`MeterRegistry`]: # "io.micrometer.core.instrument.MeterRegistry"
[`Metrics`]: # "io.semval4j.spring.SemVal4jProperties$Metrics"
[`Object`]: # "java.lang.Object"
[`Record`]: # "java.lang.Record"
[`ResiliencePolicy`]: # "io.semval4j.core.engine.ResiliencePolicy"
[`Resilience`]: # "io.semval4j.spring.SemVal4jProperties$Resilience"
[`SemanticEvaluationListener`]: # "io.semval4j.core.engine.SemanticEvaluationListener"
[`SemanticLimits`]: # "io.semval4j.core.engine.SemanticLimits"
[`SemanticValidationReport`]: # "io.semval4j.core.model.SemanticValidationReport"
[`Serializable`]: # "java.io.Serializable"
[`String`]: # "java.lang.String"
[`ValidationOrder`]: # "io.semval4j.spring.SemVal4jProperties$ValidationOrder"
[`Validation`]: # "io.semval4j.spring.SemVal4jProperties$Validation"
[`{SemVal4jMetricsConfiguration, SemVal4jWebMvcConfiguration}`]: # "{io.semval4j.spring.SemVal4jMetricsConfiguration, io.semval4j.spring.SemVal4jWebMvcConfiguration}"
[io.semval4j.spring.MicrometerSemanticMetrics]: #user-content-io.semval4j.spring.micrometersemanticmetrics
[io.semval4j.spring.SemVal4jAutoConfiguration]: #user-content-io.semval4j.spring.semval4jautoconfiguration
[io.semval4j.spring.SemVal4jProperties]: #user-content-io.semval4j.spring.semval4jproperties
[io.semval4j.spring.SemVal4jProperties$Limits]: #user-content-io.semval4j.spring.semval4jproperties$limits
[io.semval4j.spring.SemVal4jProperties$Metrics]: #user-content-io.semval4j.spring.semval4jproperties$metrics
[io.semval4j.spring.SemVal4jProperties$Resilience]: #user-content-io.semval4j.spring.semval4jproperties$resilience
[io.semval4j.spring.SemVal4jProperties$Validation]: #user-content-io.semval4j.spring.semval4jproperties$validation
[io.semval4j.spring.SemVal4jProperties$ValidationOrder]: #user-content-io.semval4j.spring.semval4jproperties$validationorder
