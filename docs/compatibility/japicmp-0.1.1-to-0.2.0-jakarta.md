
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
  - ![semval4j-jakarta 0.1.1](https://img.shields.io/badge/semval4j_jakarta-0.1.1-blue "semval4j-jakarta 0.1.1")
- **New archives**:
  - ![semval4j-jakarta 0.2.0-SNAPSHOT](https://img.shields.io/badge/semval4j_jakarta-0.2.0_SNAPSHOT-blue "semval4j-jakarta 0.2.0-SNAPSHOT")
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

| Status   | Type                                                         | Serialization       | Compatibility Changes |
|----------|--------------------------------------------------------------|---------------------|-----------------------|
| Added    | [io.semval4j.jakarta.CombinedValidationResult]               | ![Not serializable] | ![Method added to public class] |
| Added    | [io.semval4j.jakarta.DeterministicFirstValidator]            | ![Not serializable] | ![Interface added] ![Method added to public class] |
| Added    | [io.semval4j.jakarta.SemanticChecks]                         | ![Not serializable] | ![No changes]         |
| Modified | [io.semval4j.jakarta.SemanticValid]                          | ![Not serializable] | ![Method added to public class] ![Method abstract added to class] |
| Added    | [io.semval4j.jakarta.SemanticValidationScope]                | ![Not serializable] | ![Method added to public class] |
| Added    | [io.semval4j.jakarta.SemanticValidationScope$StructuralPass] | ![Not serializable] | ![Method added to public class] |
| Added    | [io.semval4j.jakarta.SemanticValidator]                      | ![Not serializable] | ![Method added to public class] |

<details markdown="1">
<summary>Expand for details.</summary>

___

<a id="user-content-io.semval4j.jakarta.combinedvalidationresult"></a>
### `io.semval4j.jakarta.CombinedValidationResult`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                | Type      | Name                           | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|--------------------------|-----------|--------------------------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`public`** | **Class** | **`CombinedValidationResult`** | **[`Record`]** | **JDK 21** | ![Not serializable] | ![No changes]         |


#### Generics

| Status | Name    | Extends        | Compatibility Changes |
|--------|---------|----------------|-----------------------|
| Added  | **`T`** | **[`Object`]** | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|-------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`CombinedValidationResult`**([`Set<ConstraintViolation<T>>`], [`SemanticValidationReport`]) |  |  | ![No changes] |


#### Methods

| Status | Modifiers                | Generics | Type                                | Method                          | Annotations | Throws | Compatibility Changes |
|--------|--------------------------|----------|-------------------------------------|---------------------------------|-------------|--------|-----------------------|
| Added  | **`final`** **`public`** |          | **`boolean`**                       | **`equals`**([`Object`])        |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **`boolean`**                       | **`hasStructuralViolations`**() |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`** |          | **`int`**                           | **`hashCode`**()                |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **`boolean`**                       | **`isValid`**()                 |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **[`SemanticValidationReport`]**    | **`semantic`**()                |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **`boolean`**                       | **`semanticSkipped`**()         |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **[`Set<ConstraintViolation<T>>`]** | **`structuralViolations`**()    |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`** |          | **[`String`]**                      | **`toString`**()                |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.jakarta.deterministicfirstvalidator"></a>
### `io.semval4j.jakarta.DeterministicFirstValidator`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                | Type      | Name                              | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|--------------------------|-----------|-----------------------------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`public`** | **Class** | **`DeterministicFirstValidator`** | **[`Object`]** | **JDK 21** | ![Not serializable] | ![Interface added]    |


#### Implemented Interfaces

| Status | Interface         | Compatibility Changes |
|--------|-------------------|-----------------------|
| Added  | **[`Validator`]** | ![No changes]         |


#### Methods

| Status | Modifiers                 | Generics                     | Type                                | Method                                                   | Annotations | Throws | Compatibility Changes |
|--------|---------------------------|------------------------------|-------------------------------------|----------------------------------------------------------|-------------|--------|-----------------------|
| Added  | **`public`**              |                              | **[`ExecutableValidator`]**         | **`forExecutables`**()                                   |             |        | ![Method added to public class] |
| Added  | **`public`**              |                              | **[`BeanDescriptor`]**              | **`getConstraintsForClass`**([`Class<?>`])               |             |        | ![Method added to public class] |
| Added  | **`public`**              | \<**[`T extends Object`]**\> | **[`Object`]**                      | **`unwrap`**([`Class<T>`])                               |             |        | ![Method added to public class] |
| Added  | **`public`**              | \<**[`T extends Object`]**\> | **[`Set<ConstraintViolation<T>>`]** | **`validate`**(`T`, [`Class...<?>`])                     |             |        | ![Method added to public class] |
| Added  | **`public`**              | \<**[`T extends Object`]**\> | **[`Set<ConstraintViolation<T>>`]** | **`validateProperty`**(`T`, [`String`], [`Class...<?>`]) |             |        | ![Method added to public class] |
| Added  | **`public`**              | \<**[`T extends Object`]**\> | **[`Set<ConstraintViolation<T>>`]** | **`validateValue`**([`Class<T>`], [`String`], [`Object`], [`Class...<?>`]) |  |  | ![Method added to public class] |
| Added  | **`static`** **`public`** |                              | **[`DeterministicFirstValidator`]** | **`wrap`**([`Validator`])                                |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.jakarta.semanticchecks"></a>
### `io.semval4j.jakarta.SemanticChecks`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                   | Type          | Name                 | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|-----------------------------|---------------|----------------------|----------------|------------|---------------------|-----------------------|
| Added  | **`public`** **`abstract`** | **Interface** | **`SemanticChecks`** | **[`Object`]** | **JDK 21** | ![Not serializable] | ![No changes]         |

___

<a id="user-content-io.semval4j.jakarta.semanticvalid"></a>
### `io.semval4j.jakarta.SemanticValid`

- [X] Binary-compatible
- [ ] Source-compatible
- [X] Serialization-compatible

| Status   | Modifiers           | Type       | Name            | Extends    | JDK    | Serialization       | Compatibility Changes |
|----------|---------------------|------------|-----------------|------------|--------|---------------------|-----------------------|
| Modified | `public` `abstract` | Annotation | `SemanticValid` | [`Object`] | JDK 21 | ![Not serializable] | ![No changes]         |


#### Methods

| Status | Modifiers                   | Generics | Type                | Method          | Annotations | Throws | Compatibility Changes |
|--------|-----------------------------|----------|---------------------|-----------------|-------------|--------|-----------------------|
| Added  | **`public`** **`abstract`** |          | **[`String[]`][1]** | **`include`**() |             |        | ![Method added to public class] ![Method abstract added to class] |

___

<a id="user-content-io.semval4j.jakarta.semanticvalidationscope"></a>
### `io.semval4j.jakarta.SemanticValidationScope`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                | Type      | Name                          | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|--------------------------|-----------|-------------------------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`public`** | **Class** | **`SemanticValidationScope`** | **[`Object`]** | **JDK 21** | ![Not serializable] | ![No changes]         |


#### Methods

| Status | Modifiers                 | Generics                     | Type                      | Method                                   | Annotations | Throws | Compatibility Changes |
|--------|---------------------------|------------------------------|---------------------------|------------------------------------------|-------------|--------|-----------------------|
| Added  | **`static`** **`public`** |                              | **`boolean`**             | **`isStructuralOnly`**()                 |             |        | ![Method added to public class] |
| Added  | **`static`** **`public`** | \<**[`T extends Object`]**\> | **[`StructuralPass<T>`]** | **`runStructuralPass`**([`Supplier<T>`]) |             |        | ![Method added to public class] |
| Added  | **`static`** **`public`** | \<**[`T extends Object`]**\> | **[`Object`]**            | **`structuralOnly`**([`Supplier<T>`])    |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.jakarta.semanticvalidationscope$structuralpass"></a>
### `io.semval4j.jakarta.SemanticValidationScope$StructuralPass`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                             | Type      | Name                 | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|---------------------------------------|-----------|----------------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`static`** **`public`** | **Class** | **`StructuralPass`** | **[`Record`]** | **JDK 21** | ![Not serializable] | ![No changes]         |


#### Generics

| Status | Name    | Extends        | Compatibility Changes |
|--------|---------|----------------|-----------------------|
| Added  | **`T`** | **[`Object`]** | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor                      | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|----------------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`StructuralPass`**(`T`, `int`) |             |        | ![No changes]         |


#### Methods

| Status | Modifiers                | Generics | Type           | Method                             | Annotations | Throws | Compatibility Changes |
|--------|--------------------------|----------|----------------|------------------------------------|-------------|--------|-----------------------|
| Added  | **`final`** **`public`** |          | **`boolean`**  | **`equals`**([`Object`])           |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`** |          | **`int`**      | **`hashCode`**()                   |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **`int`**      | **`skippedSemanticConstraints`**() |             |        | ![Method added to public class] |
| Added  | **`final`** **`public`** |          | **[`String`]** | **`toString`**()                   |             |        | ![Method added to public class] |
| Added  | **`public`**             |          | **[`Object`]** | **`value`**()                      |             |        | ![Method added to public class] |

___

<a id="user-content-io.semval4j.jakarta.semanticvalidator"></a>
### `io.semval4j.jakarta.SemanticValidator`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status | Modifiers                | Type      | Name                    | Extends        | JDK        | Serialization       | Compatibility Changes |
|--------|--------------------------|-----------|-------------------------|----------------|------------|---------------------|-----------------------|
| Added  | **`final`** **`public`** | **Class** | **`SemanticValidator`** | **[`Object`]** | **JDK 21** | ![Not serializable] | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor                                           | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|-------------------------------------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`SemanticValidator`**([`SemanticValidationEngine`], [`Validator`]) |  |    | ![No changes]         |
| Added  | **`public`** |          | **`SemanticValidator`**([`SemanticValidationEngine`]) |             |        | ![No changes]         |


#### Methods

| Status | Modifiers    | Generics                     | Type                                                | Method                                               | Annotations | Throws | Compatibility Changes |
|--------|--------------|------------------------------|-----------------------------------------------------|------------------------------------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |                              | **[`SemanticValidationReport`]**                    | **`evaluate`**([`Object`])                           |             |        | ![Method added to public class] |
| Added  | **`public`** |                              | **[`SemanticValidationReport`]**                    | **`evaluate`**([`Object`], [`String`])               |             |        | ![Method added to public class] |
| Added  | **`public`** |                              | **[`CompletableFuture<SemanticValidationReport>`]** | **`evaluateAsync`**([`Object`], [`ExecutorService`]) |             |        | ![Method added to public class] |
| Added  | **`public`** | \<**[`T extends Object`]**\> | **[`CombinedValidationResult<T>`]**                 | **`validate`**(`T`, [`Class...<?>`])                 |             |        | ![Method added to public class] |


</details>


___

*Generated on: 2026-12-09 01:38:53.826+0100*.

[1]: # "java.lang.String[]"
[Interface added]: https://img.shields.io/badge/Interface_added-orange "Interface added"
[Method abstract added to class]: https://img.shields.io/badge/Method_abstract_added_to_class-orange "Method abstract added to class"
[Method added to public class]: https://img.shields.io/badge/Method_added_to_public_class-yellow "Method added to public class"
[No changes]: https://img.shields.io/badge/No_changes-green "No changes"
[Not serializable]: https://img.shields.io/badge/Not_serializable-green "Not serializable"
[`BeanDescriptor`]: # "jakarta.validation.metadata.BeanDescriptor"
[`Class...<?>`]: # "java.lang.Class...<?>"
[`Class<?>`]: # "java.lang.Class<?>"
[`Class<T>`]: # "java.lang.Class<T>"
[`CombinedValidationResult<T>`]: # "io.semval4j.jakarta.CombinedValidationResult<T>"
[`CompletableFuture<SemanticValidationReport>`]: # "java.util.concurrent.CompletableFuture<io.semval4j.core.model.SemanticValidationReport>"
[`DeterministicFirstValidator`]: # "io.semval4j.jakarta.DeterministicFirstValidator"
[`ExecutableValidator`]: # "jakarta.validation.executable.ExecutableValidator"
[`ExecutorService`]: # "java.util.concurrent.ExecutorService"
[`Object`]: # "java.lang.Object"
[`Record`]: # "java.lang.Record"
[`SemanticValidationEngine`]: # "io.semval4j.core.engine.SemanticValidationEngine"
[`SemanticValidationReport`]: # "io.semval4j.core.model.SemanticValidationReport"
[`Set<ConstraintViolation<T>>`]: # "java.util.Set<jakarta.validation.ConstraintViolation<T>>"
[`String`]: # "java.lang.String"
[`StructuralPass<T>`]: # "io.semval4j.jakarta.SemanticValidationScope$StructuralPass<T>"
[`Supplier<T>`]: # "java.util.function.Supplier<T>"
[`T extends Object`]: # "T extends java.lang.Object"
[`Validator`]: # "jakarta.validation.Validator"
[io.semval4j.jakarta.CombinedValidationResult]: #user-content-io.semval4j.jakarta.combinedvalidationresult
[io.semval4j.jakarta.DeterministicFirstValidator]: #user-content-io.semval4j.jakarta.deterministicfirstvalidator
[io.semval4j.jakarta.SemanticChecks]: #user-content-io.semval4j.jakarta.semanticchecks
[io.semval4j.jakarta.SemanticValid]: #user-content-io.semval4j.jakarta.semanticvalid
[io.semval4j.jakarta.SemanticValidationScope]: #user-content-io.semval4j.jakarta.semanticvalidationscope
[io.semval4j.jakarta.SemanticValidationScope$StructuralPass]: #user-content-io.semval4j.jakarta.semanticvalidationscope$structuralpass
[io.semval4j.jakarta.SemanticValidator]: #user-content-io.semval4j.jakarta.semanticvalidator
