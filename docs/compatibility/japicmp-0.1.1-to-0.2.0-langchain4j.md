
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
  - ![semval4j-langchain4j 0.1.1](https://img.shields.io/badge/semval4j_langchain4j-0.1.1-blue "semval4j-langchain4j 0.1.1")
- **New archives**:
  - ![semval4j-langchain4j 0.2.0-SNAPSHOT](https://img.shields.io/badge/semval4j_langchain4j-0.2.0_SNAPSHOT-blue "semval4j-langchain4j 0.2.0-SNAPSHOT")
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

| Status   | Type                                                  | Serialization       | Compatibility Changes |
|----------|-------------------------------------------------------|---------------------|-----------------------|
| Modified | [io.semval4j.langchain4j.LangChain4jDecisionProvider] | ![Not serializable] | ![No changes]         |

<details markdown="1">
<summary>Expand for details.</summary>

___

<a id="user-content-io.semval4j.langchain4j.langchain4jdecisionprovider"></a>
### `io.semval4j.langchain4j.LangChain4jDecisionProvider`

- [X] Binary-compatible
- [X] Source-compatible
- [X] Serialization-compatible

| Status   | Modifiers        | Type  | Name                          | Extends    | JDK    | Serialization       | Compatibility Changes |
|----------|------------------|-------|-------------------------------|------------|--------|---------------------|-----------------------|
| Modified | `final` `public` | Class | `LangChain4jDecisionProvider` | [`Object`] | JDK 21 | ![Not serializable] | ![No changes]         |


#### Constructors

| Status | Modifiers    | Generics | Constructor | Annotations | Throws | Compatibility Changes |
|--------|--------------|----------|-------------|-------------|--------|-----------------------|
| Added  | **`public`** |          | **`LangChain4jDecisionProvider`**([`DecisionModel`], [`String`], [`String`]) |  |  | ![No changes] |


#### Fields

| Status | Modifiers                             | Type           | Name                    | Annotations | Compatibility Changes |
|--------|---------------------------------------|----------------|-------------------------|-------------|-----------------------|
| Added  | **`public`** **`static`** **`final`** | **[`String`]** | `DEFAULT_PROVIDER_NAME` |             | ![No changes]         |


</details>


___

*Generated on: 2026-12-09 01:38:56.977+0100*.

[No changes]: https://img.shields.io/badge/No_changes-green "No changes"
[Not serializable]: https://img.shields.io/badge/Not_serializable-green "Not serializable"
[`DecisionModel`]: # "io.semval4j.langchain4j.DecisionModel"
[`Object`]: # "java.lang.Object"
[`String`]: # "java.lang.String"
[io.semval4j.langchain4j.LangChain4jDecisionProvider]: #user-content-io.semval4j.langchain4j.langchain4jdecisionprovider
