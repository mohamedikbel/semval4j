
# Compatibility Report

![semver PATCH](https://img.shields.io/badge/semver-PATCH-yellow?logo=semver "semver PATCH")

## Summary

> [!IMPORTANT]
>
> Compatible bug fixes found while checking backward compatibility of version `0.2.0-SNAPSHOT` with the previous version `0.1.1`.

<details markdown="1">
<summary>Expand to see options used.</summary>

- **Report only summary**: No
- **Report only changes**: Yes
- **Report only binary-incompatible changes**: No
- **Access modifier filter**: `PROTECTED`
- **Old archives**:
  - ![semval4j-typesafe 0.1.1](https://img.shields.io/badge/semval4j_typesafe-0.1.1-blue "semval4j-typesafe 0.1.1")
- **New archives**:
  - ![semval4j-typesafe 0.2.0-SNAPSHOT](https://img.shields.io/badge/semval4j_typesafe-0.2.0_SNAPSHOT-blue "semval4j-typesafe 0.2.0-SNAPSHOT")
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

| Status   | Type                                                    | Serialization       | Compatibility Changes |
|----------|---------------------------------------------------------|---------------------|-----------------------|
| Modified | [io.semval4j.typesafe.TypeSafeJevDecisionModel]         | ![Not serializable] | ![No changes]         |
| Modified | [io.semval4j.typesafe.TypeSafeSemanticProvider]         | ![Not serializable] | ![No changes]         |
| Modified | [io.semval4j.typesafe.TypeSafeSemanticProvider$Builder] | ![Not serializable] | ![Method added to public class] |

<details markdown="1">
<summary>Expand for details.</summary>

___

<a id="user-content-io.semval4j.typesafe.typesafejevdecisionmodel"></a>
### `io.semval4j.typesafe.TypeSafeJevDecisionModel`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status   | Modifiers        | Type  | Name                       | Extends    | JDK    | Serialization       | Compatibility Changes |
|----------|------------------|-------|----------------------------|------------|--------|---------------------|-----------------------|
| Modified | `final` `public` | Class | `TypeSafeJevDecisionModel` | [`Object`] | JDK 21 | ![Not serializable] | ![No changes]         |


#### Fields

| Status | Modifiers                             | Type      | Name                 | Annotations | Compatibility Changes |
|--------|---------------------------------------|-----------|----------------------|-------------|-----------------------|
| Added  | **`public`** **`static`** **`final`** | **`int`** | `MAX_RESPONSE_BYTES` |             | ![No changes]         |

___

<a id="user-content-io.semval4j.typesafe.typesafesemanticprovider"></a>
### `io.semval4j.typesafe.TypeSafeSemanticProvider`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status   | Modifiers        | Type  | Name                       | Extends    | JDK    | Serialization       | Compatibility Changes |
|----------|------------------|-------|----------------------------|------------|--------|---------------------|-----------------------|
| Modified | `final` `public` | Class | `TypeSafeSemanticProvider` | [`Object`] | JDK 21 | ![Not serializable] | ![No changes]         |


#### Fields

| Status | Modifiers                             | Type           | Name            | Annotations | Compatibility Changes |
|--------|---------------------------------------|----------------|-----------------|-------------|-----------------------|
| Added  | **`public`** **`static`** **`final`** | **[`String`]** | `PROVIDER_NAME` |             | ![No changes]         |

___

<a id="user-content-io.semval4j.typesafe.typesafesemanticprovider$builder"></a>
### `io.semval4j.typesafe.TypeSafeSemanticProvider$Builder`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status   | Modifiers                 | Type  | Name      | Extends    | JDK    | Serialization       | Compatibility Changes |
|----------|---------------------------|-------|-----------|------------|--------|---------------------|-----------------------|
| Modified | `final` `static` `public` | Class | `Builder` | [`Object`] | JDK 21 | ![Not serializable] | ![No changes]         |


#### Methods

| Status | Modifiers    | Generics | Type            | Method                             | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|-----------------|------------------------------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **[`Builder`]** | **`allowInsecureHttp`**(`boolean`) |             |        | ![Method added to public class] |


</details>


___

*Generated on: 2026-12-09 01:39:10.467+0100*.

[Method added to public class]: https://img.shields.io/badge/Method_added_to_public_class-yellow "Method added to public class"
[No changes]: https://img.shields.io/badge/No_changes-green "No changes"
[Not serializable]: https://img.shields.io/badge/Not_serializable-green "Not serializable"
[`Builder`]: # "io.semval4j.typesafe.TypeSafeSemanticProvider$Builder"
[`Object`]: # "java.lang.Object"
[`String`]: # "java.lang.String"
[io.semval4j.typesafe.TypeSafeJevDecisionModel]: #user-content-io.semval4j.typesafe.typesafejevdecisionmodel
[io.semval4j.typesafe.TypeSafeSemanticProvider]: #user-content-io.semval4j.typesafe.typesafesemanticprovider
[io.semval4j.typesafe.TypeSafeSemanticProvider$Builder]: #user-content-io.semval4j.typesafe.typesafesemanticprovider$builder
